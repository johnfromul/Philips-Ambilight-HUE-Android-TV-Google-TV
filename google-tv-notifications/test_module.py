"""Offline checks for a locally built release. No ADB connection required."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest
from zipfile import ZipFile

import build_module as build
from check_tv import common_apps, notice_ids, permission_state

BUILD = build.ROOT / "build"
SOURCE = BUILD / "leanbackcustomizer.apk"
APK = "system/product/overlay/AmbilightHueNotifications.apk"

# The harness supplies a private filesystem and emulates just the Android commands.
MOCK = r"""
sha256sum() { shasum -a 256 "$@"; }
getprop() {
    case "$1" in
        ro.build.version.sdk) echo "$SDK";;
        ro.odm.tpv.product.id) echo TPM231WW_R;;
        sys.boot_completed) echo 1;;
    esac
}
pm() {
    case "$4" in
        "$CUSTOMIZER") echo "package:$OEM_APK";;
        com.google.android.apps.tv.launcherx) echo package:/tmp/launcher.apk;;
        "$RRO") [ -f "$OVERLAY_PATH" ] && echo "package:$OVERLAY_PATH";;
    esac
}
timeout() {
    if [ "$BAD_XML" = 1 ]; then echo unexpected
    elif [ -f "$MODDIR/enabled" ]; then unzip -p "$OVERLAY_PATH" res/raw/configuration.xml
    else unzip -p "$OEM_APK" res/raw/configuration.xml
    fi
}
cmd() {
    case "$2" in
        enable) [ "$REJECT" != 1 ] && touch "$MODDIR/enabled";;
        list) [ -f "$MODDIR/enabled" ] && echo "[x] $RRO";;
        disable) rm -f "$MODDIR/enabled";;
    esac
}
abort() { echo "$*"; exit 1; }
ui_print() { echo "$*"; }
set_perm_recursive() { :; }
set_perm() { :; }
sleep() { :; }
"""


class ModuleTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.apk = self.root / APK
        with ZipFile(BUILD / build.ARCHIVE) as z:
            self.assertEqual(set(z.namelist()), set(build.SCRIPTS) | {"before.bin", "after.bin", "payload.sh"})
            for name in build.SCRIPTS:
                self.assertEqual(z.read(name), (build.ROOT / "module" / name).read_bytes())
            z.extractall(self.root)
        with ZipFile(SOURCE) as z:
            self.stock = z.read(build.RAW)
        (self.root / "oem.apk").write_bytes(SOURCE.read_bytes())
        # Redirect only the two absolute paths in the temporary copy.
        common = self.root / "common.sh"
        text = common.read_text().replace("OEM_APK=/product/app/leanbackcustomizer/leanbackcustomizer.apk",
                                         'OEM_APK="$MODDIR/oem.apk"')
        text = text.replace("OVERLAY_PATH=/product/", 'OVERLAY_PATH=$MODDIR/system/product/')
        common.write_text(text + "\n" + MOCK)
        self.assertIn("OEM_APK=", text)
        self.assertNotIn("=/product/", text)
        install = self.root / "customize.sh"
        install.write_text(install.read_text().replace("$MODDIR/system$OVERLAY_PATH", "$OVERLAY_PATH"))
        boot = self.root / "post-fs-data.sh"
        boot.write_text(boot.read_text().replace("$MODDIR/system$OVERLAY_PATH", "$OVERLAY_PATH"))

    def invoke(self, script="customize.sh", ok=True, **flags):
        env = dict(os.environ, MODPATH=str(self.root), BOOTMODE="true", SDK="34", BAD_XML="0", REJECT="0")
        env.update(flags)
        r = subprocess.run(["sh", self.root / script], env=env, capture_output=True, text=True)
        status = self.root / "status.txt"
        self.assertEqual(r.returncode == 0, ok, r.stdout + r.stderr + (status.read_text() if status.exists() else ""))

    def test_roundtrip(self):
        self.invoke()
        with ZipFile(self.apk) as z:
            changed = z.read(build.RAW)
        self.assertEqual(changed, build.edit(self.stock)[0])
        self.assertEqual(common_apps(changed) - common_apps(self.stock), {build.APP})
        self.assertNotIn("local.tv.hue.updatetest", common_apps(changed))
        sdk = Path(os.environ.get("ANDROID_SDK_ROOT") or os.environ["ANDROID_HOME"])
        tools = sdk / "build-tools" / os.environ.get("ANDROID_BUILD_TOOLS_VERSION", "36.1.0")
        build.run(tools / "apksigner", "verify", self.apk)
        self.invoke("post-fs-data.sh")
        self.assertTrue(self.apk.exists())
        self.invoke("service.sh")
        self.assertTrue((self.root / "enabled").exists())
        self.assertIn("Restart", (self.root / "status.txt").read_text())
        self.invoke("service.sh")
        self.assertIn("Active.", (self.root / "status.txt").read_text())
        self.invoke("service.sh", ok=False, BAD_XML="1")
        self.assertFalse((self.root / "enabled").exists())
        self.assertTrue((self.root / "disable").exists())

    def test_incompatible_inputs(self):
        self.invoke(ok=False, BOOTMODE="false")
        self.invoke(ok=False, SDK="33")
        self.invoke(ok=False, BAD_XML="1")
        (self.root / "oem.apk").write_bytes(b"other firmware")
        self.invoke(ok=False)
        self.assertFalse(self.apk.exists())
        with self.assertRaises(ValueError):
            build.edit(self.stock + b" ")

    def test_modified_wrapper(self):
        (self.root / "before.bin").write_bytes(b"changed")
        self.invoke(ok=False)
        self.assertFalse(self.apk.exists())

    def test_changed_firmware_after_install(self):
        self.invoke()
        (self.root / "oem.apk").write_bytes(b"new")
        self.invoke("post-fs-data.sh")
        self.assertFalse(self.apk.exists())
        self.assertTrue((self.root / "skip_mount").exists())
        self.assertTrue((self.root / "disable").exists())

    def test_rejected_activation(self):
        self.invoke()
        self.invoke("service.sh", ok=False, REJECT="1")
        self.assertFalse((self.root / "enabled").exists())
        self.assertTrue((self.root / "disable").exists())

    def test_diagnostics(self):
        self.assertIsNone(common_apps(b"access denied"))
        self.assertIsNone(common_apps(b"<configuration/>"))
        self.assertIsNone(notice_ids(b"permission denied"))
        self.assertEqual(notice_ids(b"0|local.tv.hue|31534|null|1\n0|local.tv.hue.root|31533|null|2"
                                    b"\n10|local.tv.hue|31533|null|3"), {b"31534"})
        permission = b"        android.permission.POST_NOTIFICATIONS: granted="
        self.assertEqual(permission_state(b"    User 10:\n" + permission + b"true"), "unknown")
        self.assertEqual(permission_state(b"    User 0:\n" + permission + b"false\n    User 10:\n"
                                          + permission + b"true"), "denied")


if __name__ == "__main__":
    unittest.main()

#!/usr/bin/env python3
"""Build a Magisk ZIP from the verified TV's copy of Philips Leanback Customizer."""
import argparse
import hashlib
import os
from pathlib import Path
import secrets
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parent
OEM = "10db386b0db2dd256e39f84856980f9e50e0fca7375b6ba8098595d0ed9eb374"
STOCK = "bc42d13e43999039fd05d827f5edea1f1a1cbb53d98fd752d0e62f94afb2c49c"
TARGET = "org.droidtv.leanbackcustomizer"
RRO = "dev.johnfromul.ambilight.notifications.overlay"
APP = "local.tv.hue"
RAW = "res/raw/configuration.xml"
VERSION = "1.0.0"
ARCHIVE = f"Ambilight-Hue-GoogleTV-Notifications-{VERSION}-Magisk.zip"
SCRIPTS = ("module.prop", "common.sh", "customize.sh", "post-fs-data.sh", "service.sh", "action.sh")


def digest(data):
    return hashlib.sha256(data).hexdigest()


def require(condition, message):
    if not condition:
        raise ValueError(message)


def edit(stock):
    require(digest(stock) == STOCK, "Unsupported Philips XML")

    def entries(xml):
        blocks = ET.fromstring(xml).findall("./country[@value='all']/notifications-allowed-apps")
        require(len(blocks) == 1, "Missing or ambiguous common list")
        return [app.attrib["package_name"] for app in blocks[0].findall("app")]

    closing = b"        </notifications-allowed-apps>"
    require(stock.count(closing) == 1, "Unexpected XML layout")
    offset = stock.index(closing)
    entry = f'            <app package_name="{APP}"/>\n'.encode()
    changed = stock[:offset] + entry + stock[offset:]
    before = entries(stock)
    require(not any(APP.startswith(name) for name in before), "Package already covered")
    require(entries(changed) == before + [APP], "Unexpected change to the common list")
    return changed, offset


def run(*args, **kwargs):
    return subprocess.check_output([str(arg) for arg in args], text=True, **kwargs)


def signed_overlay(work, xml, bt, android):
    """Use a disposable key. The overlay has no executable code or app data."""
    aapt = bt / "aapt2"
    (work / "res/raw").mkdir(parents=True)
    (work / "res/xml").mkdir()
    (work / RAW).write_bytes(xml)
    (work / "res/xml/overlays.xml").write_bytes((ROOT / "overlays.xml").read_bytes())
    run(aapt, "compile", "--dir", work / "res", "-o", work / "res.zip")
    run(aapt, "link", "--no-resource-deduping", "--no-resource-removal", "--no-compress",
        "-I", android, "--manifest", ROOT / "AndroidManifest.xml",
        "-o", work / "base.apk", work / "res.zip")
    run(bt / "zipalign", "-f", "4", work / "base.apk", work / "aligned.apk")
    password = dict(os.environ, RRO_PASS=secrets.token_hex(24))
    store = work / "temporary.p12"
    run("keytool", "-genkeypair", "-keystore", store, "-alias", "overlay", "-storepass:env",
        "RRO_PASS", "-dname", "CN=Ambilight Hue notification overlay", "-keyalg", "RSA",
        "-keysize", "3072", "-validity", "10000", env=password)
    apk = work / "overlay.apk"
    run(bt / "apksigner", "sign", "--ks", store, "--ks-pass", "env:RRO_PASS",
        "--out", apk, work / "aligned.apk", env=password)
    run(bt / "apksigner", "verify", apk)
    run(bt / "zipalign", "-c", "4", apk)
    require(run(aapt, "dump", "packagename", apk).strip() == RRO, "Wrong overlay identity")
    manifest = run(aapt, "dump", "xmltree", apk, "--file", "AndroidManifest.xml")
    require(TARGET in manifest and "uses-permission" not in manifest, "Wrong overlay manifest")
    mapping = run(aapt, "dump", "xmltree", apk, "--file", "res/xml/overlays.xml")
    require(mapping.count("E: item") == 1 and "raw/configuration" in mapping, "Wrong mapping")
    with zipfile.ZipFile(apk) as z:
        require(not any(n.endswith((".dex", ".so")) for n in z.namelist()), "Unexpected code")
        require(z.read(RAW) == xml, "Resource bytes changed")
    return apk.read_bytes()


def build(source, output):
    sdk = Path(os.environ.get("ANDROID_SDK_ROOT") or os.environ["ANDROID_HOME"])
    tools = sdk / "build-tools" / os.environ.get("ANDROID_BUILD_TOOLS_VERSION", "36.1.0")
    require(digest(source.read_bytes()) == OEM, "Unsupported Customizer APK")
    require(run(tools / "aapt2", "dump", "packagename", source).strip() == TARGET,
            "Unexpected Customizer package")
    with zipfile.ZipFile(source) as z:
        stock = z.read(RAW)
    changed, offset = edit(stock)
    with tempfile.TemporaryDirectory() as work:
        apk = signed_overlay(Path(work), changed, tools, sdk / "platforms/android-34/android.jar")

    # Ship only the signed wrapper. The installer supplies the raw XML from the TV.
    require(apk.count(changed) == 1, "Expected one uncompressed resource")
    before, after = apk.split(changed)
    files = {f: (ROOT / "module" / f).read_bytes() for f in SCRIPTS}
    require(f"version={VERSION}" in files["module.prop"].decode().splitlines(), "Version mismatch")
    files["before.bin"] = before
    files["after.bin"] = after
    files["payload.sh"] = (
        f"OEM_SHA={OEM}\nSTOCK_SHA={STOCK}\nEDITED_SHA={digest(changed)}\n"
        f"OFFSET={offset}\nRRO_SHA={digest(apk)}\n"
    ).encode()
    require(all(stock not in data and changed not in data for data in files.values()),
            "Unexpected OEM XML in ZIP")
    output.mkdir(exist_ok=True, parents=True)
    archive = output / ARCHIVE
    with zipfile.ZipFile(archive, "w", compression=zipfile.ZIP_DEFLATED) as z:
        for name, data in files.items():
            z.writestr(name, data)
    with zipfile.ZipFile(archive) as z:
        require(z.testzip() is None and z.read("before.bin") + changed + z.read("after.bin") == apk,
                "Invalid ZIP reconstruction")
    checksum = f"{digest(archive.read_bytes())}  {archive.name}\n"
    (output / "SHA256SUMS.txt").write_text(checksum)
    print("Active configuration SHA-256", digest(changed))
    print("Reconstructed overlay SHA-256", digest(apk))
    print(checksum, end="")


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("customizer", type=Path)
    cli.add_argument("--out", type=Path, default=ROOT / "build")
    options = cli.parse_args()
    build(options.customizer, options.out)

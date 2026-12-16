#!/usr/bin/env python3
"""Read-only Google TV notification checks on an already authorized ADB device."""

import argparse
import hashlib
import re
import subprocess
import xml.etree.ElementTree as ET


APP = "local.tv.hue"
LAUNCHER = "com.google.android.apps.tv.launcherx"
CUSTOMIZER = "org.droidtv.leanbackcustomizer"
CONFIG = "content://tvlauncher.config/configuration"


def common_apps(data):
    """Return only the common OEM list. Missing or ambiguous data is unknown."""
    if not data or b"<!DOCTYPE" in data.upper():
        return None
    try:
        root = ET.fromstring(data)
    except (ET.ParseError, LookupError, ValueError):
        return None
    blocks = root.findall("./country[@value='all']/notifications-allowed-apps")
    if root.tag != "configuration" or len(blocks) != 1:
        return None
    names = set()
    for app in blocks[0]:
        name = app.get("package_name", "")
        if app.tag != "app" or not name or name.strip() != name:
            return None
        names.add(name)
    return names


def notice_ids(data):
    """Inspect Android notification keys for system user 0 and global notices."""
    if data is None:
        return None
    ids = set()
    for line in data.splitlines():
        if not line.strip():
            continue
        fields = line.strip().split(b"|", 3)
        if len(fields) != 4 or not fields[0].lstrip(b"-").isdigit() or not fields[2].lstrip(b"-").isdigit():
            return None
        if fields[0] in (b"0", b"-1") and fields[1] == APP.encode():
            ids.add(fields[2])
    return ids


def permission_state(data):
    """Ignore the requested-permissions list and other Android users."""
    user = re.search(rb"(?ms)^    User 0:.*?(?=^    User \d+:|^  [^ \n]|\Z)", data)
    if user:
        perm = re.search(rb"android\.permission\.POST_NOTIFICATIONS: granted=(true|false)\b", user[0])
        if perm:
            return "granted" if perm[1] == b"true" else "denied"
    return "unknown"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("-s", "--serial", required=True, help="device serial from adb devices")
    parser.add_argument("--adb", default="adb", help="path to adb")
    parser.add_argument("--notifications", action="store_true",
                        help="also check for the app's active update and test notifications")
    args = parser.parse_args()

    def read(*command):
        try:
            return subprocess.check_output(
                [args.adb, "-s", args.serial, "shell", *command],
                stderr=subprocess.DEVNULL, timeout=15)
        except (OSError, subprocess.SubprocessError):
            return None

    api = (read("getprop", "ro.build.version.sdk") or b"").strip()
    if not api.isdigit():
        print("Android API unknown. Check adb, the selected device and debugging authorization.")
        return 1
    print("Android API", api.decode())
    for package in (APP, LAUNCHER, CUSTOMIZER):
        data = read("dumpsys", "package", package) or b""
        match = re.search(rb"(?m)^\s*versionName=([a-zA-Z0-9._+-]{1,100})\s*$", data)
        print(package, match[1].decode() if match else "unknown or not installed")
        if package == APP and int(api) >= 33:
            print("POST_NOTIFICATIONS for user 0", permission_state(data))

    listeners = read("settings", "--user", "0", "get", "secure", "enabled_notification_listeners")
    listed = "unknown"
    if listeners and b"/" in listeners and b" " not in listeners:
        names = {item.split(b"/", 1)[0] for item in listeners.strip().split(b":")}
        listed = "yes" if LAUNCHER.encode() in names else "no"
    print("Google TV in the notification access setting for user 0", listed)
    xml = read("content", "read", "--uri", CONFIG, "--user", "0")
    names = common_apps(xml)
    if names is None:
        print("OEM notification list and SHA-256 unknown (unavailable or unexpected XML).")
    else:
        print("Active XML SHA-256", hashlib.sha256(xml).hexdigest())
        print("Common OEM list, exact entry:", "yes" if APP in names else "no")
        print("Common OEM list, prefix match including exact:",
              "yes" if any(APP.startswith(name) for name in names) else "no")
    if args.notifications:
        ids = notice_ids(read("cmd", "notification", "list"))
        for key, label in ((b"31533", "update"), (b"31534", "test")):
            state = "unknown" if ids is None else ("yes" if key in ids else "no")
            print(f"Android lists {APP} {label} notice {key.decode()}: {state}")
    print("Only a visual check of the Google TV dashboard can confirm the card and unread indicator.")
    return int(names is None)


if __name__ == "__main__":
    raise SystemExit(main())

"""Enter a Philips TV PIN on an already authorized ADB computer."""
import argparse
import getpass
import re
import subprocess
import sys


def select_serial(adb, serial=None):
    """Choose one online device before requesting a PIN and keep that target fixed."""
    devices = subprocess.run([adb, "devices"], capture_output=True, timeout=8, text=True)
    if devices.returncode:
        sys.exit("Could not list devices. Check adb devices.")
    rows = [line.split() for line in devices.stdout.splitlines()
            if line.strip() and not line.startswith(("List of devices attached", "*"))]
    if not rows:
        sys.exit("No devices found. Connect the TV and check adb devices.")
    if serial is None:
        if len(rows) != 1:
            sys.exit("Multiple devices found. Run adb devices and specify the TV with --serial SERIAL.")
        serial = rows[0][0]
    matches = [row for row in rows if row[0] == serial]
    if len(matches) != 1 or len(matches[0]) < 2:
        sys.exit("TV not found or ambiguous. Check adb devices and --serial.")
    if matches[0][1] == "unauthorized":
        sys.exit("Authorize this computer on the TV first, then try again.")
    if matches[0][1] != "device":
        sys.exit("TV is not online. Reconnect it and check adb devices.")
    return serial


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("-s", "--serial", help="TV serial from adb devices (required for multiple devices)")
    parser.add_argument("--adb", default="adb")
    opts = parser.parse_args()
    if not sys.stdin.isatty():
        sys.exit("Run in an interactive terminal.")
    serial = select_serial(opts.adb, opts.serial)
    print("Selected ADB device:", serial)
    print("On the TV, open the PC / Mac · ADB guide and choose Request PIN. Keep the Philips prompt open.")
    pin = getpass.getpass("Enter the four digits from the TV within 30 seconds: ")
    if not re.fullmatch(r"[0-9]{4}", pin):
        sys.exit("Expected four digits.")
    result = subprocess.run([opts.adb, "-s", serial, "shell", "-T",
                             "content", "write", "--uri", "content://local.tv.hue.tvapi/pin"],
                            input=pin.encode("ascii"), capture_output=True, timeout=8)
    if result.returncode or result.stderr or result.stdout.strip():
        sys.exit("Transfer failed. Check ADB and start a fresh PC pairing request.")
    print("Check the pairing result on the TV.")


if __name__ == "__main__":
    try:
        main()
    except (OSError, subprocess.TimeoutExpired):
        sys.exit("ADB is unavailable or timed out. Check adb devices and try again.")

"""Enter a Philips TV PIN on an already authorized ADB computer."""
import argparse
import getpass
import re
import subprocess
import sys


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("-s", "--serial", required=True, help="TV serial from adb devices")
    parser.add_argument("--adb", default="adb")
    opts = parser.parse_args()
    if not sys.stdin.isatty():
        sys.exit("Run in an interactive terminal.")
    print("Choose PC · ADB on the TV. Keep the Philips prompt open.")
    pin = getpass.getpass("Four digits from TV: ")
    if not re.fullmatch(r"[0-9]{4}", pin):
        sys.exit("Expected four digits.")
    result = subprocess.run([opts.adb, "-s", opts.serial, "shell", "-T",
                             "content", "write", "--uri", "content://local.tv.hue.tvapi/pin"],
                            input=pin.encode("ascii"), capture_output=True, timeout=8)
    if result.returncode or result.stderr or result.stdout.strip():
        sys.exit("Transfer failed. Check ADB and start a fresh PC pairing request.")
    print("Check the pairing result on the TV.")


if __name__ == "__main__":
    main()

# Ambilight + Hue notifications for Philips Google TV

[Download the Magisk module](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/tag/hue-notifications-v1.0.0) · [Check a TV without root](STOCK-TV.md) · [Request for TP Vision](OEM-REQUEST.md)

This optional module lets the Google TV dashboard consider update notifications from `local.tv.hue`. On the reference OLED909, an unread update produced a blue counter beside Settings and a blue dot on the card. Selecting it opened the app to review the update. Google TV controls whether a card appears, its colour and when the indicator clears.

**Scope of the test.** The full dashboard test used an isolated copy of the app and a matching test overlay. For this release, the installer reconstructed the signed overlay for `local.tv.hue` in a temporary directory on the same TV. Its hashes matched the local build. The release overlay has yet to be activated and tested visually with the regular package.

## Compatibility

- Reference TV: Philips 65OLED909/12 running Android 14, TPM231WW_R.201.100.228.214, Google TV Launcher 1.0.1041211748, Philips Leanback Customizer 2.5 (15) and Magisk 31.1.
- The installer requires Android 14, platform TPM231WW_R, Google TV for user 0 and matching Customizer APK and active XML hashes. Other models, launcher versions and Android users are unverified. A model number alone cannot confirm compatibility.
- Use [Ambilight + Hue 1.15-test36](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/tag/v1.15-test36) for the diagnostic button. Scheduled notifications first appeared in 1.15-test32. The module cannot add the updater to an older app.
- The module requires an existing Magisk installation. It has no Zygisk, LSPosed or Frida dependency. It neither grants notification permission nor installs updates.

**Scope of the list entry.** The tested launcher compares package name prefixes. Adding `local.tv.hue` can also admit notifications from other installed packages whose names begin with that string. The list applies to the package across channels. Only install this module if that scope is acceptable.

## Install and test

1. Download **Ambilight-Hue-GoogleTV-Notifications-1.0.0-Magisk.zip** and compare its SHA-256 with **SHA256SUMS.txt**. Keep the ZIP intact. GitHub's automatic source archives are for developers.
2. On the TV use **Magisk → Modules → Install from storage**. If the installer reports a mismatch, leave the original configuration in place.
3. Restart the TV. After boot completes, open **Magisk → Modules → Ambilight + Hue → Action** to read the status. When it says **Enabled and verified**, restart a second time so Google TV reads the changed configuration. The module never reboots the TV on its own.
4. After the second boot, check for **Active**. If Magisk has no Action button, read the status with `adb shell su -c 'cat /data/adb/modules/ambilight_hue_notifications/status.txt'`.
5. In Ambilight + Hue open **Advanced settings → Check for updates**. Choose an automatic interval if you want real update alerts and allow notifications. Enable **Include beta releases** if desired.
6. In **Update diagnostics** choose **Test notification**. Go Home and check the icon beside Settings **before** opening the dashboard. Look for an Ambilight + Hue card, select it and press OK. The app checks for available releases. With the latest build installed it may say you are up to date. No download starts without confirmation.

The diagnostic notice uses ID 31534. Real update notices use 31533. A scheduled check posts only once per eligible version. [Read-only checks](STOCK-TV.md) can distinguish Android delivery from dashboard display.

## Remove or replace

Disable or remove **Ambilight + Hue • Google TV notifications** in Magisk and reboot. The overlay then disappears from the system view. Check the original XML hash with `check_tv.py`. A further restart can refresh stale launcher UI. Remove the old module and reboot before installing another build, because builds use separate signing keys. The original Philips APK stays on the TV. No launcher data or bridge settings need to be cleared.

## How it works

The module adds one line to the common `notifications-allowed-apps` block in the Customizer's `raw/configuration` resource. The ZIP carries the two parts of a signed resource-only Android overlay surrounding the uncompressed XML. The installer reads that XML from the TV, inserts the entry, and verifies both the resulting resource and the complete APK before staging it under `system/product/overlay`. It ships no original Philips APK or full configuration.

Before mounting, a short script checks the platform, original APK and overlay. A mismatch disables the module and takes its payload out of the mount path. Once Android has booted, a bounded script activates the overlay for user 0 and checks the effective configuration. It tries to deactivate on a failed configuration check. It leaves no background watcher. The [Magisk module guide](https://topjohnwu.github.io/Magisk/guides.html) describes these boot phases.

| SHA-256 | Expected value |
| --- | --- |
| Philips Customizer APK | `10db386b0db2dd256e39f84856980f9e50e0fca7375b6ba8098595d0ed9eb374` |
| Original XML | `bc42d13e43999039fd05d827f5edea1f1a1cbb53d98fd752d0e62f94afb2c49c` |
| Active XML with the release entry | `7990a4da6ced374efadd91dd0f6be07431a3a88cf185f097374a6a401fcecd07` |

## Build and test

Use Python 3, a JDK with keytool, Android SDK platform 34 and Build Tools 36.1.0. Set `ANDROID_HOME` or `ANDROID_SDK_ROOT`. Run these commands in this directory with one authorized reference TV connected. Keep its original APK local.

```sh
mkdir -p build
adb pull /product/app/leanbackcustomizer/leanbackcustomizer.apk build/leanbackcustomizer.apk
python3 build_module.py build/leanbackcustomizer.apk
python3 test_module.py -v
```

Local tests also use a POSIX shell, unzip and shasum. The builder signs with a fresh temporary key and writes the module and its checksum to `build/`. Different builds have different APK and ZIP hashes. The tests reconstruct the signed APK and simulate activation, removal from the mount path on an incompatible firmware change, and failure cases. Only a physical display check can verify the launcher UI.

# Earlier native releases

These notes describe earlier builds. For 1.15, see the [installation guide](INSTALL.md).

## Tested native setup for 1.12

| Component | Verified value |
| --- | --- |
| TV | Philips 65OLED909 |
| Firmware | `TPM231WW_R.201.100.146.220` (build `3000428`) |
| Kernel | `5.15.180-android14-11-00042-g766efc243647-dirty` |
| Release | 1.12, Android versionCode 13 |
| Android package | `local.tv.hue` |
| Native service | `org.droidtv.alhuewizard/org.droidtv.ambihue.HueService` |
| TV API | HTTPS, port 1926, JointSPACE v6 |
| Compatible lights | `Color light` and `Extended color light`, up to 10 |

The OLED808 tester has additionally confirmed the rootless setup and synchronization on TPM231WW_R.201.100.228.212, including restore on standby and resume on wake. See [Compatibility](COMPATIBILITY.md). Other models and firmware versions require verification. White ambiance lights are intentionally excluded, matching the native application's color-light requirement. Two color lights were configured and tested.

## Added in 1.10

- Choose **App pairing** to authorize the launcher directly on the TV. On first use, enable **Ambilight + Hue pairing** in Accessibility settings, return to the launcher, and choose App pairing again.
- Philips displays a system PIN prompt that blocks ordinary app input. The helper reads that specific prompt and completes authorization while it remains open. Do not close the prompt yourself.
- The helper processes the PIN only during an explicit pairing attempt. PINs and credentials are not logged. After pairing, the helper can be disabled; normal On/Off control does not require Accessibility.
- The app verifies authenticated TV API access before replacing existing credentials. Updating from 1.9 preserves existing pairing; already paired users do not need to pair again.
- Verified on the owner's OLED909 on November 4, 2026: grant returned `SUCCESS`, followed by an authenticated `HueLamp/power` read with HTTP 200. This test verifies API authorization, not a new full native-wizard or optical synchronization test.

## Added in 1.9

- Localize every launcher label, action, progress and selection-screen message from the TV system language: Czech, English, German, French and Spanish; other languages use English.
- The previous hard-coded Czech label **Konfigurovat žárovky** is now **Configure bulbs** on an English TV.
- The native Philips wizard is not part of this APK. Hue Bridge Pro compatibility has not been verified: the launcher and native wizard were tested only with Hue Bridge V2. Do not claim Bridge Pro support until it has been tested on a compatible TV firmware.
- Version 1.9 retains the original Hue launcher signing identity and can be installed as an in-place update over release 1.8 with `adb install -r`. Existing TV API pairing is preserved.

## Fixed in 1.8

Send HTTP headers and the command body in one socket write. On the tested TV, separate writes caused HTTP 200 acknowledgements without applying the command. Verify the switch on a new authenticated TLS connection, notify the native service before verification can time out, and retry a transient read or one unapplied command within a bounded recovery sequence. Authentication and certificate failures remain errors. Actual light synchronization is still independently controlled by Philips' service.

## Added in 1.7

Persistent, rotating diagnostics correlate button requests, API stages, failures and read-only follow-up checks. Success messages distinguish the saved switch from actual light synchronization. See [Diagnostics](DIAGNOSTICS.md) for safe ADB export and limitations.

## Fixed in 1.6

The Android launcher now always connects to its own TV through **`127.0.0.1:1926`**. It ignores obsolete saved LAN/VPN addresses, so changing the TV IP no longer breaks the On/Off buttons. Certificate pinning, Digest authentication and native service notifications remain in place.

A factory reset can invalidate old API credentials independently of the IP address. After a wipe, complete fresh **TV API pairing and provisioning** as described in the installation guide. Updating the APK preserves current private credentials; it cannot make invalid pre-wipe credentials valid again.

An optional **root-only Magisk module** repairs remote confirmation in the original Philips wizard. It is separate from the launcher APK; see [Native wizard runtime fix](WIZARD-RUNTIME.md). The launcher itself does not require root.

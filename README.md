# Ambilight + Hue for Philips Android TV and Google TV

Synchronise Hue colour lights with compatible Philips Android TV or Google TV models running Android 8 or later. Choose Ambilight Air or JointSpace for Direct Sync, or use the TV’s built-in Philips Hue service where available. Titan OS is unsupported.

## Development preview · 1.15.1-test56 · build 134

[**Download test56**](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test56/Ambilight-Hue-1.15.1-test56.apk) · [Full release notes and test results](docs/RELEASE-1.15.1-test56.md) · [Install and pair](docs/INSTALL.md) · [Export diagnostics](docs/DIAGNOSTICS.md#export-a-zip-on-the-tv)

Test56 fixes a recovery loop after an unanswered Direct Sync start. It improves white light restoration, native Bridge verification, Ambilight Air feedback and French translations. The [pairing guide](docs/INSTALL.md#enter-a-tv-pin-from-a-computer) now covers Mac Terminal and Windows PowerShell.

If **Restore lights** blocks access to the menu, install the test56 APK over your existing version. Keep your app data. With the original Bridge online and no other app streaming to the area, select **Restore previous state** once and allow about 15 seconds.

It includes the [test51 improvements](docs/RELEASE-1.15.1-test51.md) to Air reliability, Bridge discovery, Hue area selection and diagnostics. Use 1–10 standard Philips Hue colour lamps with one Entertainment channel per lamp. Gradient and third-party lights are outside this preview.

From 1.15 or test41–test55, open **Advanced settings → Check for updates**, enable **Include beta releases** and check again. For a manual update, stop sync and install the APK over the existing app. Confirm installation and reopen the app.

**Prefer stable?** [Download the latest stable APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/latest/download/Ambilight-Hue-latest.apk) · [Stable 1.15 release notes](docs/RELEASE-1.15.md) · [Compatibility](docs/COMPATIBILITY.md)

![Ambilight + Hue artwork](artwork/ambilight-hue-approved.png)

## Authors

- **johnfromul** — project author
- **Toengel** — co-author · [Toengel’s Philips blog](https://toengel.net/philipsblog) · [Support Toengel via PayPal](https://www.paypal.me/PhilipsToengel)

## Confirmed Hue light sync

| Philips TV | Platform | Working configuration | Confirmation |
| --- | --- | --- | --- |
| 55POS901F/12 | QM161E | Direct Sync via JointSpace | ✅ Project testing |
| 65PUS7303/12 | TPM171E | Direct Sync with Bridge Pro via JointSpace | ✅ Community report · test52 |
| 55OLED854/12 | TPM191E | Direct Sync with Bridge Pro via JointSpace Measured | ✅ Community report · test52 |
| OLED806 | TPM211EA | Direct Sync with Bridge Pro and JointSpace set to Automatic | ✅ Community report |
| 55OLED808/12 | TPM231WW | Direct Sync and native mode with Bridge V2 | ✅ Project testing |
| 65OLED809 | TPM231WW | Native mode with a standard Hue Bridge and 10 lights | ✅ Community report |
| 65OLED909/12 | TPM231WW | Direct Sync with Bridge V2 or Pro and native mode with V2 | ✅ Project testing |

These results cover the specific setups tested during 1.15 development or reported by users. See [firmware details and community reports](docs/COMPATIBILITY.md#community-reports).

### Virtual bottom position · test56 preview

For a light centred below a three-sided TV, use **Direct Sync → Light settings → Position → B – Virtual** with JointSpace. The app averages the two lowest side colours. Four-sided TVs continue to use their bottom LEDs. See [position setup and limitations](docs/DIRECT-SYNC.md#jointspace-bottom-position-since-test54).

### Philips Wireless Home Speakers · test56 preview

Select **Philips Wireless Home Speakers** on the main screen to open the TV’s controls for compatible speaker LEDs. This works independently of Hue. The TV must provide an accessible speaker menu, even if it is hidden in the normal settings. See [pairing and Wi-Fi limits](docs/AIR-SETUP.md#philips-wireless-home-speakers) and the [OLED810 report](docs/COMPATIBILITY.md#oled810-and-taw6205-speaker-leds).

Separately, an [OLED810 owner](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/issues/2) reported that five Hue lights followed Air on 1.15, with two unexpected stops. We still need confirmation of the test51 changes on that TV.

## Choose how to sync

| Mode | When to use it | Setup |
| --- | --- | --- |
| Direct Sync | You have a Hue Bridge V2 or Pro and a compatible TV colour source. The app streams to a Hue Entertainment area. | Start on the main screen. [Direct Sync guide](docs/DIRECT-SYNC.md) |
| Native mode | Your TV has the original Philips service and a compatible V2 setup. Philips controls the lights. | Stop Direct Sync and open **Advanced settings → Native mode**. [Native setup](docs/INSTALL.md#native-mode) |

Keep TV Ambilight on. Use one sync mode at a time. Direct Sync and native V2 on compatible TVs work without root. Native Pro requires a separate compatible module. The app checks whether the TV supports it before changing the native configuration.

### Direct Sync

**Test54** — Both Hue pairing and speaker setup offer **Open without assistance** first. Use the optional helper if your remote cannot navigate the Philips wizard. JointSpace Auto uses Measured on TPM231WW 201.100.107.002 and 201.100.228.214.

**Ambilight Air setup in 1.15, test51 and test52** — To use **Open Ambilight Air settings** in the app, temporarily enable the Android Accessibility helper and wait for the Air receiver to be ready. QR pairing, the receiver itself and normal sync work with the helper off. See [Air setup and the alternative using ADB](docs/AIR-SETUP.md).

- Pair the Bridge over HTTPS, pair the app with your TV and select your lights in a Hue Entertainment area. Check the behaviour after sync in the Hue mobile app.
- Use [Ambilight Air](docs/AIR-SETUP.md) for effects supplied by the TV. With JointSpace, try **Automatic** first. **Measured** follows the picture. **Processed** may follow the TV’s Ambilight style or return black, depending on firmware.
- Assign positions, identify lights and adjust brightness and smoothing. Hold **OK** on controls marked ⓘ for help. Stop syncing before changing Bridges, lights or colour sources.
- [Ambisleep and Lounge](docs/DIRECT-SYNC.md#ambilight-air-in-115) can work with Air. Android may block the network in standby.

### Native V2 with Bridge Pro on the same network

On some firmware Philips discovery can stall after a restart. If prompted, turn native sync off, disconnect only Pro and leave V2 connected. Restart the TV only if Philips is stuck. Start V2 and let the lights follow Ambilight for 20 seconds before reconnecting Pro. The app can reuse a verified connection while the same Philips service remains available. Hold **OK** on Start for instructions, or on Stop after skipped boot recovery.

## Optional features for rooted TVs

The app can offer additional status checks and a temporary Lounge network exemption on supported OLED909 firmware. The separate [Google TV notifications module](google-tv-notifications/README.md) enables scheduled checks on compatible systems.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

## Documentation

[Technical notes](docs/TECHNICAL.md) · [Diagnostics](docs/DIAGNOSTICS.md) · [Build from source](docs/BUILD.md) · [Changelog](CHANGELOG.md) · [Earlier native versions](docs/NATIVE-HISTORY.md)

The source is in `src/`, `native/`, `res/` and `assets/`. The `release/` directory contains historical packages. Use [GitHub Releases](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases) for current builds.

## Project status and attribution

This unofficial personal project is independent of Philips and Signify. Philips, Ambilight and Hue names and associated marks belong to their respective owners. No open-source licence has been selected for this publication. Public availability alone does not grant reuse rights. Private signing keys are excluded.

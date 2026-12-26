# Ambilight + Hue: experimental Android 5 port

This fork adapts [the original Ambilight + Hue project](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV) for Android 5.1/API 22. It has been tested on a Philips 65PUK7120/12 (QV151E) with firmware 0.5.38.219 and a Hue Bridge Pro using Direct Sync and JointSpace API 5. Other Android 5 devices are unverified.

**This fork has not been tested on an Android 8 or newer TV.** Native mode remains in the code for compatible newer TVs, but its behaviour in this fork is unverified.

- The QV151E cannot reliably report native Hue or Ambilight power status. Direct Sync requires explicit consent to operate without those checks; keep native Hue sync off and Ambilight on.
- Automatic resume after boot/wake and switching selected lights off on standby were tested on this TV. Power or network loss before standby is detected can prevent immediate switch-off.
- Native Philips integration, TV QR pairing and Ambilight Air are not available on this TV. Bridge stream interruptions and automatic recovery have been observed. Ownership checks timed out while waiting for HTTPS responses; the underlying cause remains under investigation.
- Backup/restore has automated tests but has not been validated end-to-end on the TV.
- **Updates are manual via ADB.** The in-app updater and automatic checks are disabled in this port. Sign updates with the same private key to preserve settings.

[Build and device notes](docs/BUILD.md) · [Upstream installation guide](docs/INSTALL.md) · [Upstream compatibility](docs/COMPATIBILITY.md)

![Ambilight + Hue artwork](artwork/ambilight-hue-approved.png)

## Authors

- **johnfromul** — project author
- **Toengel** — co-author · [Toengel’s Philips blog](https://toengel.net/philipsblog) · [Support Toengel via PayPal](https://www.paypal.me/PhilipsToengel)

## Upstream project information

The following compatibility reports and feature descriptions refer to the original Android 8+ project, not verified support in this Android 5 port.

### Confirmed Hue light sync

| Philips TV | Platform | Working configuration | Confirmation |
| --- | --- | --- | --- |
| 55POS901F/12 | QM161E | Direct Sync via JointSpace | ✅ Project testing |
| OLED806 | TPM211EA | Direct Sync with Bridge Pro and JointSpace set to Automatic | ✅ Community report |
| 55OLED808/12 | TPM231WW | Direct Sync and native mode with Bridge V2 | ✅ Project testing |
| 65OLED809 | TPM231WW | Native mode with a standard Hue Bridge and 10 lights | ✅ Community report |
| 65OLED909/12 | TPM231WW | Direct Sync with Bridge V2 or Pro and native mode with V2 | ✅ Project testing |

These results cover the specific setups tested during 1.15 development or reported by users. See [firmware details and community reports](docs/COMPATIBILITY.md#community-reports).

### 🟠 Under investigation · OLED810 and Philips TAW6205

Two OLED810 owners reported duplicate “LED 2” entries when configuring a pair of TAW6205 speakers. One explicitly confirmed that neither speaker followed Ambilight. We are [investigating the speaker LED issue](docs/COMPATIBILITY.md#oled810-and-taw6205-speaker-leds). Hue light sync on the OLED810 remains unconfirmed.

## Choose how to sync

| Mode | When to use it | Setup |
| --- | --- | --- |
| Direct Sync | You have a Hue Bridge V2 or Pro and a compatible TV colour source. The app streams to a Hue Entertainment area. | Start on the main screen. [Direct Sync guide](docs/DIRECT-SYNC.md) |
| Native mode | Your TV has the original Philips service and a compatible V2 setup. Philips controls the lights. | Stop Direct Sync and open **Advanced settings → Native mode**. [Native setup](docs/INSTALL.md#native-mode) |

Keep TV Ambilight on. Use one sync mode at a time. Direct Sync and native V2 on compatible TVs work without root. Native Pro requires a separate compatible module. The app checks whether the TV supports it before changing the native configuration.

### Direct Sync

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

The source is in `src/`, `native/`, `res/` and `assets/`. The `release/` directory contains historical upstream packages, not builds of this port.

## Project status and attribution

This unofficial personal project is independent of Philips and Signify. Philips, Ambilight and Hue names and associated marks belong to their respective owners. No open-source licence has been selected for this publication. Public availability alone does not grant reuse rights. Private signing keys are excluded.

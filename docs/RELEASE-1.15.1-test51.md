# Ambilight + Hue 1.15.1-test51

**Updated test51 · Android version code 130** replaces the original build 129. This update keeps whites and greys neutral and reduces colour flashes as Hue lights fade to black.

> [!IMPORTANT]
> **Already running test51?** Stop sync, download the new APK below and install it over the existing app. Keep the existing app installed to preserve your settings and pairings. Both builds display 1.15.1-test51, so the in-app updater will not offer this replacement to users of build 129.

This preview addresses two ways Ambilight Air could stop during a film even while the picture kept playing. It also improves light selection on larger Hue Bridges, adds options for unreachable lamps and lets you export diagnostics directly from the TV.

## Install the preview

- **From 1.15 or test41–test50**, open **Advanced settings → Check for updates**, enable **Include beta releases** and check again. Confirm the Android installation and reopen the app.
- **For manual installation**, stop sync and install [Ambilight-Hue-1.15.1-test51.apk](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test51/Ambilight-Hue-1.15.1-test51.apk) over the existing app to keep your pairings and settings. The Android version code is **130**. You can verify the file against [SHA256SUMS.txt](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test51/SHA256SUMS.txt).
- **To stay on stable 1.15**, leave beta releases off and skip this preview. Turning off beta releases after installing test51 affects future checks. It does not roll back the installed app.

Use a compatible Philips Android TV or Google TV running Android 8 or later. Direct Sync supports Hue Bridge V2 and Pro. This preview covers **1–10 standard Philips Hue colour lights with one Entertainment channel per lamp**. Gradient products, multi-zone fixtures, third-party lamps and speaker LEDs remain outside this test.

## Neutral colours and fading to black

- **White and grey stay neutral.** In JointSpace Direct Sync, the previous colour correction could turn a white logo on a black screen slightly blue. The correction now leaves equal RGB values unchanged and fades in gradually as colours become more saturated. Small channel differences from very dark TV zones are reduced to prevent purple flashes.
- **More stable fades.** Each lamp now uses separate thresholds for fading out and lighting up again. After calibration and brightness scaling, the lamp receives black when its strongest RGB channel falls to 64 or below. It resumes at 96 or above on a 0–65,535 scale. This applies to normal Direct Sync with JointSpace or Air. Manual calibration previews remain available.
- **What to expect.** A moving white logo can still light up the matching lamp. The app does not detect or suppress screen savers. Some extremely faint details may disappear near black. Very dim output can still look different depending on the lamp, diffuser and calibration.
- **Diagnostics.** The log now counts lamp outputs between snapshots and records the largest difference between RGB channels and the lowest nonzero peak. This helps distinguish a brief colour change in the outgoing data from flicker observed at the lamp.

## Colour checks

On an OLED909 with a Hue Bridge Pro and two Hue colour lights, we tested grey, dark grey, black and bright and dim red/blue split patterns. During ten minutes with a moving white logo on black, all 4,418 nonzero lamp values in the complete diagnostic intervals had equal red, green and blue components. The remaining 24,844 values were black. We checked the interval that contained only the logo separately from a coloured TV notification.

Replaying the same 510 recorded TV frames through both versions produced 370 non-neutral lamp outputs in the previous build and zero in this build. All 87,998 comparisons of selected saturated colours matched the previous correction. These checks cover app output. A separate low-light observation suggested possible slight flicker at constant RGB values, so feedback from other lamps is welcome.

## Ambilight Air during dark scenes and HDMI changes

The two safeguards below apply to **running Air sessions on Philips build 3000669**. They address the symptoms reported in [issue #2](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/issues/2).

1. **Conflicting TV status during dark scenes.** Some TV status readings can say Off while Air is still sending valid colours. After a recent On reading, two consecutive Off readings with dim, neutral frames trigger a separate check of the selected Ambilight style. Only an explicit Off in that menu confirms this shutdown. Dark frames alone cannot end the session.
2. **A failed menu request followed by Off.** If the menu cannot be read, the TV can return Off through a fallback request. The app now treats that result as unconfirmed and retries after two seconds. Repeated failures do not extend the existing timeout. Initial startup, the older PIN-based status check and JointSpace Measured keep their previous rules.

A confirmed Ambilight shutdown, enabling native Hue sync or pressing **Stop** still ends Direct Sync. If the TV stops sending Air frames before reporting Off, you may need to turn Ambilight on and select **Retry**. If the TV cannot confirm a shutdown, you can always use **Stop**.

**HDMI signal loss** can leave the TV displaying a grey message on black while Air continues sending colours. Hue may stay lit or follow the message. Test51 does not switch the lights off automatically when a cable is unplugged.

## Bridges, areas and lights

- **Larger installations.** The app resolves channels against devices in the selected Entertainment area. A multi-channel device elsewhere on the Bridge no longer blocks a valid selection. The app still rejects ambiguous channel assignments in the selected area. Inventory responses can be up to 2 MiB. Single-resource and authentication responses retain the 256 KiB limit.
- **Light settings.** A failed request and an empty area now have different messages. Save stays disabled until the selection is valid. The app reuses resource IDs and reads current lamp states when taking a snapshot for restoration.
- **Unreachable lamps.** At startup the app checks availability a second time before asking you to retry, cancel or continue with reachable lights. Continuing manually can create a matching Entertainment area if needed. Your saved selection stays intact.
- **Automatic skipping is off by default.** Enable **Advanced settings → Skip unreachable lights automatically** to use an existing area matching the reachable lights. If no matching area exists, the app asks for help. It never creates an area unattended for a temporary subset.
- **Bridge discovery.** Search shows the remaining time and the number of Bridges found, retries once and reports address resolution errors. Typing an IPv4 address updates the displayed Bridge and pairing status. Incoming discovery results preserve your edits.
- **Reconnects.** Direct Sync can verify a known Bridge at its saved address, checks who owns the Entertainment area before streaming and spaces out retries when reconnecting.

## Setup and recovery

- **Ambilight Air wizard.** As in 1.15, **Open Ambilight Air settings** requires the Android Accessibility helper and either a ready receiver or saved Air setup. Check that the helper is off after the wizard. QR pairing, the local receiver and normal Air sync work with it off. The [Air guide](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test51/docs/AIR-SETUP.md) also explains how one OLED810 owner opened the wizard using ADB. This is a documentation correction.
- **Older TVs with a PIN window.** QR pairing remains the default where available. If the Philips PIN prompt blocks the app, you can now enter the PIN from a computer already authorised for ADB. Follow the [PC pairing steps](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test51/docs/INSTALL.md#enter-a-tv-pin-from-a-computer). The app accepts one transfer during the request and opens no network listener.
- **Troubleshooting.** Direct Sync errors include an operation ID and a retry action. Native saves identify the failed step and report recovery. The source menu explains Air, Measured and colour correction. The firmware label can use a paired TV API when system properties are unavailable.

## Verification and remaining checks

- **59 automated tests passed**, including neutral colour transitions, per-lamp fading, a simulated 43-light Bridge, area mapping, unreachable lights, manual IP selection and Air shutdown checks.
- **OLED909/12 with Bridge Pro and two Hue lights.** The same Air session lasted through switches to empty HDMI inputs and about 69 seconds of black video. Colour data returned on the home screen. After Ambilight was deliberately switched off, Retry worked once Ambilight was back on. Manual Stop stayed stopped.
- **Simulated failures.** All 15 scenarios gave matching results on a computer and in a separate test process on the OLED909. The specific menu failure followed by a fallback Off was simulated.
- **OLED810 report.** With the main Ambilight status on, none of 108 simulated variations of the two reported events caused an unexpected stop. Missing status values were modelled. We still need confirmation on the affected OLED810.

Feedback is especially useful from owners of large Bridges, setups with an offline light, older PIN-only TVs and users testing native save and recovery.

## How to report a problem

Reproduce the issue once. Note the local time, TV model and firmware, Bridge model, colour source, what the picture and lamps did, and any operation ID. Then choose **Advanced settings → Export diagnostics to ZIP** before clearing data or reinstalling.

On Android 10 or later, look in `Download/Ambilight+HUE/Diag`. On older TVs use the path shown by the app. The ZIP contains `summary.txt` and diagnostic history. Export saves it locally. Review it for device names, network addresses and identifiers before sharing privately. If you are following up on a forum report, rename the ZIP using your forum nickname.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

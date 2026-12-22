# Ambilight + Hue 1.15

**Direct Sync is now available in the stable release.** You can use a Hue Bridge V2 or Bridge Pro on a compatible Philips Android TV or Google TV without granting root access. If you already use the TV’s built-in Philips synchronisation with V2, you can keep using it under **Advanced settings → Native mode**.

[Download the 1.15 APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15/Ambilight-Hue-latest.apk) · [Installation guide](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15/docs/INSTALL.md) · [Changes since 1.12](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/compare/v1.12...v1.15)

## Upgrading

| Installed version | How to update |
| --- | --- |
| 1.12 or previews up to 1.15-test40 | Stop sync and install the APK over the existing app. Older updaters may reject the renamed repository’s download address. Keep the existing app and its data. |
| 1.15-test41 through test50 | Open **Advanced settings → Check for updates**. Confirm installation in Android and reopen the app. You can leave beta releases off. |
| New installation | Install the APK, enable Ambilight and follow the setup prompts. Use a colour-capable Hue light and keep the TV and Bridge on the same local network. |

The Android package remains `local.tv.hue`. Version 1.15 uses version code **128** and the same signing certificate as 1.12 and test50. The footer shows **v1.15**. To receive stable releases only, leave **Include beta releases** off. An explicit choice from a preview is remembered.

## Choosing a mode

| Mode | Who controls the lights? | Bridge and TV requirements |
| --- | --- | --- |
| **Direct Sync** | The app sends colours to a Hue Entertainment area. | V2 or Pro with HTTPS, compatible colour lights and an available TV colour source. |
| **Native mode** | The TV’s original Philips service handles synchronisation. | V2 on compatible Philips firmware. Older TVs may use the original Philips wizard. Native Pro requires a separate compatible module on a rooted TV. |

Direct Sync opens first. Stop one mode before starting the other. The app checks for conflicts with the original Philips synchronisation and gives it priority. The two modes keep separate Bridge selections.

## Changes since stable 1.12

### Colour sources, timing and calibration

- **Ambilight Air** can follow the TV’s Ambilight effects on supported models. Pair the local receiver through the Philips settings on the TV. No external receiver, proxy or computer is required. The app checks for fresh colour frames and an active Entertainment session before reporting a working Air stream.
- **JointSpace** brings Direct Sync to compatible TVs without Air. **Measured** follows the picture. **Processed** can reflect the selected Ambilight style, depending on firmware. **Automatic** compares the sources and can choose measured when processed only returns black. A warning explains the issue if you select processed manually.
- Choose separate smoothing times from 0 to 2 seconds. Defaults are 0.55 s for Air, 0.75 s for measured, 0.70 s for processed and 0.20 s for Music. **Music** adapts smoothing to incoming colour changes. For music-driven effects, select a Music style on the TV.
- Adjust overall brightness and individual lamp levels. Test colours during Direct Sync, save custom shades and tune corrections by lamp. Neighbouring-zone blending, black-bar compensation and colour correction remain experimental.

### Bridge pairing, Entertainment areas and lights

- Search for multiple Bridges, identify them by name, address and ID, or enter an address manually. The app stores separate profiles. Direct Sync requires HTTPS and checks the Bridge certificate. Native setup can use legacy HTTP for a verified V2 where supported.
- If the router changes a Bridge’s IP address, stop Direct Sync and search again. The app can update the selected profile after checking the certificate, identity and stored authorisation. Philips maintains its own native configuration.
- Choose a Hue Entertainment area or a subset of its lights. Direct Sync can reuse or create a matching area so other lights stay outside the stream. The app shows which area is in use. Set the desired behaviour after sync in the Hue mobile app for that area.
- Both lamp editors use the sides available on the TV. Identify a light with the bulb button, preview its brightness with the sun button and test overall brightness in Direct Sync. Previews restore the previous lighting and return focus to the control you used.
- If a selected light is playing a dynamic Hue scene, the app explains how to stop it or choose a static colour before starting sync. A colour snapshot cannot resume a running animation.

### Startup, recovery and standby

- Direct Sync checks whether it still owns the Entertainment area and can recover from temporary losses of TV colour data, network access or Bridge connectivity. It yields to another owner and shows why it is waiting. A manual stop cancels recovery.
- A previously running Direct Sync session can resume after standby or a TV reboot when the TV, colour source and Bridge are ready. Native recovery checks the saved Philips switch and service activity after boot.
- Air supports **Ambisleep** and **Lounge Light** on compatible TVs. Ambisleep support is enabled by default. Lounge in standby is opt-in. Start Direct Sync before activating the effect. Android may restrict network access in standby.

### Native V2 and two-Bridge setups

- The menu distinguishes the saved switch, TV Ambilight and actual Philips service report. A green message explains that the bulbs may still take a few seconds to respond.
- On affected firmware, the app watches for a V2 connection for up to 45 seconds. It can recover once after an early connection loss and verify a slow start. Manual retry is offered after at least 30 seconds of observed inactivity and stays unavailable during automatic recovery. After Stop, the app checks that Philips has released the Bridge. On supported firmware it verifies the previous power, brightness and static colour of the selected lights and corrects missed changes when safe.
- **If V2 and Pro are both online**, some Philips firmware can stall during discovery. The app warns before a risky start. After a successful V2 connection, it can verify that the same service still knows the same Bridge. A rejected switch to Pro now preserves that confirmation. Actual changes still require fresh checks.
- If warned, turn native sync off, disconnect only Pro and leave V2 connected. Restart the TV only if Philips is stuck. Start V2, let the lights follow Ambilight for 20 seconds and reconnect Pro. A cold boot or service restart may require repeating this. Hold **OK** on Start for help, or on Stop after a skipped boot recovery. Direct Sync can use V2 with both Bridges online.
- Use **Save and switch Bridge** to change a supported native selection while leaving sync off. The app keeps a recovery snapshot during native edits. During **Save – Pair – Sync**, all lamp controls are visibly disabled. Focus moves to the progress message and the result appears once. Dismissing a completed save returns to Native Mode.

### Pairing, settings and navigation

- Pair the app with the TV through the Philips QR screen and Android capture confirmation. This version improves handling of translated pairing prompts. QR pairing and normal Air sync work with Accessibility off. The in-app **Open Ambilight Air settings** button requires the helper during [Air setup](AIR-SETUP.md). Check that it is off afterwards.
- Back up, restore or clear app settings from Advanced settings. Recovery checks protect interrupted operations. Keep backup files private because they contain pairing information. Air configuration can be reset separately in Philips settings.
- Clearer first-run prompts, status colours, dropdown arrows, long-OK help, slider spacing and remote focus. Back returns to the parent menu with the previous selection highlighted. The Android TV 8 launcher banner has also been updated.
- The main screen shows the TV model, firmware, network address, setup progress and app version. Choose the system language or Czech, English, German, French, Spanish or Polish. Polish joins the original five languages. German translations include revised Bridge, restart, scene and status messages.

### Updates, diagnostics and optional root features

- Check GitHub manually or once a day when opening the app. A new version can trigger a prompt and a footer reminder. Check installation permission and recent results in Update diagnostics. Android asks for installation confirmation.
- The updater checks the release channel, branch, package, version and signer. It can pause Direct Sync before installation, resume after cancellation and restore a previously active session when the app reopens after updating.
- Installation permission can be managed inside the update menu. Returning from the Android permission screen can continue the selected update. Expanded diagnostics cover TV pairing, source selection, streaming, Bridge ownership, native start and recovery, light restoration and updates. The app supports longer rotating logs and diagnostic export.
- The same APK includes optional features for supported rooted TVs. On the tested OLED909 firmware these include Philips status checks, automatic Music detection and a temporary app-only network exemption for Lounge. This can increase standby consumption. The TV’s global Low Power Standby setting stays enabled.
- A separate optional Google TV notification module adds scheduled update checks and notification testing on supported systems. It is independent of native Bridge Pro support. If frequent Magisk access pop-ups interrupt viewing, disable access notifications for this app only.

## Compatibility and verification

Requires Android 8 or later and compatible Philips TV services. Titan OS is unsupported. Development testing covered the POS901F (QM161E), OLED808 and OLED909 (TPM231WW). The available sources and native features vary by model and firmware.

The stable menu hides the preview-only shortcut to the original Philips assistant on TVs with in-app native setup. Older TVs that rely on the Philips wizard retain their native entry point.

The stable APK uses the same application code, resources and native libraries as test50. All 54 automated tests passed on the 1.15 source. Physical TV checks were performed during development, including the test50 V2 restart after a rejected Pro selection on the OLED909 with the Hue module disabled and no root access for the app.

**Stable download for bookmarks** · [Ambilight-Hue-latest.apk](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/latest/download/Ambilight-Hue-latest.apk)

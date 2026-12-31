# Ambilight + Hue 1.15.1-test59 · build 165

[Download test59](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test59/Ambilight-Hue-1.15.1-test59.apk) · [SHA256SUMS.txt](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test59/SHA256SUMS.txt) · [Full comparison with test58](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/compare/v1.15.1-test58...v1.15.1-test59)

This beta targets brief interruptions during playback, slow restarts after toggling Ambilight and changes to warm white after repeated pauses. It also adds a tint control for very dark scenes in JointSpace Measured.

## Installation

From test58 (build 164), open **Advanced settings → Check for updates**, enable **Include beta releases** and choose **Check for updates now**. Stop sync before installing, confirm the Android installer and reopen the app. Your existing pairings and settings should carry over.

If you already installed a private test59 with the same version code, the updater will see it as current. Install the linked APK over the existing app to get the final wizard fix. You can also update manually if an older private version does not recognise the beta. Keep your app data.

## Changes since test58 (build 164)

### Fewer interruptions and faster restarts

- **JointSpace Measured and Processed.** Reading colours from the TV now runs independently of sending colours to Hue. If the TV stops returning fresh samples, the app repeats the last delivered lamp values for up to 10 seconds. A longer interruption triggers recovery. Repeated frames do not count as fresh evidence that the TV is still sending colours.
- **Ambilight off and on.** The app checks responsive TVs more frequently and backs off when replies are slow. When resuming the same setup, it can check the Bridge and TV zones in parallel. A confirmed Ambilight Off or a manual Stop takes priority over holding the last colour.
- **Air and Hybrid.** Brief gaps in the Air stream can retain the previous output for up to 1.2 seconds. Hybrid keeps the combined result steady during the gap. Interpretation of all-zero Air stop markers is limited to verified firmware.
- **TV channels.** In Measured, the app checks for actual tuner changes before extending protection against a temporary dark picture. A saved channel alone is insufficient.
- **Diagnostics.** New events record repeated frames, source interruptions, channel changes and recovery, making it easier to distinguish missing colour samples from a lost Bridge connection.

### Restoring lights and rendering dark scenes

- **Warm white.** The app carries the original white temperature and brightness across repeated pauses and recovery. It rechecks the lights after stopping. If a lamp unexpectedly switches to XY colour just after a pause, the app can restore its earlier white setting. It preserves deliberate changes to white temperature and lamps switched off by the user.
- **Colour tint at minimum brightness.** In JointSpace Measured, set a minimum brightness above 0% to use the new tint slider. At 0% tint the glow is neutral, at 100% the picture has its strongest influence. The default tint is 25%. Pure black stays neutral. For a subtle glow during credits, try 1–3% minimum brightness. Philips controls brightness in Native Mode.
- **Dark corners.** On an eight-zone top edge, Measured can give the inner neighbour more weight at L4 and R4 when two dark zones disagree. The adjustment fades out in brighter scenes.

### Setup, menus and languages

- **Setup wizard.** Reopening setup now offers a backup before you make changes and explains that changes are saved as you go. During a zone check, the wizard asks you to reopen it when the check finishes. Switching Bridges has its own message. The existing sync and recovery safeguards remain in place.
- **TV capabilities.** Colour source help follows Air availability. The speaker guide highlights when the app cannot open the Philips menu on that TV. The main screen labels the active Hue Entertainment Area explicitly.
- **Languages.** Updated RGB controls and sample labels, Hybrid and Air colour settings, German formal address and French RGB terminology. The new wizard messages are available in Czech, English, German, French, Spanish and Polish.
- **Updates.** The version parser now recognises two older private test57a tint variants. An older APK with its own parser may still require a manual update.

Hybrid response options, Measured highlights, separate RGB profiles and TPM191E remote PIN entry from test58 remain available.

## Validation and limits

All 141 automated tests passed. On a Philips OLED909, the final APK showed the correct message during two live zone checks and offered backup after each check. The checks left the existing configuration intact.

Earlier tests on the same build before the wizard wording fix covered real Ambilight toggles and simulated interruptions on Hue Bridge V2 and Bridge Pro. In three cycles, sync stopped in 1.27–2.50 seconds and sent colours again in 3.56–4.63 seconds after switching Ambilight back on. After a simulated 30-second interruption of Bridge control requests, sync was running again about 4.1 seconds after access returned on Pro and 4.4 seconds on V2. These timings measure app events on one setup. Physical lamp response and network conditions can vary.

Live tuner switching still needs feedback. The Processed test with the panel off verified continuity with black input only. This preview supports standard Hue colour lights with one Entertainment channel per lamp. Gradient experiments and AirCheck are separate projects.

When reporting an interruption, include the TV model, firmware, colour source and approximate time. Share diagnostics privately and omit pairing codes.

[Installation guide](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test59/docs/INSTALL.md) · [Diagnostics](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test59/docs/DIAGNOSTICS.md)

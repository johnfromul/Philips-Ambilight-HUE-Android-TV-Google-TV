# Ambilight + Hue 1.15.1-test54

This development preview adds a shortcut for Philips speaker LEDs, makes remote control assistance optional and gives three-sided TVs a virtual bottom position in JointSpace. It includes the changes from the intermediate test53 build. Stable 1.15 remains available.

[Download test54](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test54/Ambilight-Hue-1.15.1-test54.apk) · [SHA256SUMS.txt](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test54/SHA256SUMS.txt) · Android version code **132**

## Install or update

From 1.15 or test52, open **Advanced settings → Check for updates**, enable **Include beta releases** and check again. For a manual update, stop sync, install the APK over the existing app and reopen it. Keep the existing installation to preserve settings and pairings. Earlier local test54 builds also use code 132, so the updater may skip them.

## Changes since test52

### Philips speakers and Ambilight Air

- **Philips Wireless Home Speakers** opens the TV’s speaker LED menu from the main screen. The TV handles pairing and LED effects. This shortcut works independently of Hue, leaves the selected colour source alone and starts no virtual receiver. It also explains the Wi-Fi pairing limits. Check the network name and password separately if either exceeds 19 characters. The app reads neither value.
- For Hue lights, use **Pair Ambilight Air**. Wait for the receiver to be ready and select **Open without assistance**. Both setup paths now offer optional **Remote control assistance** if the Philips wizard ignores the arrows or OK. The app distinguishes an enabled service from a connected one, handles Back after the overlay closes and releases temporary assistance when you leave. A service already enabled before setup stays enabled. QR pairing leaves the helper alone.
- The speaker shortcut keeps focus on return even without a paired Bridge. See the [setup guide](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test54/docs/AIR-SETUP.md) for both paths.

### Light positions and colour sources

- **B – Virtual** places a light below a three-sided TV in Direct Sync with JointSpace. From L1 or R1, press Down, select B and save. The app averages the two lowest side colours on each frame. A small object in the bottom centre may be missed. A physical bottom edge takes priority on four-sided TVs, including when it reports black. Ambilight Air and native Hue keep their existing position rules in this release.
- **L3 and R3** now favour the upper band on sides that report exactly three zones. A fixed 1/16 share of the middle band in the side sample reduces colour spill across horizontal splits. This works with blending on or off. Other heights, top-edge weighting and temporal smoothing are unchanged.
- **JointSpace Automatic** uses Measured on TPM231WW_R.201.100.107.002 and TPM231WW_R.201.100.228.214, including when an older preference points to Processed. The probe retries Measured once if it receives too few frames. Manual Processed remains selectable with a warning about black output. A valid dark scene is still accepted.

### Sync, standby and Hue Bridge

- When Ambilight turns off during Direct Sync, the app waits for a confirmed return. **Stop** cancels that request. A pending recovery, a native session or an uncertain TV reading prevents an unsafe restart.
- When Ambilight turns off or the TV becomes non-interactive during a stream, the app tries to send four black frames before releasing the Entertainment area. It then reads the lamp states if the Bridge is reachable. Manual Stop and app updates skip this blackout. The Hue app’s post-sync behaviour and standby network access can still affect the final state.
- A reported brightness of **0%** is now accepted alongside the legacy Bridge value of 1. The app preserves the separate on/off state during capture and recovery. Direct Sync distinguishes invalid brightness from other lamp-state errors.
- Starting Direct Sync shortly after stopping native Hue now rechecks service activity and area ownership for the same Bridge. A free area starts immediately. The app does not take over another client’s stream.
- On the verified TPM231WW .107 software combination, native Bridge V2 adds discovery checks, lamp snapshots and monitoring for a lost streaming connection. The app logs a loss on this profile without automatically restarting the native service. Native Pro still requires a compatible module.

### Updates and diagnostics

- The updates dialog shows the installed version and highlights **Check for updates now**. The new controls and setup guidance are available in all six app languages.
- Diagnostics now separate stream startup from the first frame sent. They also report source selection and retries, firmware support, helper status, the native-to-direct handoff, the bottom colour source, pause reasons, black frames and observed lamp states. Native timing estimates are available on supported configurations.
- With Direct Sync stopped, the read-only ADB check `diagnostic-zones` compares Measured and Processed without changing the saved source. See [diagnostics and ZIP export](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test54/docs/DIAGNOSTICS.md).

## Testing and known limits

All 66 automated tests passed. On an OLED909 with a Bridge Pro and two colour lights, the revised L3/R3 sampling reduced the unwanted channel by about 92–96% in the recorded red/blue horizontal split test with blending enabled. These are app output values. On the same TV, the speaker menu opened with the remote and the optional helper was tested separately. Results can vary by TV and firmware.

- If the Air shortcut does nothing on older TVs, leave the pairing receiver running and open Air from the TV’s own Ambilight settings. For physical speakers, use the TV menu directly.
- A combined brightness preview can fail even when individual previews work. Use the individual tests for now. If native Bridge selection cannot be confirmed, keep the existing setup and export diagnostics.
- Please report any lights that come back on after stopping native Hue, or any missed wake or standby transitions. Include the TV model, firmware, Bridge model, time and a private diagnostic ZIP.
- Direct Sync supports 1–10 standard Hue colour lights with one Entertainment channel per lamp. Gradient products, multi-zone fixtures and third-party lamps remain outside this preview.

[Full changes since test52](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/compare/v1.15.1-test52...v1.15.1-test54)

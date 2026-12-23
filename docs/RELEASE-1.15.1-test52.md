# Ambilight + Hue 1.15.1-test52

This preview reduces blue and purple flashes when a white logo or pale detail moves across a dark screen. It includes the [test51 fixes for Air, Hue areas and diagnostics](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/tag/v1.15.1-test51).

## Changes since test51

- **White and grey in JointSpace.** Colour correction now preserves equal RGB channels. It applies less correction to pale shades and reduces small channel differences in very dark TV zones.
- **Smoother fades to black.** Direct Sync now tracks each lamp separately. With JointSpace or Ambilight Air, the app sends black when the brightest channel falls to 64 or below and resumes at 96 or above on a 0–65,535 scale. These thresholds apply after brightness scaling. They reduce repeated switching near black and may hide very faint details.
- **More useful diagnostics.** Between log snapshots, the app counts lamp outputs and records the largest difference between RGB channels and the lowest nonzero peak. This helps identify brief changes in the colours sent to Hue.

## What we tested

On a Philips OLED909 with a Hue Bridge Pro and two Hue colour lights, we checked greys, black and bright and dim red/blue split screens. During a ten-minute screen saver test, all recorded outputs while only the white logo was visible were black or neutral grey. We checked a coloured TV notification separately.

Replaying the same 510 TV frames produced 370 non-neutral lamp outputs in test51 and zero in test52. All 87,998 comparisons of selected saturated colours matched test51.

A moving logo can still light up the corresponding lamp. These measurements cover the RGB values sent by the app. A lamp may still appear to flicker at very low brightness even with constant RGB values. If you see a flash, note the time, the lamp and what was on screen, then [export a diagnostic ZIP](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test52/docs/DIAGNOSTICS.md#export-a-zip-on-the-tv).

## Install test52

- From stable 1.15 or test51 (build 129), open **Advanced settings → Check for updates**, enable **Include beta releases** and check again. Leave beta releases off to stay on stable.
- For a manual update, stop sync and install [Ambilight-Hue-1.15.1-test52.apk](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test52/Ambilight-Hue-1.15.1-test52.apk) over the existing app to preserve settings and pairings. Confirm the Android installer and reopen the app. Android version code **130** · [SHA256SUMS.txt](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test52/SHA256SUMS.txt)

This preview supports 1–10 standard Philips Hue colour lights with one Entertainment channel per lamp. Gradient products, multi-zone fixtures and third-party lamps remain outside this test.

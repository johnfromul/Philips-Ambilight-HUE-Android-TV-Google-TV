# Ambilight + Hue 1.15.1-test58 · build 164

[Download test58](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test58/Ambilight-Hue-1.15.1-test58.apk) · [SHA256SUMS.txt](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test58/SHA256SUMS.txt)

## Installation

From stable 1.15 or the previous public preview test56, go to **Advanced settings → Check for updates**. Enable **Include beta releases**, then choose **Check for updates now**. Stop sync before installing. Confirm the Android installer and reopen the app.

If you installed a private build with a longer version name such as `1.15.1-test57r-hybrid164`, its updater may not recognise the public version. Install the linked APK manually over the existing app to switch to public previews. Keep your app data. Private Hybrid 164 already has the same feature code and version code, so it will not receive a higher build number in this release.

## Changes since test56

- **Setup wizard.** Connect the Bridge, pair the TV, choose a colour source and assign your lights. Manual setup and backup restoration remain available.
- **Hybrid Direct Sync.** On supported TVs, combine Ambilight Air with JointSpace Measured for shadow detail and optional Measured highlights. Choose Off, Standard or Fast for Hybrid response and adjust smoothing independently. Restart Direct Sync after saving changes.
- **Colour and brightness.** Save brightness, gamma, saturation and black threshold separately for Air, Measured and Processed. Air also offers colour correction and highlight compression. TVs without Air show the JointSpace profiles.
- **TV pairing on TPM191E.** Enter the PIN using the remote in a dialog or an optional floating panel. The existing computer method remains available.
- **Diagnostics and recovery.** Inspect the latest RGB sample and export zone and lamp readings with Hybrid transition details. This build also improves handling of interrupted sync and the restoration of white lights.

## Pairing and testing

On TPM191E, try the dialog first. Use the number keys or select digits with the arrows and OK. Press Up to remove a digit. The fourth digit submits the code. Only the optional floating panel needs Android’s **Display over other apps** permission. If you are already paired, you can keep your pairing.

The remote input was tested with a simulated TPM191E dialog on a Philips OLED909. Confirmation on an actual TPM191E TV with this build is still pending. If you report a problem, include your TV model, firmware, selected source and the approximate time. Share diagnostics privately and never post pairing codes.

This preview supports standard Hue colour lights with one Entertainment channel per lamp. The separate Gradient and AirCheck experiments are outside this release.

[Installation guide](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test58/docs/INSTALL.md) · [Diagnostics](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test58/docs/DIAGNOSTICS.md)

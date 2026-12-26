# Ambilight + Hue 1.15.1-test56

This beta fixes a recovery loop that could leave the app on **Restore lights** after the Bridge stopped responding during Direct Sync. It includes the standard test55 changes and both rounds of French proofreading. It uses the regular Ambilight Air receiver.

[Download test56](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test56/Ambilight-Hue-1.15.1-test56.apk) · [SHA256SUMS.txt](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test56/SHA256SUMS.txt)

## Update without losing your settings

- In the app, open **Advanced settings → Check for updates**, enable **Include beta releases** and select **Check for updates now**. Confirm the Android installation and reopen the app.
- If the recovery screen blocks the menu, install the APK above over your current version. Keep the app installed and its data intact. Leave the original Bridge online and stop any other app syncing with the same area. If prompted, select **Restore previous state** once and allow about 15 seconds.
- If recovery still fails, keep the saved record. Please report the time, the message and any diagnostic ID. Remove private details from logs before sharing them.

## Changes since test54

- **Interrupted starts.** If the Bridge never confirmed a start, the app verifies the original Bridge and checks the area three times. If it stays inactive, the app can finish recovery without issuing a Stop or replaying old colours. Unclear ownership or failed checks leave the record in place.
- **Lamp colours.** After a manual stop, Direct Sync can restore the saved white temperature if the Bridge has converted it to a similar XY colour. The app checks for stable readings and leaves lamps alone if it detects another stream, a changed brightness or an effect.
- **Ambilight Air.** Manual starts show up to three attempts. The app distinguishes slow or intermittent data from a missing signal and offers a Measured test where supported. The bottom centre position can now use Air zone 10. The Air wizard and remote control guidance have been updated for older Philips TVs.
- **Hue setup.** The app checks the selected Bridge identity before saving native settings, gives clearer feedback on TVs that only report the sync switch and refreshes the Entertainment area status. Light tests return focus to the selected control.
- **Pairing and translations.** The PIN help covers Windows PowerShell and Mac Terminal with Python 3 and ADB. The French texts include both rounds of community corrections. Thank you to everyone who tested and proofread them.

## Verification and limits

Build 134 passed 95 automated tests. The standard test55 build checked on a Philips OLED909 has the same compiled Android code as this release. The French layout checks included the Mac and Windows guides, speaker setup and recovery messages. The cause of individual network outages can vary. This update addresses how the app recovers after a connection loss.

[Installation and Mac guide](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test56/docs/INSTALL.md) · [Direct Sync](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test56/docs/DIRECT-SYNC.md) · [Diagnostics](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test56/docs/DIAGNOSTICS.md)

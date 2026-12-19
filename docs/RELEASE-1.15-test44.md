# Ambilight + Hue 1.15-test44

This preview addresses Native Mode on Philips TVs where the Hue switch is on but the Philips service reports no active sync. It also fixes navigation after saving the bulb configuration.

## Update

- **From test41, test42 or test43**, open **Advanced settings → Check for updates**, enable **Include beta releases** and check for updates. Confirm installation in Android and reopen the app.
- **From test40 or earlier previews**, stop sync and install the [test44 APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15-test44/Ambilight-Hue-1.15-test44.apk) over the existing installation. These versions check download links against the old repository name.

Android version code **121**. The same signed APK works with and without root. Keep the existing settings and pairing.

## Native Mode

- **Restart V2 sync** is a manual action for a configured, inactive V2 with the switch still on. The app verifies the Bridge, requests OFF, waits at least five seconds and checks the service, Bridge and lamp selection again. It requests ON only after Philips reports the Bridge is free and the service is inactive. A failed check after OFF may leave the switch off. The app does not reset or re-pair the Bridge.
- **Save–Pair–Sync** sends the explicit start request to Philips as well as setting the switch when starting native sync. The separate operation for switching Bridges while sync is off stays off.
- **Remote control** keeps focus on Save while the controls are locked. After a successful save, dismiss the result with OK or Back to return to Native Mode, even if Philips has not confirmed activity. A failed save keeps the correction or recovery path available.
- **Status** separates the saved switch from service activity. Green indicates confirmed activity, orange means enabled without confirmation, yellow covers transitions and unavailable service status, white means off and red indicates a failed switch read.
- **Diagnostics** record the restart sequence and follow up on startup after saving. An Ambilight read timeout no longer hides the Hue observation.

Direct Sync colour selection and smoothing are unchanged.

## Verification

All 47 offline tests passed, including simulated V2 restarts and refusal to restart after a failed safety check.

On a Philips 65OLED909/12 running Android 14 we installed test44 over test43 via ADB while Direct Sync was streaming. After reopening, Automatic selected measured and resumed both lights on the first attempt in 5.9 seconds.

| OLED909 test | Observed result |
|---|---|
| Pro module unavailable | The app blocked native start until the running Philips service confirmed module support. The service was initially stopped and was started via ADB with NOACTION for this test. |
| Save–Pair–Sync with two lights | Both saves completed. The Philips service reported active sync at 2, 10, 30 and 60 seconds in both runs. |
| Remote control | Save retained focus and ignored a second OK. All eight preview buttons and all four brightness selectors were disabled while saving. OK and Back both returned to Native Mode with setup locked. |
| Diagnostics | One Ambilight read timed out. The same observation retained the native Hue result. |
| Normal operation | Native stop, start and stop worked. Direct Sync resumed on both lights after we started it again. |

**Still to verify on OLED808:** the local V2 had no compatible lights. The hardware checks used a Bridge Pro with the optional native module. Service reports and transmitted frames do not establish optical colour matching. This preview does not claim to resolve V2 startup on every TV.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

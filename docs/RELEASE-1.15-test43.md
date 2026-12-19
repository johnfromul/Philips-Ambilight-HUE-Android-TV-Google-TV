# Ambilight + Hue 1.15-test43

If Direct Sync was running before an update, **reopen the app once after installation**. It will try to restore the previous session without asking you to pair again, confirm recovery or press Start. The lights may pause while Android replaces the app. If you stopped Direct Sync yourself, it stays off.

## How to update

- **From test41 or test42**, open **Advanced settings → Check for updates**, enable **Include beta releases** and check for updates. Select **Download and update**, confirm in Android and reopen the app.
- **From test40 or an earlier preview**, stop sync and [download the test43 APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15-test43/Ambilight-Hue-1.15-test43.apk). Install it over the existing app to preserve your settings. Earlier previews validate APK links against the old repository name.

Android version code **120**. The same signed APK works with and without root.

## What happens during an update

- **Updating to test43** from an older build can interrupt the stream. On first open, test43 checks for a previously requested and confirmed Direct Sync session on the same Bridge. It attempts to recover that session before starting a new stream.
- **For updates started in test43**, the app verifies the downloaded APK before pausing Direct Sync. It waits for the Hue Entertainment area to be released before opening the Android installation dialog. If cleanup is incomplete, installation stops.
- **If you cancel in Android**, the test43 updater tries to resume the paused session automatically. If Android delays the restart, reopen the app. Older updaters do not have this pause and resume step.
- The app skips automatic restart if the selected Bridge has changed or it detects active Philips native sync. Native Mode, colour sources and smoothing are unchanged.

## Verification on a Philips OLED909 with Android 14

With two Hue lights and Automatic selecting JointSpace measured, we tested both choices in the Android system installer. After cancellation the stream restarted in **4.0 seconds**. After installation it restarted **4.5 seconds** after opening the app. Both runs sent 125 frames in the first five-second interval. A manual stop followed by a fresh launch left sync off.

The installer test used a local build with the test43 updater (code 119) and the signed release APK (code 120). The source build read the APK locally before publication. Android performed the actual installation. We separately verified recovery from test42 by installing an earlier test43 build over it via ADB. All 43 automated tests passed.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

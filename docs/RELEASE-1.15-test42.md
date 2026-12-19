# Ambilight + Hue 1.15-test42

**From test41**, stop sync and open **Advanced settings → Check for updates**. Enable **Include beta releases**, check for updates, confirm installation and reopen the app.

**From test40 or an earlier preview**, stop sync and [download the test42 APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15-test42/Ambilight-Hue-1.15-test42.apk). Install it over the existing app without uninstalling or clearing data. This one-time manual step is needed because those builds check APK links against the old repository name.

Android version code **118**. The same APK works with and without root.

## Navigation and remote control

- Confirming that your app is up to date leaves **Check for updates** highlighted in the update menu.
- Back from **Update diagnostics** or Android's installation permission screen returns to the corresponding control in the update menu.
- Back from a submenu returns to **Advanced settings** with the item you opened highlighted. Another Back returns to the **Advanced settings** button on the main screen.
- The app now handles the results of installation permission requests and Ambilight Air setup separately.

Colour sources, smoothing and sync behaviour are unchanged from test41.

## Verification

We installed test42 over test41 on a Philips OLED909 and checked the update result, diagnostics, installation permission screen, backup menu, Bridge identity, colour source, Native Mode and Root features. We also checked the calibration prompt with sync off and the calibration screen during Direct Sync with two Hue lights. All 42 automated tests passed.

These checks covered navigation. We left the backup data and Android installation permission unchanged and did not run the original Philips pairing wizard.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

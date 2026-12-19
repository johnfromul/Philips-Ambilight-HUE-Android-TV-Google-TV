# Ambilight + Hue 1.15-test41

**One-time manual update from test40 or earlier previews.** Stop synchronisation and [download Ambilight-Hue-1.15-test41.apk](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15-test41/Ambilight-Hue-1.15-test41.apk). Install it over the existing app without uninstalling or clearing data. This keeps your pairings and settings.

The repository has been renamed. Test40 checks APK addresses against the old repository name, even when GitHub redirects the update request. Test41 uses the new address. For future previews, enable **Include beta releases** in **Advanced settings → Check for updates**.

Android version code **117**. The same APK works with and without root.

## Changes since test40

- A down arrow marks dropdowns, including the Bridge and Direct Sync colour source selectors. The arrow shares the existing remote-control focus target.
- The source selector explains Automatic, measured and processed in all six app languages.
- When you select processed, the app can now warn you before you start Direct Sync. The check requires valid samples from both sources, colour in measured and only black in processed. A black picture on both sources does not trigger the warning.
- Automatic still prefers measured when processed returns only black and measured has colour. The app respects a manual selection of processed.

## Why the TV matters

On a POS901F, the tester reported that processed followed Ambilight style changes on a still picture while measured stayed with the picture colours. On our OLED909 running TPM231WW_R.201.100.228.214, the test40 comparison gave a different result. With a static Android test image, all 3,580 processed frames across 23 zones returned black over about 145 seconds. Measured followed the blue and red images. We closed the TV menu before comparing styles because the menu itself changes the picture.

On the OLED909 we installed test41 over test40, verified the warning before starting sync, then returned to Automatic and confirmed measured streaming to two Hue lights. All 42 automated tests passed. Other inputs and firmware may behave differently.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

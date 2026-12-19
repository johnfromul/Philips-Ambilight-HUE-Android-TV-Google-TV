# Google TV dashboard checks without root

Ambilight + Hue already posts an Android TV notification with [TvExtender](https://developer.android.com/reference/android/app/Notification.TvExtender) and a review action. On a stock TV, the closest test of the actual delivery path takes a minute and needs no newer release.

1. Open **Advanced settings → Check for updates → Update diagnostics** in [test36](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/tag/v1.15-test36). If notifications are blocked, enable them for Ambilight + Hue. If the TV reports missing system alerts, check [Google TV notification access](https://support.google.com/googletv/answer/10070482?hl=en) for Google TV itself.
2. Select **Test notification** and return Home. Check for an unread indicator beside Settings. Open the dashboard and look for the Ambilight + Hue card. Note whether OK opens the update check. Android can accept the notification even if the launcher never displays it.
3. For a real update, select Daily, Weekly or Monthly and choose whether to include beta releases. After a scheduled check finds an eligible new version, the app also displays the version in its main menu.

## Optional read-only diagnostics

With Python 3 and an already authorized ADB connection, run the following from the module directory. Replace SERIAL with the TV's entry from `adb devices`.

```sh
python3 check_tv.py -s SERIAL --notifications
```

Run it while a notification is pending, before selecting the card. With `--notifications` the script reads notification keys and reports only the two Ambilight + Hue IDs. Omit the option to skip that check. The script makes no changes. It inspects Android user 0. Unavailable data is reported as unknown.

| Result | What it tells you |
| --- | --- |
| Android lists ID 31534 or 31533 | The test or update notice is currently registered. It may disappear when opened. |
| Common list has an exact or prefix match | The package matches the observed Philips list check. Other launcher rules can still affect delivery. |
| Neither match | This OEM list has no entry covering the app. A different launcher or Google configuration could behave differently. |
| Unknown | This TV did not expose a recognized response. Check the actual panel. |

## Why the Settings indicator can be missing

On the reference OLED909 the same test app and release produced a card only after the OEM list included its package. The stock list does not cover `local.tv.hue`. The app's notification permission and Google TV notification access were both enabled when checked. Android's [notification badges](https://developer.android.com/develop/ui/views/notifications/badges) apply to app icons. The unread indicator beside Settings belongs to Google TV.

Philips Customizer 2.5 does not declare this resource overlayable. Under [Android's overlay rules](https://source.android.com/docs/core/runtime/rros#restrict-overlayable-resources), changing it requires an overlay preinstalled in the system image or signed like the target. An ordinary sideloaded APK cannot perform that change. If the manufacturer or launcher approves the package, the app can use its existing Android TV notification. See the [request for TP Vision](OEM-REQUEST.md) for reproduction steps and the requested change.

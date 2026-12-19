# Request to TP Vision for Google TV update notifications

**Subject — Please review Ambilight + Hue for the Google TV notification panel on Philips TVs**

Hi,

Could you please forward this to the team responsible for Google TV launcher integration on Philips TVs? I develop [Ambilight + Hue](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV). I’d like users who enable automatic update checks to see the normal Google TV notification card and unread indicator when a new version is available.

Could you review the Android package `local.tv.hue` for the common `notifications-allowed-apps` list in the Philips Leanback Customizer, or point me to the appropriate Google TV approval process? If possible, please match the exact package and its signing certificate. A prefix alone can include unrelated packages.

The requested entry in the existing common list is

```xml
<app package_name="local.tv.hue"/>
```

- App signing certificate SHA-256 for [1.15-test36](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/tag/v1.15-test36) is `237291de91eaa797a0d7cd25f0cdb6f3da013d100d33d00b9b84976b4d832458`.
- We tested a Philips 65OLED909/12 running TPM231WW_R.201.100.228.214, Android 14, Google TV Launcher 1.0.1041211748 and Philips Leanback Customizer 2.5.
- In an A/B test with a separate test copy, Android accepted the update notice in both cases. With the stock configuration we saw no dashboard card. With the test copy included in the common list, Google TV showed a blue count beside Settings and an unread dot on the card. OK opened the update dialog. The original configuration was restored afterwards.
- The public app uses channel `app_updates` with default importance, an Android TV extension and an immutable activity PendingIntent. Users opt into scheduled checks. Opening a notice lets them review the update and choose whether to install it.

To reproduce with the public app, install test36 and allow notifications. Open **Advanced settings → Check for updates → Update diagnostics → Test notification**. Return Home and check the Settings indicator and the Google TV dashboard. Could you also check this on the OLED808?

Thanks for looking into it!

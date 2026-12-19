## Google TV notifications for Ambilight + Hue

This optional Magisk module adds `local.tv.hue` to the Philips Google TV notification list. The launcher can then display a native update card and an unread indicator beside Settings. The ZIP is a separate add-on. The app’s stable and preview releases remain unchanged.

**Compatibility** — Existing Magisk installation, Android 14, TPM231WW_R, matching Philips Leanback Customizer APK and XML, Google TV user 0. The reference TV is a Philips 65OLED909/12 running TPM231WW_R.201.100.228.214. No Zygisk, LSPosed or Frida required. The tested launcher uses prefix matching, so the list entry can also cover other package names beginning with `local.tv.hue`.

1. Download **Ambilight-Hue-GoogleTV-Notifications-1.0.0-Magisk.zip** and verify it against **SHA256SUMS.txt**. Install the intact ZIP from Magisk.
2. Reboot and check the module’s **Action** status. Once enabled and verified, reboot again to refresh Google TV.
3. In [test36](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/tag/v1.15-test36) allow notifications and use **Advanced settings → Check for updates → Update diagnostics → Test notification**. Check Home before opening the panel. Enable an automatic interval for actual update alerts.
4. To undo, remove the module in Magisk and reboot.

**Verification** — A separate test copy on the OLED909 produced the blue count, unread dot, native card and working OK action. This release's installer rebuilt the signed resource overlay for the public package in a temporary directory on that TV. Activation and visual confirmation for the public package are still pending.

[Installation, compatibility and source](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/tree/hue-notifications-v1.0.0/google-tv-notifications) · [Check a stock TV without root](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/hue-notifications-v1.0.0/google-tv-notifications/STOCK-TV.md)

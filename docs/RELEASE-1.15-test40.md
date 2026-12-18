# Ambilight + Hue 1.15-test40

Install over test39 to keep your setup. Go to **Advanced settings → Check for updates**, enable **Include beta releases** and check for updates. Android version code 116. The same APK works with and without root.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

## Direct Sync and light setup

- Choose Automatic, measured, processed or Ambilight Air in one list. Air appears on supported TVs. Each source retains its own smoothing setting.
- Holding OK on Music explains adaptive smoothing. It follows changes in colour data. For music with a static picture, select a Music style on the TV and use Air.
- Improved spacing around both sliders. After identification or brightness preview, focus returns to the original button unless you moved elsewhere.
- Update diagnostics suppress outdated offers once the version is installed. The root menu is hidden when no executable su is detected. An orange **rooted** label beside the firmware indicates verified app access.

## Ambilight Air and standby

- Start Direct Sync first. Ambisleep support defaults to on. The app tolerates a short dark transition when the TV confirms Ambisleep and Air is still sending frames.
- Lounge Light support defaults to off. With it enabled, Hue follows a confirmed Lounge session while the TV permits network access. The app waits during standby network restrictions and retries on wake. The first retry after a transport loss shortly after Lounge wake now waits one second.
- On the tested OLED909 build 3000669, an additional opt-in under **Root features** lets the app request a temporary Android power exemption for its own UID during Lounge. It refreshes about every 80 seconds and expires within two minutes after the last request. The TV's Low Power Standby stays enabled. This may increase standby power consumption.
- Improved checks for external Ambilight switch-off on paired OLED909 TVs. Dark frames alone cannot establish that Ambilight is off. Optional root status now reads the current Ambilight mode when AI is active and the TV exposes it.

## Bridge discovery and Philips native sync

- After a DHCP address change, stop Direct Sync and run Bridge discovery. The selected Direct profile can follow the same Bridge after certificate, identity and saved access checks. Philips stores its native setup separately.
- If the native V2 switch is on but Philips reports no activity, the app explains the state and can offer a manual retry after 15 seconds. Added diagnostic checks at 10 and 30 seconds if the service remains inactive. Native Pro still requires the compatible module.

## Verification and limits

During development on OLED909, two Hue lights followed a ten-minute Ambisleep sequence. Without an exemption the TV blocked Lounge network access after about three minutes. With the optional exemption both lights stayed in sync through the four-minute test, including active Low Power Standby. Longer sessions and other firmware may behave differently. Air briefly dropped on wake and reconnected automatically. The shorter retry delay was subsequently verified with a simulated clock.

The final APK passed the OLED909 preview and measured streaming checks without root access. The 42 automated tests include simulated address changes and recovery. Native V2 startup on OLED808 and compatibility with POS901F still need independent confirmation.

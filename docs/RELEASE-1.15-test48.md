# Ambilight + Hue 1.15-test48

This preview explains why Native Mode may stay off after a restart, selects the appropriate button when you open the native menu and explains how to stop a dynamic Hue scene.

## Updating

From test41 through test47, open **Advanced settings → Check for updates**, enable **Include beta releases** and check again. Confirm the installation and reopen the app. For test40 and earlier previews, stop sync and install the [signed test48 APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15-test48/Ambilight-Hue-1.15-test48.apk) over the existing installation. Keep your settings and pairing. Android version code **125**.

## Native Mode with V2 and Bridge Pro

On affected firmware, Philips can stall while looking up another Bridge. After a cold start, Android reboot or restart of the Philips service, the saved switch may still show On. If the app skips automatic startup because of a risky discovery response, the main screen points you to Native Mode. The native menu explains what happened and offers instructions via a long press on **OK**.

- If the native switch is still on, turn it off first. Disconnect only Bridge Pro from the network and leave V2 connected.
- If the Philips service has already stalled, restart the TV with Pro disconnected. Start native sync with V2.
- Once the lights follow Ambilight, wait 20 seconds and reconnect Pro. Normal standby usually preserves the connection information while the Philips service remains alive.
- To keep both Bridges connected throughout, turn off native sync and select V2 in Direct Sync.

Hold **OK** on **Start native sync** to reopen the instructions. The app does not change modes automatically. The firmware limitation remains.

## Remote control and dynamic scenes

- The native menu selects **Start** when ready, **Stop** when sync is on or **Setup** if configuration is needed. The periodic refresh respects manual navigation.
- If a selected light is playing a dynamic Hue scene during the pre-start state check, the app explains how to stop it or choose a static colour in the Hue app. It checks for a moving palette before comparing colour readings. Resuming the animation itself remains unsupported.
- The new text is available in Czech, English, German, French, Spanish and Polish.

## Verification

All 52 automated tests passed. On the OLED909, the signed preview retained the existing setup and detected a real dynamic Hue scene on Bridge Pro before starting sync. After selecting a static colour, the native service reported active sync. On stop, the app verified the saved state of both lights without corrections. Opening the menu selected Start when stopped and Stop when active. Holding OK opened help, Back returned focus, and the next status refresh preserved manual navigation.

With Ambilight set to Standard and AI off, the Philips service confirmed active native sync at 2, 10, 30 and 60 seconds. A visual check confirmed that Ambilight and both Hue lights followed the blue menu.

We tested the German warning, reboot hint, long-OK help and dynamic scene dialog on the same TV with simulated inputs in a separate offline build. We did not restart the TV or reproduce a fresh V2 discovery failure on this build. The OLED808 reboot observations came from test47.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

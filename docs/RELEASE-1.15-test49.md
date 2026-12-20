# Ambilight + Hue 1.15-test49

This preview improves Native Mode on TVs where the Philips service takes a while to connect to Hue Bridge V2.

## Updating

From test41 through test48, open **Advanced settings → Check for updates**, enable **Include beta releases** and check again. Confirm the installation and reopen the app. For test40 and earlier previews, stop sync and install the [signed test49 APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15-test49/Ambilight-Hue-1.15-test49.apk) over the existing installation. Keep your settings and pairing. Android version code **126**.

## What changed

- Native Mode watches for a V2 connection for up to 45 seconds. Once the service has held the connection for at least 5.2 seconds, the app verifies the Bridge and service identity. A successful check lets the app recognise the same session on a later start with both Bridges online.
- Give Philips at least 30 seconds to start. The manual V2 restart option stays unavailable during automatic recovery. Stop remains available.
- A yellow status explains when the app is restoring a lost connection. A green status means the Philips service reports active sync. The lights may take a few seconds to respond.
- After **Save – Pair – Sync**, the detailed result appears only in the dialog. The screen behind it shows a short confirmation when the selection was saved.
- The new messages are available in Czech, English, German, French, Spanish and Polish.

## Using V2 with Bridge Pro

The Philips discovery limitation still applies on affected firmware. If the app skips a start, turn native sync off, temporarily disconnect Pro and leave V2 connected. Restart the TV only if the Philips service is stuck. Start native sync with V2 and wait for the lights to follow Ambilight for 20 seconds before reconnecting Pro.

A cold boot or a restart of the Philips service can require repeating this procedure. Hold **OK** on **Start** for help, or on **Stop** after a skipped boot recovery. Direct Sync can use V2 with both Bridges connected.

## Verification

All 54 offline tests passed, including simulated delayed starts, interruption during verification, cancellation, retry timing and six-language message checks.

On an OLED909 with the optional native Bridge Pro module and both Bridges online, the two Pro lights visibly followed the blue TV menu. During the first V2 start Philips released the Bridge. The app requested one recovery, confirmed renewed ownership and saved the connection. A second V2 start saved the connection without a recovery request. We verified V2 through service and Bridge status. Lamp colour on V2 was not observed directly.

We then disabled the Hue module, kept root access denied for the app and restarted the Philips service on the same OLED909. With both Bridges online the app correctly warned about discovery. After disconnecting Pro, a real V2 connection loss triggered automatic recovery. The app saved the verified connection. After reconnecting Pro and stopping sync, the app detected the redirect, verified the existing V2 session and restarted V2 successfully with both Bridges online.

We simulated the 23-second OLED808 delay offline. This test used a rooted TV with the Hue module disabled for the second run. It cannot cover every stock firmware configuration.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

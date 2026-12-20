# Ambilight + Hue 1.15-test47

This preview improves Native Mode for Hue Bridge V2 on affected Philips TVs. After one successful V2 connection, you can often stop and start native sync again with Bridge Pro connected. **A fresh Philips service can still get stuck during discovery.** Direct Sync remains available with both Bridges online.

## Update from test44

Open **Advanced settings → Check for updates**, enable **Include beta releases** and check again. Confirm the Android installer and reopen the app. You can update directly from test41 through test44. Tests 45 and 46 were internal builds.

For test40 and earlier previews, stop sync and install the [signed test47 APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15-test47/Ambilight-Hue-1.15-test47.apk) over the existing app. Keep your pairing and settings. Android version code **124**. The V2 changes work without granting the app root access.

## Using V2 with a second Bridge

On the OLED909 with firmware TPM231WW_R.201.100.228.214, the Philips service tries to read the names of all discovered Bridges even when V2 is already configured. Bridge Pro returned an HTTP redirect without the name the service expected. The service stalled before connecting to V2. The switch could show On while the lights stayed off.

1. If test47 warns about discovery, you can keep both Bridges online and choose **Direct Sync** with V2. The app asks before switching modes.
2. To use **Native Mode**, temporarily disconnect only Bridge Pro from the network. Restart the TV with Pro disconnected if the Philips service has already stalled. Leave V2 online and use its existing configuration.
3. Start native sync with Ambilight on. Once the lights follow Ambilight, let it run for another 15–20 seconds and reconnect Pro. You can then try stopping and starting sync with both Bridges online.

The app checks that the same Philips service is still running and that the V2 identity and address still match. If the service restarts or the TV reboots, you may need to repeat the procedure. The app cannot repopulate the Philips service’s internal Bridge information through the available interfaces. No network reconfiguration or pairing reset is required.

## Other changes since test44

- **V2 startup** can now make one controlled retry if Philips connects to V2, then releases it while still reporting active sync. This lets Philips use its own alternative transport on the affected firmware. The session stays in Native Mode.
- **Stopping sync** uses a shorter timeout for the Off request and checks whether Philips has released the Bridge before handling a stale activity flag.
- **Light restoration** checks the selected lights against their saved state on supported firmware and can correct missed changes after a confirmed stop. Verification covered power, brightness and static colour settings.
- **Switching Bridges** now has a separate **Save and switch Bridge** label. Sync stays off after switching. The regular **Save–Pair–Sync** action can reuse a verified V2 connection for the same Bridge.

## Verification

All 50 automated tests passed. On a Philips 65OLED909/12 running Android 14 with the optional Bridge module disabled and app root access denied, the first V2 connection was made with Pro disconnected. After reconnecting Pro we observed the following results.

| Test47 on OLED909 | Result |
| --- | --- |
| Stop and start V2 with both Bridges online | Native start completed in 1.06 s |
| Reopen the app after terminating its process, then start V2 | 1.08 s |
| Start V2 manually after a short standby | 1.08 s |
| Save–Pair–Sync with the same V2 | Philips acquired V2 |
| Restart the Philips service with both Bridges online | Both attempts stopped before sending On |

These timings measure the app request. A full power cycle and long standby were not part of this device test. The OLED808 still needs confirmation. [Diagnostic events](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15-test47/docs/DIAGNOSTICS.md) can help distinguish discovery from transport issues.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

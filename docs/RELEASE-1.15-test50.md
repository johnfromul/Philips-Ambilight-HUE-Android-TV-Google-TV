# Ambilight + Hue 1.15-test50

This preview fixes an unnecessary request to disconnect Bridge Pro when returning to an existing native V2 setup.

## Updating

From test41 through test49, open **Advanced settings → Check for updates**, enable **Include beta releases** and check again. Confirm the installation and reopen the app. For test40 and earlier previews, stop sync and install the [signed test50 APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15-test50/Ambilight-Hue-1.15-test50.apk) over the existing installation. Keep your settings and pairing. Android version code **127**.

## What changed

- In test49, trying to switch to Pro could clear the previous V2 confirmation even when Philips rejected the selection. Test50 keeps that confirmation if the read-only Pro check fails. The next V2 start still verifies the running Philips service, the selected Bridge, its address and its availability. An accepted change invalidates the old confirmation.
- While **Save – Pair – Sync** runs, the native editor moves focus to the status line and visibly disables Save, Back and the lamp controls, including identification and brightness previews. The result appears in a single dialog.
- Updated German instructions for V2 and Pro, reboot notices, dynamic scene guidance, the retry button and service status.

## Using V2 with Bridge Pro

The Philips discovery limitation still applies on affected firmware. If the app skips a start, turn native sync off, temporarily disconnect Pro and leave V2 connected. Restart the TV only if the Philips service is stuck. Start native sync with V2 and wait for the lights to follow Ambilight for 20 seconds before reconnecting Pro.

A cold boot or a restart of the Philips service can require repeating this procedure. Hold **OK** on **Start** for help, or on **Stop** after a skipped boot recovery. Direct Sync can use V2 with both Bridges connected.

## Verification

All 54 automated tests passed, including checks for rejected and accepted Bridge changes and German wording.

On an OLED909 with the Hue module disabled and no root access for the app, the first V2 start after a TV restart correctly displayed the discovery warning. With Pro disconnected, the app recovered a lost V2 connection and saved the confirmation.

After reconnecting Pro we tried to select it in Native Mode. The TV rejected the switch. With both Bridges still online, the next V2 start verified the existing connection and completed the request in 1.04 seconds. This measures the request, not the physical lamp response.

During a native save, the German UI showed focus on the saving message. All seven controls for the single-light setup were disabled. Repeated remote inputs produced one saved configuration. OK returned to Native Mode with Stop selected. We verified V2 through the service and Bridge status. We did not visually check the lamp colour.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

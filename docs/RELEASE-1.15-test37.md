# Ambilight + Hue 1.15-test37

Android version code 113. Install over test36 to keep your current settings.

In test36, open **Advanced settings → Check for updates**, enable **Include beta releases** and select **Check for updates**. The new launch prompt can appear when a newer eligible version is published after test37.

## TVs without the active Google TV notifications module

- The first launch from the app icon each local calendar day checks GitHub in the background. Opening the app from a service, starting the TV or resuming sync does not trigger a launch check.
- A new eligible version gets one prompt. **Update** opens the update menu. **Later** or Back dismisses the prompt. A yellow hint beside the installed version stays visible while the update is available. You still choose whether to download and install.
- Under **Advanced settings → Check for updates**, use **Check for updates on launch once a day** to turn this behaviour on or off. It defaults to on unless you explicitly selected Off in the previous schedule. The old background job is cancelled. **Include beta releases** still applies.
- If an automatic check fails, the app keeps the previous result. Use **Check for updates** to retry immediately or **Update diagnostics** to review the last automatic attempt. The next launch check is due the following day.

## TVs with the active Google TV notifications module

The existing Off, Daily, Weekly and Monthly schedule, system notices and diagnostic test remain available when the app detects the [notification module](../google-tv-notifications/README.md) and its matching active Philips configuration. The app keeps the saved interval and skips the launch prompt. Root alone does not select this mode.

## Verification

All 30 automated tests passed. The signed upgrade from test36 was tested on an Android emulator. A separate build reporting an older version was used to verify the prompt, menu and yellow reminder. Physical TV behaviour and detection of the active module still need confirmation with test37.

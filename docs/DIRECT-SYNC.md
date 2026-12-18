# Direct Hue synchronization (experimental)

Direct Sync sends colours to a Hue Entertainment area. In test40, stop sync and open **Advanced settings → Direct Sync colour source**. Select Automatic, measured, processed or Ambilight Air where available. Keep TV Ambilight enabled and native Hue synchronization disabled.

- [Set up Ambilight Air](AIR-SETUP.md) or use the TV API for measured colours. Pair the app with the TV from the Direct Sync screen before starting.
- Pair the Bridge over HTTPS and approve its certificate when prompted. Select the paired Bridge and save the Entertainment area and lights in **Light settings**. Set position, brightness and transition smoothing there. Stop Direct Sync before editing lights or switching Bridges.
- Set light behaviour after stopping in the Philips Hue mobile app under the selected Entertainment area.
- Direct Sync remembers a running session across standby and full reboot. Choosing **Stop** clears that request. See the [OLED909 tests and prerequisites](RELEASE-1.15-test2.md#automatic-resume).
- For unexpected stops, see [USB diagnostics](DIAGNOSTICS.md#long-running-direct-sync-log-to-usb).

The 1.14z preview was tested on the owner's 65OLED909/12, Android 14, firmware `TPM231WW_R.201.100.228.214` over Ethernet. See [compatibility notes](COMPATIBILITY.md) for previous native tests.

Direct Sync infers that Ambilight Air is enabled when the running session uses Air, the TV sends fresh colour frames, and the Hue Bridge reports our Entertainment session as active. When Direct Sync is off, the menu shows the selected colour source. During startup or streaming it shows that confirmation is pending until both the TV frames and the bridge session are confirmed.

## Known issues

> **Warning about live TV channel scrolling**
>
> With the app's Accessibility helper enabled, the Philips channel list can scroll by itself during live DVB-S2 viewing on the tested OLED909. The 1.14y test build can enable Air for Direct Sync with the helper off. The public 1.14z preview also pairs with the TV using a QR code without Accessibility. The channel list behaved normally with the helper off. If you enable the optional remote-control assistance in the Philips Air wizard, turn it off after setup.

The 1.14z preview supports Air setup and normal synchronization with the helper off.

## Ambilight Air in test40

On a compatible TV, select **Ambilight Air** under the Direct Sync colour source.
The two options below apply to an existing Direct Sync session. They do not
turn on a Philips TV feature or create a Hue Entertainment area.

- **Ambisleep** is enabled by default. Philips may briefly report Ambilight
  off and send black frames while starting the effect. The app allows up to
  60 seconds for this transition while Air frames remain fresh, Ambisleep
  is confirmed and the native Hue switch is off.
- **Lounge Light in standby** is disabled by default. Enabling it may
  increase power consumption in standby. Start Direct Sync before entering
  Lounge. During the initial handover the TV has up to four seconds to
  confirm Lounge while frames are fresh. After confirmation, loss of the
  Lounge flag in standby releases the stream. Missing or unknown status
  cannot establish a Lounge session.
- Some TVs restrict network access after several minutes in standby,
  even while the built-in Lounge effect continues. In that case Hue can go
  dark. The app preserves any pending recovery and waits for network access
  or wake-up. The app leaves the global setting unchanged. See Android's
  [Low Power Standby documentation](https://developer.android.com/reference/android/os/PowerManager#isLowPowerStandbyEnabled()).
- A manual Stop clears the resume request. Normal standby may leave the app
  waiting to resume when the TV wakes. The Hue app determines the lights'
  state after streaming stops for the selected Entertainment area.

### Optional Lounge power exemption

On OLED909 with Android build 3000669, enable Lounge under the Air source
and open **Advanced settings → Root features**. Verify root access, then
enable the temporary network option. Both Lounge options default to off.
The release APK checks for the primary Android user and the tested build.
Keep the TV's Low Power Standby enabled. To stop renewal, stop Direct Sync
and clear the option. The app never changes the global standby setting.

During confirmed Lounge with the TV in standby the app requests a temporary
Android power exemption for `local.tv.hue`. It lasts up to 120 seconds per
request and is refreshed approximately every 80 seconds. Android controls
expiry. This covers the application UID, including other network traffic
from the same app. It can increase standby power consumption. Without the
exemption, Android may suspend streaming after several minutes. The app
waits for network access and attempts to resume on wake.

### After the router changes the Bridge address

With Direct Sync stopped, run **Find and pair Hue Bridge** and search again.
The app can update the address of the currently selected Direct Bridge when
the new address presents the same trusted certificate, Bridge ID, MAC and
model, and the Bridge accepts the saved authorisation. It skips the move
when another profile uses the address, while syncing or recovering, or when
the required details are missing. Check the IP on the main screen. If the
Bridge is still unavailable, select it in setup and verify its identity.
The Philips service has its own native configuration.

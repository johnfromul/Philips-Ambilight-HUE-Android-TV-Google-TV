# Pair Ambilight Air on the TV

Choose **Philips Wireless Home Speakers** for the LEDs on physical speakers. For Hue lights, use [Pair Ambilight Air](#set-up-air-with-the-tv-remote).

## Philips Wireless Home Speakers

The built-in LEDs of the Philips TAW6205/10, Philips TAW6505/10 and Philips Fidelio TAFS1/10 (FS1) can follow the TV’s Ambilight colours. Compatible 2019–2024 Philips TVs offer this option in Ambilight settings. On some 2025–2026 Philips Google TVs (TPM231WW), the original firmware may hide the entry. The shortcut can open the Philips setup wizard if the TV still provides it.

The TV synchronizes the speaker LEDs. You can use the shortcut without a Hue Bridge, QR pairing, root or Accessibility assistance. It does not start the app’s virtual receiver or change the Hue colour source. Once the speakers are paired, the app can be closed.

1. Connect the TV and speakers to the same Wi-Fi network. If you have the Hue Air pairing wizard open, finish or exit it first.
2. On the main screen, select **Philips Wireless Home Speakers → Open without assistance (Recommended)**. If the TV reports active native Hue sync, the app leaves the wizard closed. Stop native sync first to avoid interrupting it from the Philips wizard. The TV’s menu may be accessible even if its normal settings entry is hidden. If the app cannot open it, check the TV’s own Ambilight settings.
3. Start the TV’s search. When prompted, hold the lighting button on each speaker. Select the physical speaker shown on the TV. **Ambilight Air TV** is the app’s virtual receiver for Hue. Leave existing pairings intact. See the [TAW6205 manual, page 10](https://www.documents.philips.com/assets/20231122/6e13490739ff4d89ab03b0c20120954a.pdf#page=10), [TAW6505 manual, page 10](https://www.documents.philips.com/assets/20231120/dee14fa58502465a924eb0c000ab203b.pdf#page=10) or [Fidelio FS1 manual, page 11](https://www.documents.philips.com/assets/20231117/f7d9f4781ae24466b393b0bd00f123f3.pdf#page=11).

**If two entries show the same LED number**, check their names and use the Philips identification step on each entry separately. Check which physical speaker lights up. Two entries labelled **Ambilight Air TV** do not confirm a pair of physical speakers. If one or both speakers fail to respond, leave the existing setup intact and record the two names, the TV firmware and the result for each entry.

**If pairing fails**, check both lengths separately. [Philips documents a pairing limitation](https://tv-sound-monitors.philips.com/s/article/What-to-do-if-my-Philips-Play-Fi-speaker-does-not-go-into-pairing-mode-when-trying-to-set-it-up-on-my-Philips-TV?language=en_US) on models including the TAW6205 and TAW6505. The Wi-Fi network name (SSID) and Wi-Fi password can each be up to **19 characters**. Either one exceeding that length can prevent pairing. Philips also lists the Fidelio Fx1 family in the article but only names TAW in the final warning. If FS1 pairing fails, check both lengths too. A hard limit for the FS1 has not been independently verified. The app displays this advice without reading either value.

### If the remote cannot select an item

1. Return to **Philips Wireless Home Speakers** and select **Remote control assistance**. This option is for the supported screens in the Philips Ambilight Air wizard.
2. If prompted, choose **Open Accessibility settings**, enable the service named on screen and return to the app. You can cancel here. Returning alone does not open the wizard.
3. Confirm **Open with assistance**. Try the arrows, OK and Back again. The helper adds selectable buttons to supported wizard screens. Use Back to leave.

If you enabled the service through this shortcut, the app attempts to disable it on exit or cancellation. If it was already on, it stays enabled and assistance ends. Check Android Accessibility settings if the [TV channel list scrolls by itself](DIRECT-SYNC.md#known-issues). The next visit defaults to **Open without assistance (Recommended)**.

## Set up Air with the TV remote

From test54 onwards, start with **Open without assistance (Recommended)**. Accessibility assistance is optional. In 1.15 through test53 the in-app shortcut requires the helper. Normal synchronization works without it.

On TPM191E, both shortcuts first try the Philips Air wizard directly. Only **Pair Ambilight Air** starts the virtual receiver. On other platforms the TV settings shortcut is still tried first.

On TPM191E, **Air receiver detected** means the TV read the virtual receiver’s settings and sent it a light command. Check the entry in the Philips wizard. If the TV already shows **Configured**, return to the app with Back and try Direct Sync. Opening the wizard alone does not confirm pairing. The app keeps the detection indicator separate from the saved configuration and from live reception.

On TPM191E, returning from the directly opened wizard closes the setup receiver and returns to the main menu if the receiver was detected or setup was confirmed. Otherwise, press Back to stop the receiver.

If Air sends pairs of frames roughly once a second, the error dialog offers **Switch to Measured** on paired TVs. This checks JointSpace first. The app keeps Air if the check fails or all sampled zones are black. After a successful switch, start Direct Sync manually. You can switch back under **Advanced options → Direct sync colour source**.

**If the wizard does not open**, wait for **Receiver ready** in **Pair Ambilight Air**, then press **Home**. Use the TV’s Ambilight settings to open **Philips Wireless Home Speakers → Settings**. Select the existing **Ambilight Air TV** if listed. Pressing **Back** on the app’s pairing page stops the receiver. **Refresh** in the Philips wizard only reloads its list. If the receiver has stopped, reopen the pairing page. The setup receiver has a ten-minute timeout. Direct Sync runs its own receiver.

1. Keep TV Ambilight on and turn native Hue synchronization off.
2. Pair the Hue Bridge on the Direct Sync screen. Pair the app with the TV using the Philips QR screen if the app does not already have saved TV authorization. Approve Android's screen-capture consent dialog when prompted.
3. In the Hue mobile app, create an Entertainment area for the lights you want to synchronize.
4. Select the saved Bridge and choose **Advanced settings → Direct sync colour source → Ambilight Air**.
5. Open **Pair Ambilight Air**. For a new setup, wait until the local receiver is ready.
6. Choose **Open without assistance (Recommended)** and confirm **OK**. If the TV opens a menu, select **Configuration** or **Settings**. Discover and configure **Ambilight Air TV**. If the arrows or OK do not work, go back, select **Remote control assistance**, follow the instructions in [the helper section](#if-the-remote-cannot-select-an-item) and choose **Open with assistance**. If Android turns the switch off, the manual option remains available.
7. Finish the Philips wizard and return to the app. A service that was already enabled before setup stays enabled. If you enabled it temporarily, check that it switched off, especially if the [live TV channel list scrolls by itself](DIRECT-SYNC.md#known-issues).
8. Stop the temporary receiver. Open **Light settings**, choose the Entertainment area, select and position the lights, then save.
9. Choose **Start direct synchronization**. The Philips wizard may appear briefly while the app reactivates Air or the TV rediscovers the receiver. Check that the app reports incoming colours.

## Opening the wizard with ADB

An [OLED810 owner](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/issues/2) completed setup with the helper off. This depends on the TV firmware. If you already have a computer authorised for ADB on this TV, follow steps 1–4, open **Pair Ambilight Air** and wait for the receiver to be ready. Leave that screen open and run the following command on the computer with the TV as the ADB target.

```sh
adb shell am start -a android.settings.AMBILIGHT_AIR
```

Choose **Configuration** with the remote, complete the wizard manually and continue at step 7.

See [Compatibility](COMPATIBILITY.md) for the scope of TV testing.

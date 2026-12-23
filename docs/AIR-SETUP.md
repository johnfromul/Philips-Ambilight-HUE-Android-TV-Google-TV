# Pair Ambilight Air on the TV

Choose **Philips Wireless Home Speakers** for the LEDs on physical speakers in test54. For Hue lights, use [Pair Ambilight Air](#set-up-air-with-the-tv-remote).

## Philips Wireless Home Speakers

The TV synchronizes the LEDs on compatible Philips speakers. You can use the shortcut without a Hue Bridge, QR pairing, root or Accessibility assistance. It does not start the app’s virtual receiver or change the Hue colour source. Once the speakers are paired, the app can be closed.

1. Connect the TV and speakers to the same Wi-Fi network. If you have the Hue Air pairing wizard open, finish or exit it first.
2. On the main screen, select **Philips Wireless Home Speakers → Open without assistance**. The TV’s menu may be accessible even if its normal settings entry is hidden. If the app cannot open it, check the TV’s own Ambilight settings.
3. Start the TV’s search. On each TAW6205, hold the light bulb button until the LEDs flash yellow. Select the physical **W6205** entries and follow the TV’s instructions. **Ambilight Air TV** is the app’s virtual receiver for Hue. Leave existing pairings intact. See the [TAW6205 manual, page 10](https://www.documents.philips.com/assets/20231122/6e13490739ff4d89ab03b0c20120954a.pdf#page=10).

**If pairing fails**, check both lengths separately. [Philips documents a pairing limitation](https://tv-sound-monitors.philips.com/s/article/What-to-do-if-my-Philips-Play-Fi-speaker-does-not-go-into-pairing-mode-when-trying-to-set-it-up-on-my-Philips-TV?language=en_US) on models including the TAW6205 and TAW6505. The Wi-Fi network name (SSID) and Wi-Fi password can each be up to **19 characters**. Either one exceeding that length can prevent pairing. The app displays this advice without reading either value.

### If the remote cannot select an item

1. Return to **Philips Wireless Home Speakers** and select **Remote control assistance**. This option is for the supported screens in the Philips Ambilight Air wizard.
2. If prompted, choose **Open Accessibility settings**, enable the service named on screen and return to the app. You can cancel here. Returning alone does not open the wizard.
3. Confirm **Open with assistance**. Try the arrows, OK and Back again. The helper adds selectable buttons to supported wizard screens. Use Back to leave.

If you enabled the service through this shortcut, the app attempts to disable it on exit or cancellation. If it was already on, it stays enabled and assistance ends. Check Android Accessibility settings if the [TV channel list scrolls by itself](DIRECT-SYNC.md#known-issues). The next visit defaults to **Open without assistance**.

## Set up Air with the TV remote

For Hue lights, **Pair Ambilight Air** requires the Android Accessibility helper to enable **Open Ambilight Air settings** and assist with remote control in the Philips wizard. The local Air receiver, TV pairing by QR code and normal synchronization can run with the helper off. You can complete setup on the TV without root or a computer.

1. Keep TV Ambilight on and turn native Hue synchronization off.
2. Pair the Hue Bridge on the Direct Sync screen. Pair the app with the TV using the Philips QR screen if the app does not already have saved TV authorization. Approve Android's screen-capture consent dialog when prompted.
3. In the Hue mobile app, create an Entertainment area for the lights you want to synchronize.
4. Select the saved Bridge and choose **Advanced settings → Direct sync colour source → Ambilight Air**.
5. Open **Pair Ambilight Air**. Choose **Enable remote control assistance in the wizard** and turn on the Ambilight + Hue service in Android Accessibility settings. Return to the app.
6. Wait for the receiver-ready message. Choose **Open Ambilight Air settings → Configuration**. Follow the Philips wizard to discover, select and configure the receiver. If the button stays grey, check that the helper is active. The app also needs a ready receiver or a previously saved Air setup.
7. Finish the wizard and return to Ambilight + Hue. The app tries to turn the helper off when you return. Check that it is off, especially if the [live TV channel list scrolls by itself](DIRECT-SYNC.md#known-issues).
8. Stop the temporary receiver. Open **Light settings**, choose the Entertainment area, select and position the lights, then save.
9. Choose **Start direct synchronization**. The Philips wizard may appear briefly while the app reactivates Air or the TV rediscovers the receiver. Check that the app reports incoming colours.

## Opening the wizard with ADB

An [OLED810 owner](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/issues/2) completed setup with the helper off. This depends on the TV firmware. If you already have a computer authorised for ADB on this TV, follow steps 1–4, open **Pair Ambilight Air** and wait for the receiver to be ready. Leave that screen open and run the following command on the computer with the TV as the ADB target.

```sh
adb shell am start -a android.settings.AMBILIGHT_AIR
```

Choose **Configuration** with the remote, complete the wizard manually and continue at step 7. The in-app button stays disabled while the helper is off.

See [Compatibility](COMPATIBILITY.md) for the scope of TV testing.

# Pair Ambilight Air on the TV

In **1.15, test51 and test52**, the app requires its Android Accessibility helper to enable **Open Ambilight Air settings** and assist with remote control in the Philips wizard. The local Air receiver, TV pairing by QR code and normal synchronization can run with the helper off. You can complete setup on the TV without root or a computer.

## Set up Air with the TV remote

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

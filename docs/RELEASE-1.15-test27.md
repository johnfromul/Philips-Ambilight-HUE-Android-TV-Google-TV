# 1.15-test27 development preview

This build brings the rootless changes tested on the Philips 55POS901F into the development branch for testing on both the POS901F and the OLED808. Android package `local.tv.hue`, version code 103, Android 8 or later.

- Select the Hue Bridge for Direct Sync. A selected Bridge Pro (BSB003 or BSBXXX) shows Direct Sync guidance when you open native setup. On a compatible TV, a selected V2 can still use the Philips native path.
- TVs without Ambilight Air can read colours over JointSpace after TV pairing and a successful colour probe. Automatic selection prefers measured colours when both sources return comparable data. You can explicitly select measured or processed. Position selection follows the reported Ambilight topology.
- When only some lights are selected, the app uses or creates a Hue Entertainment area containing exactly those lights. Configure the after-sync behaviour for that area in the Philips Hue mobile app. If the bridge cannot supply a matching area, the app reports the problem before streaming.
- The bulb settings include an overall brightness control, transition smoothing with remote focus handling, and help for the Hue after-sync setting. Backup and colour-source changes are locked during Direct Sync.
- This build checks GitHub for newer development previews and stable releases and verifies the Android package, version and signer. It contains no integration with the optional native Bridge Pro Magisk module.

## Updating

On a TV running `1.15-test26a`, install the signed test27 APK over the installed app once. The updater in test26a checks stable releases only. Keep the existing app installed to preserve its settings.

On a TV running `1.15-legacy6`, open **Advanced settings → Check for updates**, enable **Include beta**, and install `1.15-legacy8`. Reopen the app manually and repeat the check to install `1.15-test27`. The intermediate version lets the older updater recognise the development build. Alternatively, install test27 directly over legacy6. Rooted native Pro installations using legacy7 should stay on their separate module test build.

The Android installer may ask you to allow this installation source. Confirm the installation and reopen the app after the update.

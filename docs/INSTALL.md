# Installation and setup for 1.15 and test51

Use a compatible Philips Android TV or Google TV running Android 8 or later. Connect the TV and Hue Bridge to the same local network and enable Ambilight. See [Compatibility](COMPATIBILITY.md) for tested models.

## Install or update

**Replacing an earlier test51 installation.** Android version code 130 replaces code 129. The version name is unchanged, so you need to download the replacement APK manually and install it over the existing app. Keep your saved data. You can check the APK against [SHA256SUMS.txt](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test51/SHA256SUMS.txt).

- **Preview** · [Download test51](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/download/v1.15.1-test51/Ambilight-Hue-1.15.1-test51.apk). From 1.15 or test41–test50, you can also open **Advanced settings → Check for updates**, enable **Include beta releases** and check again.
- **Stable** · [Download the latest stable APK](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/latest/download/Ambilight-Hue-latest.apk). Leave beta releases off to stay on the stable channel.

Stop sync before a manual update. Keep the existing app installed to preserve its data. Confirm the Android installer and reopen the app. Disabling beta releases after installing a preview affects future update checks only.

If you already use ADB, you can install the downloaded APK from a computer. Replace the example address and port with your TV’s details. For the stable release use `Ambilight-Hue-latest.apk` in the install command.

```sh
export TV_SERIAL=192.0.2.10:5555
adb connect "$TV_SERIAL"
adb -s "$TV_SERIAL" install -r Ambilight-Hue-1.15.1-test51.apk
adb -s "$TV_SERIAL" shell am start -W -n local.tv.hue/.RootAreasActivity
```

## Direct Sync

1. Turn off the original Philips Hue synchronisation. On the main screen find your Bridge, check its identity and follow the certificate and pairing prompts. Press the physical Bridge button when requested.
2. Pair the app with your TV. Follow the Philips QR and Android capture prompts when offered.
3. Open **Advanced settings → Direct sync colour source**. Choose [Ambilight Air](AIR-SETUP.md) and complete its separate pairing, or use JointSpace and check the available TV colours.
4. Create an Entertainment area in the Philips Hue mobile app. Open **Light settings** on the TV, load the areas, choose lights and positions and save. Start Direct Sync. See the [Direct Sync guide](DIRECT-SYNC.md) for smoothing, standby and recovery.

## Enter a TV PIN from a computer

Test51 still uses QR pairing on supported TVs. On a PIN-only TV, try **TV** first. If the Philips prompt covers the input field, use **PC · ADB** with a computer already authorised for ADB on that TV.

1. With Python 3 and ADB available, open a terminal at the root of the test51 source tree. Run `adb devices` and find the TV serial. Replace `SERIAL` below with that entry.
2. Run `python3 tools/pair_pin.py -s SERIAL` using the [included script](../tools/pair_pin.py).
3. Select **PC · ADB** on the TV. Leave the Philips prompt open and enter the four digits at the terminal within 30 seconds. Check the result on the TV.
4. If the request expires, start a fresh request and use the new PIN. Never share your PIN or pairing data.

This is separate from the Android Accessibility helper used to open the [Air wizard](AIR-SETUP.md).

## Native mode

1. Stop Direct Sync and open **Advanced settings → Native mode**. Existing users can check the configured Bridge and start with their current selection. Older TVs may open the original Philips wizard.
2. For a new V2 setup, open the Bridge and lamp configuration. Search for the Bridge or enter the address manually. Pair the Bridge and the app with the TV. These are separate authorisations.
3. Load compatible lights, select up to ten colour lights, then assign positions and brightness. Choose **Save – Pair – Sync** and wait for confirmation. If you are switching between supported Bridges, saving the new selection leaves sync off. Start it from the native menu.
4. Check that the lights follow Ambilight. The saved switch and the Philips service report describe different stages of startup. If discovery is blocked with two Bridges online, hold **OK** on Start for instructions. See the [1.15 release notes](RELEASE-1.15.md).

## Saved settings and drafts

Existing native positions, brightness and placement are loaded for the paired Bridge. New lights use the native default placement. Compatible types are Color light and Extended color light; White ambiance is not offered. Existing selected native lights absent from the compatible list are retained.

Selections, positions and brightness are also saved as a private per-Bridge draft while editing, so leaving and reopening the screen does not lose unfinished work. The draft is reused only while the underlying native configuration matches its baseline. A confirmed native save takes precedence over an older draft. Back returns from light configuration to the setup menu.

Before changing native records, the app saves a private recovery snapshot. Failed saves attempt to restore the previous credentials, records and On/Off setting. An interrupted save exposes **Restore previous configuration** and blocks another setup until recovery. Do not clear app data until recovery succeeds. This is a configuration snapshot, not a full TV backup; recovery cannot be guaranteed across firmware changes or hardware/network failures. Native Philips code can log Bridge credentials, so do not publish raw native logs.

## Verify and troubleshoot

If Bridge pairing succeeds but TV authorization is missing, complete the App pairing permission step in the same setup menu and save the lights again. Previously valid TV API credentials are reused. If credentials were invalidated by a firmware reset rather than simply erased, further recovery may be required; do not assume a saved token is still valid.

A native On result verifies the switch and service notification, not optical synchronization. Confirm that Ambilight is enabled and the lights follow screen colors. **Turn off synchronization** asks the Philips service to restore previous lighting; it does not choose a named Hue scene.

The optional root-only original-wizard repair is documented in [WIZARD-RUNTIME.md](WIZARD-RUNTIME.md). It is separate from the rootless in-app setup.

## Optional computer-side TV API recovery

Python 3, curl and ADB are needed only for this alternative. Run from the repository root with TV_HOST and TV_SERIAL set to your actual TV:

```sh
python3 tools/tv_api.py pair
python3 tools/tv_api.py grant PIN_FROM_TV
python3 tools/tv_api.py get HueLamp/power
python3 tools/provision_launcher.py --serial "$TV_SERIAL" --host "$TV_HOST"
```

The TV displays a short-lived PIN. The pairing helper stores private state in ignored `tools/jointspace-private.json`; do not share it. `pair` refuses to replace existing state. After a wipe use `renew` deliberately to request fresh credentials, then grant, verify and provision again. Use `--replace-certificate` only after verifying an intended TV certificate change.

The computer helper accepts the TV's self-signed certificate. The Android app pins its certificate fingerprint after initial local pairing and always uses 127.0.0.1:1926. The provisioner requires Android DUMP permission through ADB shell; ordinary apps cannot use it. Never publish provisioning payloads or private app data.

## App backup and reset

Stop sync before backing up, restoring or clearing settings. Backups can include pairing data. Keep them private. Clearing app data removes local setup information. A reset does not revoke authorisations stored on the Bridge. The optional Air reset opens the TV’s own settings. If recovery is pending, complete it before starting a new setup.

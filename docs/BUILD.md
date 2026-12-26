# Build from source

Use Python 3, a JDK with `javac`, Android SDK platform 36 and build-tools 36.1.0. No Gradle dependencies are required. `JAVA_HOME`/PATH must provide a suitable JDK for the installed Android tools.

The Android 5 test build also requires Google's `desugar_jdk_libs` 2.1.5 jar
and its matching `desugar.json` configuration in
`$ANDROID_SDK_ROOT/extras/desugar_jdk_libs/2.1.5/`. These are distributed
under their respective upstream licences (GPL 2 with Classpath Exception and
BSD 3-Clause).
```sh
export ANDROID_NDK_HOME=/path/to/Android/ndk/version
export ANDROID_SDK_ROOT=/path/to/Android/sdk
export HUE_KEYSTORE=/private/path/to/your-signing.keystore
export HUE_KEYSTORE_PASSWORD='your-keystore-password'
# Optional if your key password differs:
export HUE_KEY_PASSWORD='your-key-password'
python3 build.py
```

For a new signing identity, create your own keystore interactively using `keytool`; keep it outside this repository. `HUE_KEY_ALIAS` can select an alias if needed. Optional `ANDROID_BUILD_TOOLS_VERSION` and `ANDROID_PLATFORM` override defaults 36.1.0 and 36.

Version 1.15 builds the read-only service status helper in `native/hue_epoch.c` for armeabi-v7a, arm64-v8a, x86 and x86_64. Set `ANDROID_NDK_HOME` to an installed Android NDK with Clang. If unset, the build needs a Clang supporting all four Android targets, the SDK build tools’ `lld` and the RenderScript libc stubs for each ABI. Set `CLANG` to override the compiler in that case.

The output is `build/ambilight-hue-launcher.apk`. The script creates its output directories, compiles Java and resources, adds DEX, aligns, signs and verifies the APK. Passwords are supplied to apksigner through environment references rather than literal command arguments.

The sources include the shaded Bouncy Castle 1.85 libraries in `libs/` for Hue Entertainment. The licence is included in `assets/licenses/`. This experimental build targets a minimum Android API of 22.

This fork has not been tested on an Android 8 or newer TV. Native mode remains
available in the code for compatible newer TVs, but its behaviour in this fork
is unverified.

On the QV151E with Android 5.1, the JointSpace API does not expose a reliable
native Hue or Ambilight power state. Direct Sync requires explicit one-time
consent to operate with both states unverified. Keep native Philips Hue sync
off and Ambilight on. After a successful start, the app requests automatic
resume after reboot or wake; Stop clears that request. Consent can be
withdrawn in the Direct Sync colour-source settings. This does not enable
firmware features such as Ambilight Air on unsupported TVs.

On the QV151E, when the TV reports that it has entered standby while Direct
Sync is running, the app stops its Entertainment stream and switches off the
selected lamps. It keeps the resume request for wake-up. If the Bridge cannot
confirm the switch-off before networking is suspended, a recovery record is
kept and retried after connectivity returns. Power loss or a network shutdown
before the standby event may prevent the lamps from switching off immediately.

The QV151E build is not a full port: native Philips integration and TV QR
pairing remain unavailable on this device. The API-5 Direct Sync path,
Bridge pairing, and one standby/wake cycle have been exercised. Other controls,
backup/restore, and recovery after standby failures still require device testing.
Bridge stream interruptions and automatic recovery have been observed; the
ownership monitor recorded HTTPS response timeouts while streaming. The
underlying cause remains unconfirmed.
Backups on API 22 are
passphrase-protected; keep the passphrase safe because it cannot be recovered.
In-app and automatic update checks are disabled in this fork. Install
updates manually via ADB; do not embed GitHub credentials in the APK.

Run the tests with `python3 -m unittest discover -s tests -v`. To update an existing installation, use an APK signed with the same identity. Uninstalling a differently signed build removes its saved settings.

## Manual installation

Stop Direct Sync in the app, then run `adb -s TV_ADDRESS:5555 install -r
build/ambilight-hue-launcher.apk` from a trusted machine. Check that ADB reports
`Success` before reopening the app. Do not uninstall the existing app to work
around a signing mismatch: that would remove its saved settings.

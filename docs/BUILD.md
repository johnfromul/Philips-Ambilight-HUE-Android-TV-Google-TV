# Build from source

Use Python 3, a JDK with `javac`, Android SDK platform 36 and build-tools 36.1.0. No Gradle dependencies are required. `JAVA_HOME`/PATH must provide a suitable JDK for the installed Android tools.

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

The sources include the shaded Bouncy Castle 1.85 libraries in `libs/` for Hue Entertainment. The licence is included in `assets/licenses/`. The minimum Android API is 26.

Run the tests with `python3 -m unittest discover -s tests -v`. To update an existing installation, use an APK signed with the same identity. Uninstalling a differently signed build removes its saved settings.

## Stable release downloads

For every stable release, attach the signed APK as `Ambilight-Hue-latest.apk` and mark that app release as Latest. Keep module releases and previews out of Latest. The permanent [stable download link](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/releases/latest/download/Ambilight-Hue-latest.apk) uses this exact filename. Keep the version in the release tag and Android manifest. For 1.15 the tag is `v1.15`, the Android version is `1.15` and the internal code is 128. The in-app updater checks that the stable tag belongs to the history of `main`.

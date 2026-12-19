# Technical notes and verification history

## Tested TV software

- TV: Philips **65OLED909**, Android 14.
- Firmware: **`TPM231WW_R.201.100.146.220`**, build **`3000428`**.
- Kernel: **`5.15.180-android14-11-00042-g766efc243647-dirty`**.

These versions come from the saved TV diagnostics for the tested setup. Compatibility with other firmware or kernel versions has not been verified.

## Version 1.6 addressing and reset recovery

The Android launcher connects to `https://127.0.0.1:1926/6/HueLamp/power`; the saved LAN/VPN host from 1.5 is ignored. The provisioning provider normalizes legacy host input to loopback and its status method reports the effective host. A computer-side provisioner still needs the TV's reachable LAN address to discover the initial certificate.

On October 24, an old saved TV IP caused EHOSTUNREACH. After fixing that address, old pre-wipe API credentials returned HTTP 401. Fresh on-screen PIN pairing restored authorization. Off then passed POST and verification GET and the native active indicator became false. These are separate causes; the loopback fix does not bypass authentication or restore invalid credentials.

## Native integration

The development build checks the bridge selected by Philips separately from the Direct Sync selection. A paired BSB003 or BSBXXX requires a live response from the optional native bridge module in the Philips service. The module probe runs under the regular app UID. It sends a package-scoped request with the bridge address, model, MAC, Bridge ID and certificate fingerprint. Pairing keys stay out of the request. The notification module is independent.

The native menu refreshes this check while visible. Start, native setup and boot recovery check again. If the module does not confirm the Pro, use Direct Sync. Stopping native sync remains available. A normal V2 start needs no module. Switching the Philips configuration between paired bridges requires a separate confirmation while sync is off and leaves it off. A V2 with no compatible lamps can be selected, but cannot start sync.

The OLED909 firmware contains `org.droidtv.alhuewizard`, although the regular settings menu does not expose the original Ambilight + Hue integration. The launcher delegates to the installed service; it does not embed a replacement synchronization engine.

Version 1.8 sends an authenticated Digest request to `https://127.0.0.1:1926/6/HueLamp/power` with `{"power":"On"}` or `{"power":"Off"}`. Headers and body are sent in one socket write: separate writes reproduced HTTP 200 acknowledgements without applying the command on the tested TV. A GET verifies the saved value on a new TLS 1.2 connection with a fresh Digest challenge. Every connection validates the leaf certificate's SHA-256 fingerprint.

After an accepted write (or an ambiguous transient transport failure), it notifies the native service before verification with `org.droidtv.ambihue.HueService.ALHUEON` or `org.droidtv.ambihue.HueService.ALHUEOFF`. On the tested TV, changing the saved setting alone did not wake the native service after restart. Service-only On failed while the saved setting remained Off.

The recovery sequence permits at most two explicit state writes, with up to two fresh-session verification reads per write. Authentication, certificate and protocol failures are not treated as transient errors. A failed verification cannot skip the initial native intent. See [diagnostic details](DIAGNOSTICS.md).

Native power corresponds to ITvSettingsManager ID 120 / ACFG 16385. The runtime indicator is `odm.tpv.sys.HueIsActive`. The native status activity is `org.droidtv.alhuewizard/org.droidtv.ambihue.AmbiHueDialogActivity`.

## Light selection

The launcher reads the TV's paired bridge identity, pairs its own local Hue API access using the physical bridge button, and offers `Color light` / `Extended color light` devices. It writes the chosen IDs to `content://org.droidtv.ambihue.provider/HueLampsInfo`, retaining existing position and brightness settings. This describes the original picker. Since 1.11, the app also obtains a Bridge client key, passes credentials through the exported Philips LinkService Binder interface, configures positions/brightness and starts the native HueService directly. The original wizard is optional. A private recovery snapshot is kept until native setup commits; interrupted saves require recovery.

## Verified on October 21, 2026

- Signed v1.5 APK installed successfully, versionCode 6.
- Consecutive Off → On → Off → On → Off operations completed using the final client.
- POST and verification GET returned HTTP 200 during those checks.
- Runtime state changed to true after On and false after Off.
- The native status dialog independently reported `Pixel enable: 0 alhueonoff 0` after the final Off.
- A prior authorized standby/wake test preserved manual Off. This does not establish automatic Off when entering standby while On.
- The final build was left with native Off. A new full restart after final verification and long-duration stability were not tested.

## October 22, 2026 incident

The launcher reported the native switch enabled, but `HueIsActive` was false. Native logs reported prerequisites true, Ambilight conditions false, and configuration valid. The user confirmed that the TV's own Ambilight was off; switching it on restored Hue synchronization. A USB LAN/VPN setup was present, but did not prevent successful operation after that change. No reliable event showing when or why Ambilight had turned off was recovered.

## Historical limitations

An experimental `hue-acfg` tool printed successful writes but actually failed to connect to the settings IPC service under SELinux. Its output is not evidence of a successful settings write. Do not use that method. No SELinux or firmware changes were made.

The original wizard did not reliably react to OK on selection checkboxes or Done. Direct database selection and the native position configuration were used. The exact action that originally exposed the native configuration menu was not established reliably; there is no verified universal command for bypassing its initial Done screen.

## 1.12 pairing flow and wait UI

The setup menu prepares an explicit TV pairing intent and Accessibility permission. If no TV API credentials exist, saving light configuration requests/verifies the local Philips PIN authorization before native writes. Existing credentials are retained otherwise. Discovery and Bridge-button pairing share a 120-second monotonic-time budget and a one-second countdown; callbacks from a superseded discovery are ignored. Draft lamp selection/positions/brightness are private and scoped to the Bridge and the native configuration baseline. No native secrets are added to diagnostics.

## 1.15-test39 · Optional root check

Advanced settings → Root features shows two independent module checks under the app UID. A positive Pro result requires a compatible paired Pro selected in the Philips service and a fresh response for that profile. A V2 selection cannot establish Pro support. The Google TV notification check verifies the existing overlay resource. Neither check starts synchronization or changes the bridge.

A short press on Check root access runs a single fixed UID check in a separate process. Hold OK for help. In Magisk 31.1 grant access to Ambilight + Hue (local.tv.hue) using Superuser → Grant Superuser. Older versions can display their own prompt. Only a successful exit and UID 0 produce a checkmark. The opt-in launch preference defaults to off and is cleared by settings reset. The result is checked again on return to the open dialog or on resume with automatic checking enabled. Disabling checks does not revoke a grant in Magisk. Ordinary paired Direct Sync works without a grant. To suppress repeated access messages in Magisk 31.1, select the app name under SuperUser and switch off Notifications for this app. Logging can stay enabled.

## 1.15-test39 · Direct Sync with optional Philips status

The new Direct Sync checkbox under Root features is independent of the launch check and off by default. It authorizes recurring read-only checks via su while the screen or service needs TV status. Disabling it leaves the Magisk grant unchanged. The preference is local and cleared by settings reset. The helper requires 65OLED909/12, incremental build 3000669, boot completion and the tested SHA-256 of the 32-bit settings interface. A separate process reads the service three times and accepts a stable, complete result only. It never loads TvSettingsManagerNative. On failure a paired TV uses JointSpace.

Air supplies colours independently of JointSpace. To start without TV API credentials, select Air, complete the Air setup, enable the new option and grant the app root. The Hue Bridge still requires its own pairing and an Entertainment Area. Saved Air configuration (577) and the Air switch (575) do not prove reception. The source must receive fresh frames and the UI confirms ownership of the stream separately. An active native service or enabled native Hue switch (120) blocks Direct Sync. Ambilight (688) must be on. Style (689), AI override (1433) and music subtype (1464) are diagnostic values. Measured and processed data always require TV API pairing.

If JointSpace times out, Air has 45 seconds to verify TV status again. The limit extends to 150 seconds only with explicit native inactivity, fresh colour data and recently confirmed Hue ownership. A confirmed conflict stops the session. A lost JointSpace connection in measured or processed mode triggers a retry after 1 second, then at 2-second intervals, then at 5-second intervals after ten failures. The limit is 30 JointSpace attempts. Other restarts have a six-attempt budget. A stable stream of at least ten seconds resets the budget. A manual stop cancels pending recovery.

Direct Sync checks Entertainment ownership every five seconds. If the area is free, the app can reconnect. It stops sending if another owner takes over and preserves recovery state if cleanup cannot safely finish. If ownership cannot be verified for 15 seconds, it ends the stale session and attempts recovery.

When the OLED909 panel is off, the Philips master switch can stay enabled even though the current style is Off. With TV pairing, the app also checks the style via JointSpace. A running stream tolerates an unavailable supplementary check. A session already waiting for Ambilight needs confirmation before resuming. Unpaired Air cannot use this extra check. When the saved native switch is Off but HueIsActive remains true for 15 seconds, the app enables another explicit stop request at the next refresh. It never forces the flag to false.

### Direct Sync response tuning

Direct Sync stores the smoothing time separately for Air (0.55 s), measured (0.75 s), processed (0.70 s) and adaptive music (0.20 s). Auto uses the actual JointSpace source. The old shared value migrates once to the selected source unless it equals the former default of 0.70 s. Older builds saved that value even when only editing lamp positions. Manual music mode works without root. With Philips status enabled, automatic music mode follows a fresh, enabled, non-AI Music style and falls back to the source profile when that reading expires. The music filter responds to RGB activity. It does not analyze audio.

HueFrameClock waits out the remainder of a 40 ms interval on the single sender. A late frame starts a new interval. The service logs both successful ticks and dtls_sent. OLED909 reference tests with two lamps on Pro reached about 24.7 sends/s. Each profile can be adjusted independently from 0 to 2 seconds. Zero bypasses the app filter. The TV can still smooth Air. Explicit processed selection stays available with a warning if the probe sees only black while measured has colour. The read-only HAL colour benchmark remains separate.

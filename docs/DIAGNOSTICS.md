# Diagnostics

## Export a ZIP on the TV

In test51 or later, reproduce the issue once and note the local time, what you saw on the TV and lights, and any operation ID. Open **Advanced settings → Export diagnostics to ZIP** before clearing data or reinstalling.

On Android 10 and later the file is in `Download/Ambilight+HUE/Diag`. Older versions can use app storage. Check the path in the confirmation dialog. Export only saves a local file. Review `summary.txt` and the diagnostic history for device names, network addresses and identifiers before sharing privately. For an existing forum report, use your nickname as the ZIP filename.

## Test56 checks

- On TPM191E the export includes a read-only comparison of `HueIsActive`, `HueService` and `HueStream`. The latter two describe service and setup state. Neither confirms that the lights follow the picture. The Native Mode screen records changes under `native.tpm191e.flags`. When the TV confirms only the switch setting, check whether the lights follow a changing picture before reporting a failure.

- On TPM191E, `air.setup.indicator` distinguishes a receiver detected by the TV from an explicit configuration confirmation. Check `direct.air.startup` separately for incoming frames.

- For physical lamp positions in Direct Sync, check `direct.bottom` after the first Air frame. With B assigned, `source=air zone_id=10` identifies the received lower centre. JointSpace reports `virtual` or `physical` on its own path.
- For Air pairing, `air.setup.route` shows which launcher was available. Confirm that the wizard actually appeared on the TV.
- For an Air start, look for `direct.air.startup` with the ID from the dialog. A manual start has up to three numbered attempts under one ID. A confirmed paired burst ends that start without further retries. The app counts decoded ten-zone frames and rejected local packets. It reports the first 16 frame intervals in milliseconds, gap statistics, the longest run with gaps under 250 ms, and counts of non-black, coloured and changed frames. Peak intensity and the largest channel change use 16-bit values. The report omits raw packets and individual zone colours.
- `air_intermittent` means at least one valid frame arrived during the start or retry but a stable stream was unavailable. `air_unavailable` means the app received no valid frame. Export after the start has succeeded or the error is visible so the ZIP includes both attempts if there was a retry.
- For a failed brightness preview, include the message and number of selected lamps. The ZIP includes `lights.preview.blocked` for the displayed reason and `lights.preview.restored` on success.
- For a blocked native Bridge change, correlate `setup.baseline.checked`, `native.bridge.selection` and `setup.switch.blocked` by operation ID. A missing confirmation can also mean the TV has no compatible receiver. Leave the existing setup in place.
- If lights come back on after a native stop, wait at least 35 seconds before export. When the same selection and Bridge can still be verified, the app requests lamp states at about 2, 10 and 30 seconds. Check `native.stop.lights` for the elapsed time, on/off and unknown counts, colour modes and mean colour temperature in mirek for active CT lamps. The probes only read lamp states. A later change alone cannot identify its cause. A new request, a different selection or process termination may prevent later samples.

## Diagnosing delayed Hue activation

Launcher 1.7 and later record each On/Off request with a random correlation ID, wall-clock timestamp, monotonic timestamp, elapsed durations and network transport flags. Events distinguish TCP connect, TLS handshake, request write, status/header/body reads, Digest challenges, HTTP status, saved switch verification and native service notification. Failures record exception types, categories, cause chains and bounded stack frames. Raw exception messages are omitted because they can contain credentials or response data.

In the 1.15 preview, private JSON-lines files rotate at 1 MiB, retaining up to ten files (10 MiB). They survive activity closure and process restarts, but not uninstall, data clearing or a TV wipe. Android logcat receives the same events. A write failure is reported to logcat and never prevents a power request.

After a power attempt, read-only checks sample the saved native switch at 2, 10, 30 and 60 seconds. Times are target delays; slow requests can delay later samples. A newer request cancels remaining older samples. Checks continue after closing the activity while its process remains alive. Android process termination can end monitoring. These checks **do not establish actual lamp synchronization**; they help identify unexpected switch changes. These observational checks never write settings or restart services. In 1.8, the preceding explicit button command has its own bounded recovery: up to two state writes, each followed by a service notification and up to two reads on fresh TLS connections. Socket timeouts are capped by the remaining command budget (30 seconds), with a 3-second normal read timeout for GET. Certificate/authentication failures are not retried as transient failures.

## Native Mode in test50

After a rejected Pro selection, look for `setup.switch.blocked` with `reason=module_unconfirmed`. On the next V2 start with both Bridges connected, a redirect can still produce `native.discovery.risk`. A subsequent `native.v2.warm.verified` confirms that the saved V2 session passed the checks again. A new Philips service or changed Bridge can still require a fresh connection.

## Native Mode in test49

- On affected builds the app samples V2 ownership and service activity for up to 45 seconds. After a continuous hold of at least 5.2 seconds it checks the Bridge and service identity. A successful `native.v2.warm.saved` ends the watch early. If the window expires, look for `native.v2.watch.expired`. Expiry alone cannot establish what the lamps are doing.
- A lost connection can trigger one automatic recovery. The app checks for a fresh continuous hold after reconnecting. The manual restart button requires 30 seconds of observed inactivity with the switch on and is unavailable during automatic recovery. The separate stop retry still uses 15 seconds.
- The green message reflects the service activity flag. For the first ten seconds of observed activity the menu adds a reminder about lamp response time.

## Native Mode in test48

- After a reboot, look for `native.resume.boot` and `native.resume.skipped` with `reason=discovery`. This indicates that the app skipped a potential stall while the saved switch was On. The notice applies only to the same boot and native Bridge. Turning the switch off or confirming service activity clears it.
- `native.start.skipped` with `reason=dynamic_scene` records a moving Hue palette detected before the manual start request. Select a static colour and try again. A failure during setup still follows the configuration rollback path.

## Native Mode since test47

- Check `native.discovery.risk` before diagnosing a failed V2 start. A redirect or a missing Bridge name can stall Philips discovery before any streaming attempt.
- `native.v2.warm.saved` records a confirmed V2 session. Look for `native.v2.warm.verified`, `native.v2.warm.denied` or `native.v2.warm.cancelled` on subsequent requests. Restarting the app and restarting the Philips service have different effects.
- `native.v2.lease` reports whether Philips holds the Bridge (0) or has released it (2). If an acquired Bridge is released while activity stays true, look for `native.v2.transport.retry` and `native.v2.transport.result`.
- After Off, check `native.stop.recover` and `native.stop.rechecked` for a stale service flag. Check `native.restore.verified`, `native.restore.complete` or `native.restore.skipped` for the outcome of light restoration.

## Native Mode since test44

The saved Hue switch and the Philips service activity flag are separate signals. A successful write or an accepted service intent only confirms the request. Check the lights as well as the status line.

- Follow a manual restart by its request ID and `restart_v2=true`. The `native.v2.restart` steps bracket the OFF command, settling time, inactivity check, identity recheck, Bridge release and ON command. `native.v2.identity` records successful identity checks and a light count. If a step fails, inspect `native.v2.restart.failed` and `request.error`. A failure after OFF can leave the switch off.
- For Save–Pair–Sync, look for `setup.commit.ok` and `setup.native.start.observed`. The first records saved settings. The second reports activity at the end of the identity watch. Check `observation.result` for later changes. A rollback cancels pending observations for the abandoned setup.
- A timeout in the separate Ambilight lookup now produces `observation.ambilight.error`. The Hue result is retained with `ambilight=unknown`. At 10 and 30 seconds, if V2 is enabled but inactive, `native.v2.check` compares the stored address with the app profile and checks the app’s authenticated Bridge access. This cannot confirm the Philips service’s own connection.

## Collect immediately after a problem

Note the approximate local time, button pressed, diagnostic ID if shown, and observed lamp behavior. Keep the app installed. From a computer with authorized ADB:

```sh
python3 tools/collect_diagnostics.py --serial TV_IP:5555
```

Use `--adb /path/to/adb` if needed. The output directory contains persistent launcher events and an allowlisted extract of native Philips logcat events (state transitions, discovery results, switch changes and exception types). Raw native logs can include Hue authentication keys, so the collector holds them only in memory and never exports complete lines. The native ring buffer is finite; collect promptly.

For a read-only API health check without changing synchronization:

```sh
adb -s TV_IP:5555 shell content call --uri content://local.tv.hue.tvapi --method diagnostic-check
```

In test54 and later, stop Direct Sync before using the following read-only check. It compares Measured and Processed samples, reports the automatic source choice and logs supported native timing estimates. It leaves the saved source and Bridge settings unchanged.

```sh
adb -s TV_IP:5555 shell content call --uri content://local.tv.hue.tvapi --method diagnostic-zones
```

Export and health-check operations require Android DUMP permission, available to authorized ADB shell. They are unavailable to ordinary apps. Export excludes provisioning preferences, credentials, certificate values, response bodies and authentication headers. Do not publish raw logcat or the application's shared preferences.

## Limits

The launcher cannot identify every writer of native TV settings or observe every internal Philips failure. Standard Android permissions do not let it continuously read another app's logs. A saved On switch or accepted service intent does not prove that lights received colors. Correlate launcher events with native transitions and user observations. If Philips does not log the original cause, this diagnostic version cannot reconstruct it with certainty.

## Long-running Direct Sync log to USB

Connect one writable USB flash drive to the TV and connect ADB. The script finds a single mounted public volume with `sm list-volumes public`. With several volumes, pass the exact `/storage/<volume-id>` path as an argument. The ADB shell needs write access to the drive.

```sh
adb push tools/usb-logcat.sh /data/local/tmp/ambilight-usb-logcat.sh
adb shell -t sh /data/local/tmp/ambilight-usb-logcat.sh
```

The script writes to `ambilight+hue/` at the USB root and rotates at 8 MiB with up to eight older files per run. Keep the ADB session open and press Ctrl+C before unplugging the drive. If sync stops unexpectedly, note the TV time, Bridge, colour source and whether Direct Sync still showed **Running**. Share the files covering that time and, if available, `Download/Ambilight Hue/ambilight-hue-diagnostics.jsonl`. Review logs for personal data before posting. The USB filter omits the Philips native Hue tags, which can contain Bridge secrets.


### Air frames arriving in pairs

For a failed Air startup, compare each attempt under the same operation ID. The app reports `paired_bursts` when at least eight valid frames alternate between gaps of 0–25 ms and 850–1150 ms. This classifies an observed timing pattern only. The startup requirements still apply.

`black_first` and `black_second` count short intervals with exactly one black frame. `lit_changes` counts changes between successive non-black frames, excluding intervening black frames. These are counts only. The logs do not include raw zone colours. A successful Measured check means that at least two frames were readable and at least one had nonzero pixels. Watch a moving scene to confirm that the lamps follow it.

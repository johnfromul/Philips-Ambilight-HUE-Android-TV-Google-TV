# Changelog

## 1.15.1-test59 (165) · development preview

[Changes since build 164 and validation results](docs/RELEASE-1.15.1-test59.md)

- Keep Hybrid response, Measured highlights and the TPM191E pairing methods from test58.
- Read JointSpace colours independently of the Hue sender. During a short read failure, repeat the last delivered lamp values for up to 10 seconds. Stop and confirmed Ambilight Off take priority. Retry a full start after a longer interruption.
- Check responsive TVs more frequently and back off on slow reads. Prepare the zone probe alongside Bridge checks when resuming the same configuration.
- Carry the original white and brightness across repeated pauses and recovery. Guard early unexpected XY drift while respecting manual CT and power changes.
- Hold the last output during short Air gaps and guard tuner changes in Measured. Only interpret all-zero Air markers on the previously verified firmware.
- Restore Measured shadow tint at nonzero minimum brightness, with a default of 25%, and adaptive corner blending. Native Mode remains under Philips control.
- Explain when to retry opening setup during a zone check or Bridge switch. Keep the existing guard for active sync and recovery.
- Offer backup before repeating setup, label the active Hue Entertainment Area, tailor Air guidance to TV capabilities and highlight unavailable Philips speaker menus.
- Restore translated RGB controls and sample labels, German formal address and French RGB terminology. Localise Hybrid and Air colour controls.


## 1.15.1-test58 (development preview, build 164)

- **Setup wizard.** Connect the Bridge, pair the TV, choose a colour source and assign your lights. Manual setup and backup restoration remain available.
- **Hybrid Direct Sync.** On supported TVs, combine Ambilight Air with JointSpace Measured for shadow detail and optional Measured highlights. Choose Off, Standard or Fast for Hybrid response and adjust smoothing independently. Restart Direct Sync after saving changes.
- **Colour and brightness.** Save brightness, gamma, saturation and black threshold separately for Air, Measured and Processed. Air also offers colour correction and highlight compression. TVs without Air show the JointSpace profiles.
- **TV pairing on TPM191E.** Enter the PIN using the remote in a dialog or an optional floating panel. The existing computer method remains available.
- **Diagnostics and recovery.** Inspect the latest RGB sample and export zone and lamp readings with Hybrid transition details. This build also improves handling of interrupted sync and the restoration of white lights.

See the [installation and testing notes](docs/RELEASE-1.15.1-test58.md).

## 1.15.1-test56 (development preview)

Build 134 recovers interrupted starts with an inactive Entertainment area, checks white temperature after a manual stop and improves native Bridge identification. It adds Air zone 10, clearer startup messages, updated French translations and Mac Terminal pairing help. See the [release notes and recovery instructions](docs/RELEASE-1.15.1-test56.md).

## 1.15.1-test54 (development preview)

Build 132 adds Philips speaker settings, optional Air assistance and a virtual bottom position in JointSpace. It improves L3/R3 sampling, pause and resume, zero-brightness handling, native handoff, firmware checks and diagnostics. See [all changes since test52, including the test53 work](docs/RELEASE-1.15.1-test54.md).

## 1.15.1-test52 (development preview)

Test52 preserves white and grey in JointSpace, reduces colour flashes near black in Direct Sync and records brief RGB differences between diagnostic snapshots. See the [release notes and OLED909 test results](docs/RELEASE-1.15.1-test52.md).

## 1.15.1-test51 (development preview)

Android version code 129. Test51 checks conflicting Ambilight status before stopping an active Air session on Philips build 3000669. It resolves Hue channels within the selected area, supports larger inventories and lets users retry or skip unreachable lamps. It also improves Bridge discovery and manual IP entry, adds PIN entry via an authorised ADB computer, reports native recovery results and exports diagnostics to ZIP. See the [release notes, limitations and test results](docs/RELEASE-1.15.1-test51.md).

## 1.15 (stable)

Adds Direct Sync with Ambilight Air or JointSpace and Hue Entertainment, expands TV and Bridge support, improves pairing and native V2 recovery, and adds backup, calibration and in-app updates. See [all changes since 1.12 and upgrade instructions](docs/RELEASE-1.15.md).

## 1.15-test50 (development preview)

Preserved the V2 confirmation when a Pro switch is rejected, disabled lamp controls during native saves and updated the German translations. See the [release notes](docs/RELEASE-1.15-test50.md).

## 1.15-test49 (development preview)

Extended native V2 connection checks for slow starts, delayed manual retry and added status messages for automatic recovery and lamp response. Removed duplicate dialog text in native setup. See the [release notes](docs/RELEASE-1.15-test49.md).

## 1.15-test48 (development preview)

Explained skipped native V2 recovery after a reboot, added long-OK instructions and fixed initial remote focus. Dynamic Hue scenes now get specific guidance before colour comparisons. See the [release notes](docs/RELEASE-1.15-test48.md).

## 1.15-test47 (development preview)

Added checks for stalled Philips discovery and support for restarting a verified native V2 session with a second Bridge online. Added a single retry after early V2 transport loss, improved stopping and light restoration, and clarified Bridge switching. Includes the internal test45 and test46 changes. See the [release notes and cold-start limitation](docs/RELEASE-1.15-test47.md).

## 1.15-test44 (development preview)

Added a guarded OFF/ON restart for inactive native V2 sessions, an explicit Philips start request after saving and independent status diagnostics. Fixed remote focus and return to Native Mode after saving. See the [release notes](docs/RELEASE-1.15-test44.md).

## 1.15-test43 (development preview)

Reopening the app after an update can now restore a previously active Direct Sync session. Starting with test43, the updater pauses active streaming before installation and attempts to resume it if you cancel. Manual stops remain in effect. See the [release notes](docs/RELEASE-1.15-test43.md).

## 1.15-test42 (development preview)

Back returns to the parent menu with the previous selection highlighted. Manual update checks keep the update menu open. The app now handles installation permission and Ambilight Air setup results separately. See the [release notes](docs/RELEASE-1.15-test42.md).

## 1.15-test41 (development preview)

Added dropdown arrows, localised JointSpace guidance and an earlier warning when processed returns only black. The updater now uses the renamed GitHub repository. Install test41 manually over test40. See the [release notes](docs/RELEASE-1.15-test41.md).

## 1.15-test40 (development preview)

Added Air support for Ambisleep and Lounge Light, standby recovery, an optional app-only power exemption and Direct Bridge address checks. Improved light preview focus, source selection, native V2 diagnostics and the update screen. See the [release notes](docs/RELEASE-1.15-test40.md).

## 1.15-test39 (development preview)

Includes internal test38. Added per-source and adaptive Music smoothing, Hue stream ownership checks, recovery after connection loss and optional read-only Philips status on OLED909. Improved previews, lamp names, native Bridge checks, stop handling and Magisk help. See the [release notes](docs/RELEASE-1.15-test39.md).

## 1.15-test37 (development preview)

Added once-daily checks on manual launch, a prompt for each new version and a yellow update hint in the footer. The active Google TV notifications module retains interval scheduling. See the [release notes](docs/RELEASE-1.15-test37.md).

## Google TV notifications 1.0.0 (optional Magisk module)

Separate [module release](google-tv-notifications/README.md) for compatible Philips Android 14 TVs. Includes [read-only diagnostics for stock TVs](google-tv-notifications/STOCK-TV.md). App versions and update channels are unchanged.

## 1.15-test36 (development preview)

Reordered lamp controls, preview locking and concurrent brightness requests, slider navigation, update diagnostics and JointSpace retries. See the [release notes](docs/RELEASE-1.15-test36.md).

## 1.15-test35 (development preview)

One-click light identification and brightness previews, stronger focus indicators, stable menu spacing and an Android TV 8 launcher adjustment. See the [release notes](docs/RELEASE-1.15-test35.md).

## 1.15-test34 (development preview)

Clearer first-run and native sync status, TV topology in both position pickers, on-demand light previews and German wording updates. See the [release notes](docs/RELEASE-1.15-test34.md).

## 1.15-test33 (development preview)

Clearer Ambilight Air status, a yellow focus border in the update menu and a visible installation help hint. See the [release notes](docs/RELEASE-1.15-test33.md).

## 1.15-test32 (development preview)

Scheduled update checks, optional beta releases and Android TV update notifications. See the [release notes](docs/RELEASE-1.15-test32.md).

## 1.15-test31 (development preview)

Manage installation permission from the update menu, see its current status, and hold OK for help. Includes 12 German translation revisions. See the [release notes](docs/RELEASE-1.15-test31.md).

## 1.15-test30 (development preview)

Updated native controls, Entertainment area selection and focus, and guidance for dynamic Hue scenes. See the [release notes](docs/RELEASE-1.15-test30.md).

## 1.15-test29 (development preview)

Native bridge and activity feedback, explicit area reload and subset guidance, revised slider labels and update permission handling. See the [changes and upgrade instructions](docs/RELEASE-1.15-test29.md).

## 1.15-test28 (development preview)

Prefer measured colours on QM161E, name new selected-light areas and supply a 16:9 banner on Android TV 8. See the [changes and upgrade instructions](docs/RELEASE-1.15-test28.md).

## 1.15-test27 (development preview)

JointSpace Direct Sync for older TVs, isolation of selected bulbs on stop, Bridge Pro guidance and prerelease updates. See the [changes and upgrade instructions](docs/RELEASE-1.15-test27.md).

## 1.15-test2 (development preview)

- Require HTTPS for Direct Sync and make HTTPS the default in the Bridge pairing dialog.
- Show TV pairing in Direct Sync and offer QR pairing when authorization is missing.
- Disable Light settings during Direct Sync and show network details on the main screen.
- Offer to open the Philips Air settings after wiping app settings, with localized reset instructions.
- Restore Direct Sync after standby or reboot and restore native Hue after reboot when its saved switch is on.
- Cover all added app text in Czech, English, German, French, Spanish and Polish.

See the [release notes and OLED909 test results](docs/RELEASE-1.15-test2.md).

## 1.14z (development preview)

See the [1.14z release notes](docs/RELEASE-1.14z.md) for local Air pairing, QR TV pairing, backup and the update checker.


## 1.14x (experimental)

See [release notes](docs/RELEASE-1.14x.md) and [Direct Sync setup](docs/DIRECT-SYNC.md).

## 1.13 — development, 2026-11-06

- Fixed PIN parsing for translated sentences with extra words after the app name; confirmed by the OLED808 tester.
- Added queued multi-Bridge mDNS resolution and a name/IP/identifier selector, retaining manual address entry.
- Added yellow Bridge identity, green pairing checks, red missing-authorization crosses and green On/red Off indicators.
- Added saved Bridge/TV authorization and Accessibility indicators, authenticated On/Off checkmarks and a separate native service status where available.
- Moved the original Philips wizard into Advanced options.
- Added a confirmed native/app configuration reset with recovery data and failure tests; Bridge-side authorizations are explicitly retained.
- Added authorization identity guidance, Android TV / Google TV-only branding and compatibility documentation. Titan OS and untested Bridge Pro support are excluded.
- Recorded OLED808 standby restore/wake resume as tester-confirmed behavior, not a universal guarantee.

## 1.12 — 2026-11-05

- Reordered setup: Find Bridge, Pair Hue Bridge, App pairing, Load compatible lights.
- Added explicit Bridge pairing success/OK and a yellow, bold physical-button prompt.
- Deferred TV PIN pairing until Save and start synchronization after Accessibility permission is granted; final success reports both pairing and save.
- Preserved per-Bridge editing drafts and showed a clear prerequisite message when pairing permission was not prepared.
- Removed the redundant Bridge connection control from the light screen; Back returns to setup.
- Extended discovery and Bridge-button waiting to 120 seconds with localized countdowns and protection against stale discovery results.
- All new controls and messages follow CZ/EN/DE/FR/ES system language; English fallback.
- Owner confirmed successful clean setup; nine focused tests pass.

## 1.11 — 2026-11-05

- Added rootless Hue Bridge setup directly in the app: fresh username/client key, native service handoff, light positions and brightness.
- Added a private recovery snapshot, rollback attempts and interrupted-save recovery.
- Explicit native service startup completes the setup; no original wizard is needed on the tested OLED909.
- Added CZ/EN/DE/FR/ES setup strings and retained the original wizard as an optional control.
- Requires Android API 26 or newer.
- Verified a clean-state prototype with red/blue light response; final APK saved two lamps and started the native service on the TV.

## 1.10 — November 4, 2026

- Add TV-local App pairing with Czech, English, German, French and Spanish instructions.
- Add an explicitly enabled Accessibility helper for the Philips PIN prompt, scoped to selected system packages and an active pairing request. Closing the native prompt cancels pairing, so authorization completes while it stays open.
- Pin the local TV certificate, reuse Digest authentication for the grant, and verify authenticated API access before saving new credentials. Keep existing credentials on failure.
- Verify native grant SUCCESS and authenticated power read HTTP 200 on the owner's OLED909. Root and computer-side provisioning are not used by the pairing flow.

## 1.9 — November 1, 2026

- Localize the launcher using the TV system language: Czech, English, German, French and Spanish. Other locales fall back to English.
- Localize the button that opens the native Philips wizard and the launcher-managed light-selection flow.
- Clarify the unverified status of Hue Bridge Pro compatibility. The native wizard and launcher workflow have only been tested with Hue Bridge V2.

## 1.8 — October 27, 2026

- Send headers and POST body in one socket write to avoid the observed Philips empty-command acknowledgement.
- Verify each command over a fresh TLS connection with a fresh Digest challenge.
- Deliver the native service intent independently of verification read success; bounded recovery permits two explicit state writes and two verification reads per write.
- Keep certificate pinning and fail on authentication, certificate and protocol errors.
- Tested real Off and On transitions, with On completing in 166 ms and native HueIsActive true.

## 1.7 — October 24, 2026

- Add private rotating diagnostics, correlated API stages, sanitized exceptions and read-only follow-up switch checks.
- Provide DUMP-protected export and an ADB collector that filters native service events.
- Clarify that the saved switch does not independently confirm lamp response.

## 1.6 — October 24, 2026

- Always connect the Android launcher to the TV API over `127.0.0.1`, including upgrades with obsolete saved LAN/VPN addresses.
- Provision local API routing independently of the computer-side address used for certificate discovery.
- Preserve the existing certificate pin by default and offer explicit certificate replacement during recovery.
- Document fresh TV API pairing after a wipe and the separate optional root-only native wizard runtime module.
- Keep the original signing identity, native On/Off persistence and light restoration behavior.


## 1.5 — October 21, 2026

- Persist native Hue On/Off using paired JointSPACE v6 `HueLamp/power` and verify with GET.
- Notify the installed Philips service after the saved setting changes.
- Use a single TLS connection with certificate pinning and HTTP Digest authentication.
- Keep large remote-friendly buttons, native position configuration and compatible color-light selection.
- Store credentials privately behind an ADB-permission-protected provisioning provider.

## Earlier development

Versions 1.3 and 1.4 established manual service control and the launcher interface. Service-only control did not reliably persist Off or re-enable synchronization when the saved switch was Off. These earlier APKs are not part of this initial GitHub release.

## Documentation update — October 23, 2026

Initial GitHub publication with English installation, build and technical notes. Documented the confirmed requirement that the TV's own Ambilight be On. The published APK remains the verified v1.5 binary.

The position control shows a TV diagram with ten selectable locations, matching the native zone order. Remote arrows select a location; OK confirms and Back cancels. Labels and guidance follow the TV language.

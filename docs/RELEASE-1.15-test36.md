# Ambilight + Hue 1.15-test36

Update from test35 via **Advanced settings → Check for updates** with **Include beta releases** enabled. Android version code 112.

- Direct and Native lamp setup now place Identify beside the lamp name. Hold OK on the bulb or sun for help. The first row marks both with ⓘ.
- Preview buttons dim until the previous light state has been restored or the attempt has ended. Overall brightness sends up to four requests concurrently to selected lights. The bridge and bulbs can still introduce timing differences.
- The brightness and smoothing sliders keep focus at their limits. Use Up or Down to leave them. More compact rows and inline values save vertical space.
- **Update diagnostics** shows the last scheduled check and result, notification permission and last real update notice submitted to Android. **Test notification** uses a separate notice. Google TV controls whether it appears in the panel. When a scheduled check finds an eligible update, the main menu also shows its version.
- Direct Sync can reconnect after a JointSpace stream interruption. It waits five seconds between attempts, up to 24 retries for a manually started session. Stop, native sync or confirmed Ambilight Off ends recovery. A prolonged outage can still require a manual restart.

Scheduled check history starts with this build. A manual update from test35 does not populate it.

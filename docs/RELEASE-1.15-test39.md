# Ambilight + Hue 1.15-test39

This prerelease includes the changes from the internal test38 build. You can update directly from test37. Open **Advanced settings → Check for updates**, enable **Include beta releases** and select **Check for updates**. Install over the existing app to keep your settings. Android version code 115.

> [!IMPORTANT]
> **Using root for Philips status checks? We strongly recommend turning off Magisk’s access notifications for Ambilight + Hue.** On our OLED909 with Magisk 31.1, the app checks that it still has root access about every five seconds during Direct Sync. Magisk can show a pop-up each time, even over a film or live TV.
>
> In **Magisk → SuperUser**, select the **Ambilight + Hue** app name (`local.tv.hue`). Switch off **Notifications** for this app only. Leave **Superuser access** and **Logging** enabled. This keeps the root checks working and leaves Google TV update notifications unchanged. If you use the app without root, you can skip this step.

## Light setup and updates

- The light name has more room in both editors. Long names shorten in the middle so the ID stays visible. The position button is narrower. Exit now lines up with Language and Advanced settings.
- **Preview overall brightness** switches the selected lights off for one second, shows white for one second using individual and overall brightness, then restores each light. Hold OK for help. The app batches requests in parallel, including restoration. Exact timing still depends on the Bridge and lights.
- The daily update option now explicitly refers to opening the app. In German it says **Beim App-Start einmal täglich nach Updates suchen**.

## Direct Sync

- Adjust smoothing separately for Air (0.55 s), measured (0.75 s), processed (0.70 s) and Music (0.20 s). Each slider runs from 0 to 2 s. Zero bypasses app smoothing. The marker shows the profile default. The former shared value migrates to the selected source unless it was the old default of 0.70 s.
- Under **Advanced settings → Direct sync colour source**, Music adapts smoothing to changes in the incoming colours. Use Air with the Philips Music style where available. The filter does not listen to audio. The colour sender targets 25 updates per second.
- Automatic JointSpace selection prefers measured if processed returns black while measured has colour. Explicit processed selection stays available with a warning.
- The app shows why it is waiting and which retry it is making. Direct Sync checks whether it still owns the Hue Entertainment area and can reconnect after a temporary loss. It backs off when another application owns the area. A manual stop cancels recovery.
- Air can keep running through a temporary JointSpace outage when the native service is known to be inactive and the stream is verified. If the panel is off and the TV reports that Ambilight has stopped, Direct Sync can wait for Ambilight to return. Native sync takes priority.

## Philips Native Mode and optional root access

- Native setup and startup recheck the selected Bridge. V2 keeps its usual path. Native Bridge Pro support requires confirmation from the compatible Philips service module. Without confirmation, use Direct Sync for Pro. The app checks the native module and Google TV notification module separately.
- If the native switch is off but the Philips service still reports activity, the next refresh after 15 seconds offers another stop request. Direct Sync stays blocked while the service reports activity.
- **Root features** is optional. Ordinary Direct Sync needs no root. The read-only Philips status helper is limited to the tested 65OLED909/12 firmware build 3000669. On that build it supports automatic Music detection and an already configured Air source without TV API pairing. The Bridge still needs pairing. If root access is revoked, the app can use existing TV pairing or stop safely.
- Hold OK on **Check root access** to see the Magisk instructions on the TV.

## Verification and limits

38 automated tests passed. OLED909 testing included a process restart, standby, TV restart, loss of JointSpace, Air and Bridge connectivity, native conflicts and root revocation. Network outages were simulated inside a diagnostic build using a real Bridge and two lights. Two ten-minute Kodi runs with Air kept one Hue session each. During a separate Kodi transition, measured reported black for about 12 seconds while packets continued. The cause of those black readings is still open. The retry button cannot guarantee that Philips will clear a stuck service flag.

OLED808 and POS901F testing is pending.

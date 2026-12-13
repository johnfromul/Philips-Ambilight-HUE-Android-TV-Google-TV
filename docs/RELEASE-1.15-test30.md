# Ambilight + Hue 1.15-test30

On test29, open **Advanced settings → Check for updates**, confirm the update and reopen the app. Android version code 106.

- The native menu enables Start when the native switch is off and the configured bridge is supported. Stop is available while a start is pending or sync is active. When the switch is off and Philips still reports activity, Stop shows that shutdown is in progress.
- Confirming the Bridge Pro warning in native bulb setup returns to the native menu. The Original Philips Assistant remains available for testing V2 discovery.
- Direct Sync displays the name of the Entertainment area actually used, including the original full area and areas created for a subset of lights.
- Switching areas in the light editor selects all members of the newly chosen area for editing. Save applies the selection. Reopening the editor preserves a saved subset and Load areas keeps keyboard or remote focus.
- If a selected light is playing a dynamic Hue scene, Direct Sync explains how to stop the scene or select a static colour in the Hue app before retrying. The check runs before streaming so that the app can restore supported light states after sync.

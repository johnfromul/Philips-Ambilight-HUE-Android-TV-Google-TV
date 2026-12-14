# Ambilight + Hue 1.15-test34

- On a fresh setup, the main menu focuses **Search and pair Hue Bridge** and enables **Start Direct Sync** and **Bulb settings** once a bridge is paired. Setup buttons show red crosses for incomplete steps. The **Info** line shows the next step or result, including the Ambilight Air setup confirmation.
- The main status shows the Philips native state while Native Mode is on. The native bridge setup marks **Load compatible Hue lights** until a native lamp configuration exists for that bridge.
- Both lamp editors use the detected Ambilight sides. On three-sided TVs the bottom position is disabled when the topology confirms that it is absent. Previously saved positions on unavailable sides need to be updated before saving. The picker offers all positions when the TV’s topology cannot be read and there is no previous reading.
- Choose **Preview** next to a light to identify it with a short white pulse or preview its selected brightness. **Preview overall brightness** uses the checked lights and their individual levels, with a mid-brightness white reference at 100% overall gain. Previews require idle sync and a light state that the app can snapshot and restore.
- Updated the German HTTPS trust prompt, backup menu and app identity label.

Enable **Include beta releases** to update through **Advanced settings → Check for updates**. Android version code 110.

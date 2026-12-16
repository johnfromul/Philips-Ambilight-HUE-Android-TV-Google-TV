#!/system/bin/sh
# Runs before Magisk mounts modules. No Android framework calls in this phase.
MODDIR=${0%/*}
. "$MODDIR/common.sh"
if ! compatible || ! hash_file "$MODDIR/system$OVERLAY_PATH" "$RRO_SHA"; then
    touch "$MODDIR/disable" "$MODDIR/skip_mount"
    mv "$MODDIR/system$OVERLAY_PATH" "$MODDIR/inactive.apk" 2>/dev/null
    echo 'Disabled before mount. Firmware or module files changed.' > "$MODDIR/status.txt"
fi

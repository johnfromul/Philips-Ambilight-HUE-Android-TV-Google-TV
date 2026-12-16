# Magisk sources this file after extracting the archive.
MODDIR=$MODPATH
. "$MODDIR/common.sh"
[ "$BOOTMODE" = true ] || abort 'Use the Magisk app on the running TV.'
compatible || abort 'This module requires the matching Philips Android 14 Customizer.'
customizer_is_stock || abort 'An updated or different Customizer is active.'
pm path --user 0 com.google.android.apps.tv.launcherx | grep -q '^package:' ||
    abort 'Google TV Launcher is missing for user 0.'
if [ -e "$OVERLAY_PATH" ] || pm path --user 0 "$RRO" | grep -q '^package:'; then
    abort 'Remove the previous overlay and reboot before installing.'
fi
[ "$(provider_digest)" = "$STOCK_SHA" ] || abort 'Active TV configuration differs or cannot be read.'
ui_print '- Adding local.tv.hue to the Philips notification list for user 0.'
ui_print '- The launcher may also match other packages starting with local.tv.hue.'
assemble_overlay || abort 'Could not verify the reconstructed overlay.'
mkdir -p "$MODDIR/system/product/overlay" &&
    mv "$MODDIR/staged.apk" "$MODDIR/system$OVERLAY_PATH" ||
    abort 'Could not stage the overlay.'
rm -f "$MODDIR/stock.tmp" "$MODDIR/edited.tmp" "$MODDIR/before.bin" "$MODDIR/after.bin"
set_perm_recursive "$MODDIR/system" 0 0 0755 0644
set_perm "$MODDIR/post-fs-data.sh" 0 0 0755
set_perm "$MODDIR/service.sh" 0 0 0755
set_perm "$MODDIR/action.sh" 0 0 0755
ui_print '- Restart, check status with the Action button, then restart again.'
ui_print '- The TV will never be rebooted automatically by this module.'

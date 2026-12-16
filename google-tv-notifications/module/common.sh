#!/system/bin/sh
# Shared by the Magisk app installer and boot scripts.
CUSTOMIZER=org.droidtv.leanbackcustomizer
OEM_APK=/product/app/leanbackcustomizer/leanbackcustomizer.apk
RRO=dev.johnfromul.ambilight.notifications.overlay
OVERLAY_PATH=/product/overlay/AmbilightHueNotifications.apk
PROVIDER=content://tvlauncher.config/configuration
. "$MODDIR/payload.sh"

hash_file() {
    [ -f "$1" ] && [ "$(sha256sum "$1" | cut -d ' ' -f 1)" = "$2" ]
}

compatible() {
    [ "$(getprop ro.build.version.sdk)" = 34 ] &&
    [ "$(getprop ro.odm.tpv.product.id)" = TPM231WW_R ] &&
    hash_file "$OEM_APK" "$OEM_SHA"
}

provider_digest() {
    timeout 10 content read --uri "$PROVIDER" --user 0 2>/dev/null | sha256sum | cut -d ' ' -f 1
}

customizer_is_stock() {
    [ "$(pm path --user 0 "$CUSTOMIZER")" = "package:$OEM_APK" ]
}

# Use byte ranges because the original raw file has no final newline.
assemble_overlay() {
    unzip -p "$OEM_APK" res/raw/configuration.xml > "$MODDIR/stock.tmp" &&
    hash_file "$MODDIR/stock.tmp" "$STOCK_SHA" &&
    {
        head -c "$OFFSET" "$MODDIR/stock.tmp" &&
        printf '%s\n' '            <app package_name="local.tv.hue"/>' &&
        tail -c "+$((OFFSET + 1))" "$MODDIR/stock.tmp"
    } > "$MODDIR/edited.tmp" &&
    hash_file "$MODDIR/edited.tmp" "$EDITED_SHA" &&
    cat "$MODDIR/before.bin" "$MODDIR/edited.tmp" "$MODDIR/after.bin" > "$MODDIR/staged.apk" &&
    hash_file "$MODDIR/staged.apk" "$RRO_SHA"
}

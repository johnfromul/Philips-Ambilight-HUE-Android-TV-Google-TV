#!/system/bin/sh
MODDIR=${0%/*}
. "$MODDIR/common.sh"
exec > "$MODDIR/status.txt" 2>&1

fail() {
    echo "$1"
    exit 1
}

# One bounded check per boot. Never restart the launcher or TV.
tries=0
while [ "$(getprop sys.boot_completed)" != 1 ]; do
    [ "$tries" -lt 120 ] || fail 'Boot did not complete in four minutes.'
    sleep 2
    tries=$((tries + 1))
done
[ ! -e "$MODDIR/disable" ] && [ ! -e "$MODDIR/remove" ] || exit 0
compatible && hash_file "$OVERLAY_PATH" "$RRO_SHA" || fail 'Overlay missing or incompatible.'

registered() {
    case "$(pm path --user 0 "$RRO")" in
        "package:$OVERLAY_PATH"|"package:/system$OVERLAY_PATH") return 0 ;;
        *) return 1 ;;
    esac
}

wait_for_digest() {
    tries=0
    while [ "$tries" -lt 6 ]; do
        [ "$(provider_digest)" = "$1" ] && return 0
        sleep 2
        tries=$((tries + 1))
    done
    return 1
}

disable_overlay() {
    cmd overlay disable --user 0 "$RRO"
    touch "$MODDIR/disable"
    fail "$1 Remove the module and reboot."
}
tries=0
until registered && customizer_is_stock; do
    if [ "$tries" -ge 10 ]; then
        registered || fail 'Android did not register the module overlay.'
        disable_overlay 'Customizer has changed or is unavailable.'
    fi
    sleep 2
    tries=$((tries + 1))
done
if cmd overlay list --user 0 "$CUSTOMIZER" | grep -Fxq "[x] $RRO"; then
    wait_for_digest "$EDITED_SHA" || disable_overlay 'Unexpected configuration while active.'
    echo 'Active. Check the Google TV panel with Test notification.'
    exit 0
fi
wait_for_digest "$STOCK_SHA" || disable_overlay 'Unexpected configuration before activation.'
[ ! -e "$MODDIR/disable" ] && [ ! -e "$MODDIR/remove" ] || exit 0
cmd overlay enable --user 0 "$RRO" || disable_overlay 'Android rejected activation.'
wait_for_digest "$EDITED_SHA" || disable_overlay 'Activation could not be verified.'
echo 'Enabled and verified. Restart once more to refresh Google TV.'

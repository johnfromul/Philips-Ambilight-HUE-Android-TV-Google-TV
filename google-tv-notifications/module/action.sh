#!/system/bin/sh
MODDIR=${0%/*}
if [ -s "$MODDIR/status.txt" ]; then
    cat "$MODDIR/status.txt"
else
    echo 'Waiting for startup. Check again after the TV finishes booting.'
fi

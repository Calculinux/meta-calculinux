#!/bin/sh
# The systemd-networkd link file names the interface wlan0 when it is
# created. If the previous wlan0 still existed at that moment the rename
# was rejected and the new device came up as wlan1; retry once the stale
# name is free. Only ever touches wl* names.
for path in /sys/class/net/wl*; do
    [ -e "$path" ] || continue
    name=${path##*/}
    [ "$name" = "wlan0" ] && continue

    # A stale wlan0 can still be present when the new device appears; give
    # udev a moment to remove it instead of skipping the rename forever.
    n=0
    while [ -e /sys/class/net/wlan0 ] && [ "$n" -lt 50 ]; do
        sleep 0.1
        n=$((n + 1))
    done
    [ -e /sys/class/net/wlan0 ] && continue

    ip link set "$name" down 2>/dev/null || continue
    ip link set "$name" name wlan0 2>/dev/null || continue
    ip link set wlan0 up 2>/dev/null || true
done
exit 0

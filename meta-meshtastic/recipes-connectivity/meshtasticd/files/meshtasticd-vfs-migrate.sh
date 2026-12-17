#!/bin/sh
# Migrate legacy Portduino VFS state into meshtasticd's new state directory.
#
# The old unit ran with WorkingDirectory=/root, but Calculinux has no /root
# (root's home is /home/root), so the old unit failed with CHDIR before it
# could create any state. A manually started daemon could still have left a
# default VFS (~/.portduino/default) under /root or /home/root. Copy that
# once, only when the new state dir does not already have prefs, and never
# overwrite files already present in the destination.

set -e

dst=/var/lib/meshtasticd

if [ -d "$dst/prefs" ]; then
    exit 0
fi

for src in /root/.portduino/default /home/root/.portduino/default; do
    if [ -d "$src/prefs" ]; then
        mkdir -p "$dst"
        cp -an "$src/." "$dst/"
        break
    fi
done

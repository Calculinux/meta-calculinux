#!/bin/sh
# Migrate legacy Portduino VFS state into meshtasticd's new state directory.
#
# The old unit ran with WorkingDirectory=/root, but Calculinux has no /root
# (root's home is /home/root), so the old unit failed with CHDIR before it
# could create any state. A manually started daemon could still have left a
# default VFS (~/.portduino/default) under /root or /home/root. Copy that
# once, only when the new state dir does not already have prefs, and never
# overwrite files already present in the destination.
#
# Stage the copy outside the destination first so an interrupted/failed copy
# can never publish a partial prefs directory and make later runs skip the
# migration.

set -eu

dst=/var/lib/meshtasticd
stage=""

cleanup() {
    if [ -n "$stage" ]; then
        rm -rf "$stage"
    fi
}
trap cleanup EXIT

if [ -d "$dst/prefs" ]; then
    exit 0
fi

for src in /root/.portduino/default /home/root/.portduino/default; do
    if [ -d "$src/prefs" ]; then
        stage=$(mktemp -d "${dst}.migrate.XXXXXX")
        cp -a "$src/." "$stage/"

        if [ ! -d "$dst" ] || [ -z "$(ls -A "$dst")" ]; then
            # Destination is absent/empty: publish the complete tree atomically.
            rmdir "$dst" 2>/dev/null || true
            mv "$stage" "$dst"
            stage=""
        else
            # Destination has other entries: publish prefs atomically, then
            # bring over any remaining staged entries without overwriting.
            mv "$stage/prefs" "$dst/prefs"
            cp -an "$stage/." "$dst/" || true
            rm -rf "$stage"
            stage=""
        fi
        exit 0
    fi
done

exit 0

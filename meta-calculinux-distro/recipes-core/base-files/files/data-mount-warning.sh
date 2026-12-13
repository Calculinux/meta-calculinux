#!/bin/sh
# The data partition carries the writable overlay. If it did not mount, the
# system is on the read-only image and user data is unavailable; say so at
# login instead of leaving only an early dmesg line.
if [ -t 1 ] && ! findmnt -n /data >/dev/null 2>&1; then
    printf '\n\033[1;31m*** /data is not mounted ***\033[0m\n'
    printf 'The writable overlay and your data are unavailable; this system is\n'
    printf 'running from the read-only image. Check the SD card / OVERLAY_DATA\n'
    printf 'partition, then reboot.\n\n'
fi

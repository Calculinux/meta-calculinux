SUMMARY = "Write the system clock back to the RTC"
DESCRIPTION = "The kernel reads the DS3231 at boot but nothing wrote it back: \
busybox and initscripts used to provide that, and neither ships any more. \
This unit saves the clock at shutdown and periodically while running, so the \
RTC holds the time the device last knew rather than drifting from whenever it \
was last set."
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COREBASE}/meta/files/common-licenses/GPL-2.0-only;md5=801f80980d171dd6425610833a22dbe6"

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI = " \
    file://hwclock-save.service \
    file://hwclock-save.timer \
"

S = "${UNPACKDIR}"

inherit systemd

SYSTEMD_SERVICE:${PN} = "hwclock-save.service hwclock-save.timer"
SYSTEMD_AUTO_ENABLE = "enable"

RDEPENDS:${PN} += "util-linux-hwclock"

do_install() {
    install -D -m 0644 ${S}/hwclock-save.service ${D}${systemd_system_unitdir}/hwclock-save.service
    install -D -m 0644 ${S}/hwclock-save.timer ${D}${systemd_system_unitdir}/hwclock-save.timer
}

FILES:${PN} = " \
    ${systemd_system_unitdir}/hwclock-save.service \
    ${systemd_system_unitdir}/hwclock-save.timer \
"

PACKAGE_ARCH = "${MACHINE_ARCH}"

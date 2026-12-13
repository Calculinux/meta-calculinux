SUMMARY = "Keep the single USB WiFi interface named wlan0"
DESCRIPTION = "Names USB WiFi interfaces wlan0 at creation and retries when \
the previous wlan0 was still present, so scripts and documentation that \
assume wlan0 keep working across unplug/replug."

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI = " \
    file://98-wifi.link \
    file://wifi-naming.sh \
    file://wifi-naming.service \
    file://99-wifi-naming.rules \
"

S = "${UNPACKDIR}"

inherit systemd

SYSTEMD_SERVICE:${PN} = "wifi-naming.service"
SYSTEMD_AUTO_ENABLE = "enable"

do_install() {
    install -d ${D}${nonarch_libdir}/systemd/network
    install -m 0644 ${UNPACKDIR}/98-wifi.link ${D}${nonarch_libdir}/systemd/network/

    install -d ${D}${nonarch_libdir}/udev/rules.d
    install -m 0644 ${UNPACKDIR}/99-wifi-naming.rules ${D}${nonarch_libdir}/udev/rules.d/

    install -d ${D}${libexecdir}/wifi-naming
    install -m 0755 ${UNPACKDIR}/wifi-naming.sh ${D}${libexecdir}/wifi-naming/

    install -d ${D}${systemd_system_unitdir}
    install -m 0644 ${UNPACKDIR}/wifi-naming.service ${D}${systemd_system_unitdir}/
}

FILES:${PN} = " \
    ${nonarch_libdir}/systemd/network/98-wifi.link \
    ${nonarch_libdir}/udev/rules.d/99-wifi-naming.rules \
    ${libexecdir}/wifi-naming \
    ${systemd_system_unitdir}/wifi-naming.service \
"

RDEPENDS:${PN} = "iproute2 util-linux"

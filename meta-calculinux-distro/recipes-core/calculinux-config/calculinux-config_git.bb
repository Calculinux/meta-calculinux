SUMMARY = "Ncurses system configuration utility for Calculinux"
DESCRIPTION = "Small-screen TUI for enabling overlays, LEDs, USB gadget, \
console fonts, hostname/users/timezone, switching the package and update \
feeds, and launching uwific/cup. Designed for PicoCalc 320x320 displays."
HOMEPAGE = "https://github.com/Calculinux/calculinux-config"
SECTION = "console/utils"

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=0c1ca00017fe02adea99b8b709ff179b"

SRC_URI = "git://github.com/Calculinux/calculinux-config.git;protocol=https;branch=main"
SRCREV = "608723033b2c3dd649200cd2eb693eda76d979b8"
PV = "1.0+git${SRCPV}"

S = "${WORKDIR}/git"

inherit pkgconfig systemd

DEPENDS = "ncurses"

EXTRA_OEMAKE = "\
    CC='${CC}' \
    PREFIX=${prefix} \
    SYSTEMD_DIR=${systemd_system_unitdir} \
"

do_compile() {
    ncurses_cflags="$(${STAGING_BINDIR_NATIVE}/pkg-config --cflags ncurses)"
    ncurses_libs="$(${STAGING_BINDIR_NATIVE}/pkg-config --libs ncurses)"
    oe_runmake \
        CFLAGS="${CFLAGS} $ncurses_cflags" \
        LIBS="${LDFLAGS} $ncurses_libs"
}

do_install() {
    oe_runmake install DESTDIR=${D} PREFIX=${prefix}
}

SYSTEMD_SERVICE:${PN} = "calculinux-leds.service"
SYSTEMD_AUTO_ENABLE = "enable"

RDEPENDS:${PN} = "ncurses systemd shadow tzdata"

CONFFILES:${PN} = "${sysconfdir}/default/leds"

FILES:${PN} += "\
    ${bindir}/pico-config \
    ${bindir}/calculinux-config \
    ${bindir}/ccfg \
    ${sbindir}/calculinux-leds \
    ${sysconfdir}/default/leds \
    ${systemd_system_unitdir}/calculinux-leds.service \
"

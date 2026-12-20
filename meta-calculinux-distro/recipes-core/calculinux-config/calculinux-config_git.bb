SUMMARY = "Ncurses system configuration utility for Calculinux"
DESCRIPTION = "Small-screen TUI for enabling overlays, LEDs, USB gadget, \
external SD card clock, console fonts, hostname/users/timezone, switching \
the package and update feeds, and launching uwific/cup. Designed for \
PicoCalc 320x320 displays."
HOMEPAGE = "https://github.com/Calculinux/calculinux-config"
SECTION = "console/utils"

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=0c1ca00017fe02adea99b8b709ff179b"

SRC_URI = "git://github.com/Calculinux/calculinux-config.git;protocol=https;branch=main"
SRCREV = "76fd5d0a04c3bf1f3801f509f44ccf7a411fc6e2"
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

SYSTEMD_SERVICE:${PN} = "calculinux-leds.service calculinux-sdclock.service"
SYSTEMD_AUTO_ENABLE = "enable"

RDEPENDS:${PN} = "ncurses systemd shadow tzdata"

CONFFILES:${PN} = "${sysconfdir}/default/leds ${sysconfdir}/default/sdcard"

FILES:${PN} += "\
    ${bindir}/pico-config \
    ${bindir}/calculinux-config \
    ${bindir}/ccfg \
    ${sbindir}/calculinux-leds \
    ${sbindir}/calculinux-sdclock \
    ${sysconfdir}/default/leds \
    ${sysconfdir}/default/sdcard \
    ${systemd_system_unitdir}/calculinux-leds.service \
    ${systemd_system_unitdir}/calculinux-sdclock.service \
    ${nonarch_base_libdir}/udev/rules.d/99-calculinux-sdclock.rules \
"

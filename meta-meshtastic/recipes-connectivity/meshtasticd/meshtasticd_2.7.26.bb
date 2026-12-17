SUMMARY = "Meshtastic native daemon built with PlatformIO"
DESCRIPTION = "Meshtasticd provides a Linux-native gateway and service wrapper for Meshtastic nodes, built from the upstream Meshtastic firmware Portduino environment."
HOMEPAGE = "https://meshtastic.org/docs/software/linux-native/"
# Firmware is GPL-3.0-only; the platform-native package (fetched for seeding)
# is Apache-2.0. Only the firmware LICENSE is checksummed: walnascar's
# license.bbclass ignores LIC_FILES_CHKSUM parameters beyond
# md5/beginline/endline and keys entries by basename, so the old recipe's
# second "file://LICENSE;subdir=platform-native" entry resolved against the
# firmware LICENSE too — it only passed because it carried the firmware's
# md5, and with the correct (Apache) md5 it now fails QA. The generic
# Apache-2.0 text ships from COMMON_LICENSE_DIR via the LICENSE field.
LICENSE = "GPL-3.0-only & Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=8f0e2cd40e05189ec81232da84bd6e1a"

PV = "2.7.26"

SRCREV_FORMAT = "meshtastic_platform"
# v2.7.26.54e0d8d tag on the firmware master branch (latest non-alpha release).
SRCREV_meshtastic = "54e0d8d0ab2ff56b3a9ce967e53f79e49af560fb"
# Commit pinned by upstream in variants/native/portduino.ini (platform-native v1.2.1).
SRCREV_platform = "61067ac3774e4fe27aa9762c72cebea507f116c8"

SRC_URI = " \
    git://github.com/meshtastic/firmware.git;branch=master;protocol=https;submodules=1;name=meshtastic \
    git://github.com/meshtastic/platform-native.git;branch=develop;protocol=https;destsuffix=platform-native;name=platform \
    file://004-platformio-link-group.patch \
    file://meshtasticd.service \
    file://meshtasticd-vfs-migrate.sh \
    file://meshtasticd.avahi.xml \
    file://available.d/lora-lyra-picocalc-waveshare-sx1262.yaml \
"

S = "${WORKDIR}/git"

inherit python3native systemd pkgconfig

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SYSTEMD_SERVICE:${PN} = "meshtasticd.service"
# Feed/opkg package — do not enable on install; user starts when hardware is present.
SYSTEMD_AUTO_ENABLE:${PN} = "disable"

# Skip QA checks to ignore TMPDIR references in binaries from PlatformIO builds
INSANE_SKIP:${PN} += "buildpaths"
INSANE_SKIP:${PN}-dbg += "buildpaths"

PACKAGECONFIG ??= ""
PACKAGECONFIG[avahi] = "",,"avahi"
# No 'web' option: the upstream web interface needs libulfius/liborcania/
# libyder, which no enabled layer provides; the code's __has_include(<ulfius.h>)
# guard is never satisfied, so it never compiles in this stack.

DEPENDS += " \
    argp-standalone \
    bluez5 \
    i2c-tools \
    libgpiod \
    libusb1 \
    libuv \
    openssl-native \
    python3-native \
    python3-platformio-native \
    pkgconfig-native \
    yaml-cpp \
    zlib \
"

RDEPENDS:${PN} += " \
    bluez5 \
    i2c-tools \
    libgpiod \
    libusb1 \
    libuv \
    yaml-cpp \
    zlib \
"

# Remove unsupported compiler flags for platformio builds (GCC < 8)
CFLAGS:remove = "-fcanon-prefix-map"
CXXFLAGS:remove = "-fcanon-prefix-map"

# PlatformIO downloads packages dynamically; allow controlled network usage
# until all packages are mirrored explicitly.
do_compile[network] = "1"

do_configure[noexec] = "1"

do_compile() {
    export HOME="${WORKDIR}/home"
    install -d ${WORKDIR}/home ${WORKDIR}/.platformio_cache ${WORKDIR}/.platformio_platforms ${WORKDIR}/.platformio_packages ${WORKDIR}/.platformio_home

    export PLATFORMIO_CORE_DIR="${WORKDIR}/.platformio_core"
    export PLATFORMIO_HOME_DIR="${WORKDIR}/.platformio_home"
    export PLATFORMIO_CACHE_DIR="${WORKDIR}/.platformio_cache"
    export PLATFORMIO_BUILD_CACHE_DIR="${WORKDIR}/.platformio_cache/build"
    export PLATFORMIO_PLATFORMS_DIR="${WORKDIR}/.platformio_platforms"
    export PLATFORMIO_PACKAGES_DIR="${WORKDIR}/.platformio_packages"
    export PLATFORMIO_SETTING_ENABLE_TELEMETRY="no"
    export PLATFORMIO_DISABLE_PROGRESSBAR=1

    # Pre-seed the platform-native package so PlatformIO does not re-download
    # the zip URL pinned in variants/native/portduino.ini. PlatformIO only
    # accepts the checkout when a .piopm descriptor matching the requested
    # spec URI is present; the "name" in platform.json ("native") decides the
    # directory name, not the repository name.
    rm -rf ${PLATFORMIO_PLATFORMS_DIR}/native
    install -d ${PLATFORMIO_PLATFORMS_DIR}/native
    cp -a ${WORKDIR}/sources-unpack/platform-native/. ${PLATFORMIO_PLATFORMS_DIR}/native/
    cat > ${PLATFORMIO_PLATFORMS_DIR}/native/.piopm <<EOF
{"type": "platform", "name": "native", "version": "1.2.1", "spec": {"owner": null, "id": null, "name": "platform-native", "requirements": null, "uri": "https://github.com/meshtastic/platform-native/archive/${SRCREV_platform}.zip"}}
EOF

    export TARGET_CC="${CC}"
    export TARGET_CXX="${CXX}"
    export TARGET_AR="${AR}"
    export TARGET_AS="${AS}"
    export TARGET_LD="${LD}"
    export TARGET_RANLIB="${RANLIB}"
    export TARGET_OBJCOPY="${OBJCOPY}"

    # Add --sysroot to ensure target headers/libs are used, not host system
    export TARGET_CFLAGS="${CFLAGS} --sysroot=${STAGING_DIR_TARGET}"
    export TARGET_CXXFLAGS="${CXXFLAGS} -std=c++17 --sysroot=${STAGING_DIR_TARGET}"
    export TARGET_LDFLAGS="${LDFLAGS} --sysroot=${STAGING_DIR_TARGET}"

    export PLATFORMIO_BUILD_FLAGS="-std=c++17 ${TARGET_LDFLAGS} -largp -lusb-1.0 -luv"
    export PLATFORMIO_CFLAGS="${TARGET_CFLAGS} -I${STAGING_INCDIR}"
    export PLATFORMIO_CXXFLAGS="${TARGET_CXXFLAGS} -I${STAGING_INCDIR}"
    export PLATFORMIO_LDFLAGS="${TARGET_LDFLAGS} -L${STAGING_LIBDIR}"

    export PKG_CONFIG="${STAGING_BINDIR_NATIVE}/pkg-config"
    export PKG_CONFIG_SYSROOT_DIR="${STAGING_DIR_TARGET}"
    export PKG_CONFIG_LIBDIR="${STAGING_LIBDIR}/pkgconfig:${STAGING_DIR_TARGET}/usr/lib/pkgconfig"
    export PKG_CONFIG_PATH="${PKG_CONFIG_LIBDIR}"

    # Upstream's [env:buildroot] (variants/native/portduino-buildroot) uses the
    # TARGET_* toolchain variables above; this replaces our old patch that
    # flipped the native environment's board to buildroot.
    ${PYTHON} -m platformio run --environment buildroot --project-dir ${S}
}

do_install() {
    install -d ${D}${sbindir}
    install -m 0755 ${S}/.pio/build/buildroot/meshtasticd ${D}${sbindir}/meshtasticd

    install -d ${D}${sysconfdir}/meshtasticd/config.d
    install -d ${D}${sysconfdir}/meshtasticd/available.d
    install -m 0644 ${S}/bin/config-dist.yaml ${D}${sysconfdir}/meshtasticd/config.yaml
    cp -r ${S}/bin/config.d/* ${D}${sysconfdir}/meshtasticd/available.d/ 2>/dev/null || true
    find ${D}${sysconfdir}/meshtasticd/available.d -type f -exec chmod 0644 {} \;
    install -m 0644 ${WORKDIR}/sources-unpack/available.d/lora-lyra-picocalc-waveshare-sx1262.yaml ${D}${sysconfdir}/meshtasticd/available.d/

    install -d ${D}${systemd_system_unitdir}
    install -m 0644 ${WORKDIR}/sources-unpack/meshtasticd.service ${D}${systemd_system_unitdir}/

    install -d ${D}${libexecdir}
    install -m 0755 ${WORKDIR}/sources-unpack/meshtasticd-vfs-migrate.sh ${D}${libexecdir}/meshtasticd-vfs-migrate

    if ${@bb.utils.contains('PACKAGECONFIG', 'avahi', 'true', 'false', d)}; then
        install -d ${D}${sysconfdir}/avahi/services
        install -m 0644 ${WORKDIR}/sources-unpack/meshtasticd.avahi.xml ${D}${sysconfdir}/avahi/services/meshtasticd.service
    fi
}

FILES:${PN} += " \
    ${sysconfdir}/meshtasticd \
    ${systemd_system_unitdir}/meshtasticd.service \
    ${libexecdir}/meshtasticd-vfs-migrate \
"

FILES:${PN}-dbg += "${sbindir}/.debug/meshtasticd"

CONFFILES:${PN} = "${sysconfdir}/meshtasticd/config.yaml"

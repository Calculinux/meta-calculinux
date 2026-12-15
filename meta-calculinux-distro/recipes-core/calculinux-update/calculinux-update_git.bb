SUMMARY = "CLI frontend for Calculinux RAUC update bundles"
HOMEPAGE = "https://github.com/Calculinux/calculinux-update"
DESCRIPTION = "Typer-based helper that lists Calculinux RAUC bundles from the mirror, \ 
validates checksums, and launches installs via rauc."

LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=1ebbd3e34237af26da5dc08a4e440464"

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI = "git://github.com/Calculinux/calculinux-update.git;nobranch=1;protocol=https \
           file://align-update-config.py \
          "
SRCREV = "f5fe86307c2fe754fa6718268018d923d69f0dfb"

# The +git${SRCPV} component is a hash, not an ordered version: under opkg's
# Debian-style comparison a newer pin can sort below an older one. PE keeps
# every packaged release ahead of the pre-epoch builds in the field; keep the
# effective version monotonically increasing when the pin changes (PE, PR, or
# the version base - which should track pyproject.toml).
PE = "1"

S = "${WORKDIR}/git"

# Use SRCPV for automatic git-based versioning (format: <base>+git<revision>)
# Keep in sync with the version in the repository's pyproject.toml.
PV = "0.9.5+git${SRCPV}"

inherit python3-dir python3native systemd

RDEPENDS:${PN} += " \
    python3-core \
    python3-difflib \
    python3-httpx \
    python3-mmap \
    python3-rich \
    python3-tomllib \
    python3-typer \
    python3-typing-extensions \
    rauc \
    squashfs-tools \
"

FILES:${PN} += "${PYTHON_SITEPACKAGES_DIR} ${libdir}/calculinux-update ${sysconfdir}/calculinux-update ${sysconfdir}/profile.d/cup-pending.sh ${localstatedir}/cache/calculinux-update ${localstatedir}/lib/calculinux-update ${mandir}/man1 ${systemd_system_unitdir}"

# The retired cup-reconcile.timer is not packaged: work left waiting for
# the network is surfaced via the login notice instead of retried.
SYSTEMD_SERVICE:${PN} = "cup-postreboot.service"
SYSTEMD_AUTO_ENABLE:${PN} = "enable"

# Compile Python modules to bytecode for faster startup
PACKAGE_PREPROCESS_FUNCS += "compile_python_modules"

install_python_package() {
    install -d ${D}${PYTHON_SITEPACKAGES_DIR}
    cp -r ${S}/src/calculinux_update ${D}${PYTHON_SITEPACKAGES_DIR}/
}

compile_python_modules() {
    # Compile Python modules to optimized bytecode (.pyc) for faster startup
    # Using optimization level 2 (-OO) removes docstrings and assertions
    ${STAGING_BINDIR_NATIVE}/python3-native/python3 -OO -m compileall -f -q ${D}${PYTHON_SITEPACKAGES_DIR}/calculinux_update
}

install_entrypoint() {
    install -d ${D}${bindir}
    install -d ${D}${libdir}/calculinux-update
    install -m 0755 ${S}/scripts/cup ${D}${bindir}/cup
    install -m 0755 ${S}/scripts/cup-hook ${D}${libdir}/calculinux-update/cup-hook
    install -m 0755 ${S}/scripts/cup-postreboot ${D}${libdir}/calculinux-update/cup-postreboot
}

install_default_config() {
    install -d ${D}${sysconfdir}/calculinux-update
    install -m 0644 ${S}/config/calculinux-update.toml ${D}${sysconfdir}/calculinux-update/calculinux-update.toml
}

# The upstream config is a template: luckfox-lyra, walnascar, Release enabled.
# An image built for another machine, codename or feed must not ship that, or
# cup looks for bundles that do not exist - and on a continuous image the
# package feed and the bundle channel would disagree out of the box (which the
# pico-config Feeds menu then reports as a mismatch).
align_update_config() {
    channel=""
    case "${CALCULINUX_FEED_SUBFOLDER}" in
        release)    channel="release" ;;
        continuous) channel="continuous" ;;
        testing)    channel="pr" ;;
    esac
    ${STAGING_BINDIR_NATIVE}/python3-native/python3 \
        ${UNPACKDIR}/align-update-config.py \
        ${D}${sysconfdir}/calculinux-update/calculinux-update.toml \
        "${DISTRO_CODENAME}" "${channel}" "${MACHINE}" "${PACKAGE_FEED_URIS}"
}

install_state_dirs() {
    install -d ${D}${localstatedir}/cache/calculinux-update/prefetch
    install -d ${D}${localstatedir}/lib/calculinux-update
}

install_man_page() {
    install -d ${D}${mandir}/man1
    install -m 0644 ${S}/man/cup.1 ${D}${mandir}/man1/cup.1
}

install_service() {
    install -d ${D}${systemd_system_unitdir}
    install -m 0644 ${S}/systemd/cup-postreboot.service ${D}${systemd_system_unitdir}/cup-postreboot.service
}

# Login message while reinstalls wait for the network
install_login_notice() {
    install -d ${D}${sysconfdir}/profile.d
    install -m 0644 ${S}/profile.d/cup-pending.sh ${D}${sysconfdir}/profile.d/cup-pending.sh
}

do_install() {
    install_python_package
    install_entrypoint
    install_default_config
    align_update_config
    install_state_dirs
    install_man_page
    install_service
    install_login_notice
}

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI:append := " \
                    file://fstab \
                    file://locale.sh \
                    file://data-mount-warning.sh \
                  "
                  
do_install:append() {
    # Create standard FHS directories that are missing from base-files
    # These are needed for overlayfs mounts in the preinit script
    install -d ${D}/opt
    install -d ${D}${ROOT_HOME}
    install -d ${D}/mnt
    
    install -d ${D}${sysconfdir}/profile.d
    install -m 0644 ${WORKDIR}/sources/locale.sh ${D}${sysconfdir}/profile.d/locale.sh
    # Warn at login when the writable overlay did not mount; otherwise the
    # only clue is an early dmesg line.
    install -m 0644 ${WORKDIR}/sources/data-mount-warning.sh \
        ${D}${sysconfdir}/profile.d/data-mount-warning.sh

    install -d ${D}${sysconfdir}

    codename="${DISTRO_CODENAME}"
    [ -n "${codename}" ] || codename="unknown"

    cat <<EOF > ${D}${sysconfdir}/issue
${DISTRO_NAME}
====================
Version : ${DISTRO_VERSION}
Codename: ${codename}
Machine : ${MACHINE}

Docs
  https://calculinux.org/
Issues
  github.com/Calculinux
  /meta-calculinux/issues
EOF

    cat <<EOF > ${D}${sysconfdir}/issue.net
${DISTRO_NAME}
====================
Version : ${DISTRO_VERSION}
Codename: ${codename}
Machine : ${MACHINE}

Docs
  https://calculinux.org/
Issues
  github.com/Calculinux
  /meta-calculinux/issues
EOF

    cat <<EOF > ${D}${sysconfdir}/motd
Welcome to ${DISTRO_NAME} ${DISTRO_VERSION}

System
  Codename: ${codename}
  Machine : ${MACHINE}

Help
  Docs   : https://calculinux.org/
  Issues : github.com/Calculinux
           /meta-calculinux/issues
  Feeds  : https://opkg.calculinux.org/

Quick Commands
  uwific
  opkg update
  opkg list
  opkg list-installed
  cat /etc/os-release
EOF
}

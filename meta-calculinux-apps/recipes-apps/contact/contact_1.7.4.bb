SUMMARY = "Terminal console UI for Meshtastic"
DESCRIPTION = "Contact is a curses-based console UI for Meshtastic devices \
providing mesh chat, node list, traceroute, device/module configuration, \
backup/restore, raw packet log and remote administration."
HOMEPAGE = "https://github.com/pdxlocations/contact"

LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=1ebbd3e34237af26da5dc08a4e440464"

# Fix a recursion in i18n translation loading that re-parses the
# localisation file hundreds of times and costs ~5 s of startup on the A7.
SRC_URI += "file://0001-i18n-prevent-recursive-translation-load.patch"
SRC_URI[sha256sum] = "275abd83c7aae13111dc54a68be5027848f81e600440acacb519362b3ebbbad1"

PYPI_PACKAGE = "contact"

inherit pypi python_poetry_core

# Set after inherit: pypi.bbclass assigns SECTION = "devel/python"
SECTION = "console/network"

# Contact speaks the meshtastic Python API directly (meshtastic>=2.7.5,<3.0.0,
# satisfied by our 2.7.11 package) and uses the curses + sqlite3 stdlib
# modules, which are split into separate packages in this distro.
RDEPENDS:${PN} += " \
    meshtastic-cli \
    python3-curses \
    python3-sqlite3 \
"

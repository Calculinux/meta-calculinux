SUMMARY = "Meshtastic Python CLI tool"
DESCRIPTION = "Command-line interface for interacting with Meshtastic mesh nodes. Provides tools for configuration, messaging, and device management."
HOMEPAGE = "https://meshtastic.org/"
LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE.md;md5=75d892af193fd5a298f724c4377d8f62"

PV = "2.7.11"

SRC_URI[sha256sum] = "41a8c84b577daff173d36db9fdbc8bf2c7228b58e580474e9f53802ed8ea7d4a"

PYPI_PACKAGE = "meshtastic"

inherit pypi python_poetry_core

DEPENDS += " \
    python3-poetry-core-native \
"

# bleak is a non-optional upstream dependency (meshtastic/__main__.py
# imports BLEInterface unconditionally), despite not being tagged as a CLI extra.
RDEPENDS:${PN} += " \
    python3-argcomplete \
    python3-bleak \
    python3-dotmap \
    python3-packaging \
    python3-print-color \
    python3-protobuf \
    python3-pypubsub \
    python3-pyqrcode \
    python3-pyserial \
    python3-pyyaml \
    python3-requests \
    python3-tabulate \
    python3-wcwidth \
"

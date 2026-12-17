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
# Version ranges mirror meshtastic 2.7.11's pyproject.toml (poetry caret/
# minimum constraints) so opkg cannot pull a newer, incompatible version
# from another feed.
RDEPENDS:${PN} += " \
    python3-argcomplete (>= 3.5.2) python3-argcomplete (< 4.0.0) \
    python3-bleak (>= 0.22.3) \
    python3-dotmap (>= 1.3.30) python3-dotmap (< 2.0.0) \
    python3-packaging (>= 24.0) \
    python3-print-color (>= 0.4.6) python3-print-color (< 0.5.0) \
    python3-protobuf (>= 4.21.12) \
    python3-pypubsub (>= 4.0.3) python3-pypubsub (< 5.0.0) \
    python3-pyqrcode (>= 1.2.1) python3-pyqrcode (< 2.0.0) \
    python3-pyserial (>= 3.5) python3-pyserial (< 4.0) \
    python3-pyyaml (>= 6.0.1) python3-pyyaml (< 7.0.0) \
    python3-requests (>= 2.31.0) python3-requests (< 3.0.0) \
    python3-tabulate (>= 0.9.0) python3-tabulate (< 0.10.0) \
    python3-wcwidth (>= 0.2.13) python3-wcwidth (< 0.3.0) \
"

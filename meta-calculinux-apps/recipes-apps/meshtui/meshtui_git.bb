SUMMARY = "Console TUI for Meshtastic"
DESCRIPTION = "A terminal user interface for Meshtastic devices with \
messages, channels, node list, traceroute, telemetry and device/module views. \
Connects over TCP to a meshtasticd node or serial."
HOMEPAGE = "https://github.com/PeterGrace/meshtui"
SECTION = "console/network"

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=331056dbc08ecd2864213d5fceef2607"

# Tag v0.13.0 (SRCREV is the tag's commit)
SRC_URI = "git://github.com/PeterGrace/meshtui.git;protocol=https;branch=main"
SRCREV = "316779167d4a324d88e16cb4dfb67f698a092e73"
PV = "0.13.0"

S = "${WORKDIR}/git"

inherit cargo cargo-update-recipe-crates

# Use --offline instead of --frozen so cargo uses the bitbake-vendored crates
# without strict lockfile checks that can fail when directory source resolution
# differs slightly from the registry.
CARGO_BUILD_FLAGS:remove = "--frozen"
CARGO_BUILD_FLAGS += "--offline"

require ${BPN}-crates.inc

FILES:${PN} = "${bindir}/meshtui"
FILES:${PN}-dev = ""

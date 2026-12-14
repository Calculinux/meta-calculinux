SUMMARY = "Subsonic client running in your terminal"
DESCRIPTION = "Termsonic is a terminal (TUI) client for Subsonic-compatible \
servers such as Navidrome, gonic and Airsonic. It decodes MP3/FLAC/OGG itself \
and writes directly to ALSA - no mpv/ffmpeg playback stack - so it stays small \
enough for PicoCalc/Lyra-class hardware."
HOMEPAGE = "https://git.sixfoisneuf.fr/termsonic/about/"
SECTION = "console/apps"

LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://src/${GO_IMPORT}/LICENSE;md5=5b4473596678d62d9d83096273422c8c"

inherit go-mod

# Playback path is faiface/beep -> hajimehoshi/oto; oto's Linux driver is
# cgo against ALSA (see README "Linux notes"), and its #cgo directives run
# pkg-config for the alsa flags - go dies with "pkg-config: executable file
# not found in $PATH" without pkgconfig-native on PATH (bitbake.conf exports
# the PKG_CONFIG_* sysroot wiring for us).
DEPENDS += "alsa-lib pkgconfig-native"

# Clone into a path matching the go.mod module (git.sixfoisneuf.fr/termsonic).
# GitHub archive tarballs QA-rejected patterns do not apply; this is plain git.
SRC_URI = "\
    git://${GO_IMPORT};destsuffix=git/src/${GO_IMPORT};nobranch=1;name=${BPN};protocol=https \
    file://termsonic.toml.example \
    file://0001-play-through-the-stream-endpoint.patch;patchdir=src/${GO_IMPORT} \
"

# v0.3 (2026-04-05)
SRCREV = "bf6d59f9fccbe5d64b92f790c87e12e0a55b2885"

S = "${WORKDIR}/git"

# go.mod declares module git.sixfoisneuf.fr/termsonic
GO_IMPORT = "git.sixfoisneuf.fr/termsonic"

# go-mod fetches the Go modules from GOPROXY during do_compile. bitbake runs
# do_compile without network where it can isolate the task (e.g. a local
# rootless kas-container), and the build then fails with "network is
# unreachable"; declare the access instead of relying on the isolation failing.
do_compile[network] = "1"

# The config holds server credentials, so ship only an example; users copy it
# to ~/.config/termsonic.toml (same policy as stmps).
do_install:append() {
    install -d ${D}${docdir}/${BPN}
    install -m 0644 ${UNPACKDIR}/termsonic.toml.example ${D}${docdir}/${BPN}/termsonic.toml.example
}

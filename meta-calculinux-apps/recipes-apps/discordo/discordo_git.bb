SUMMARY = "Lightweight Discord terminal (TUI) client"
DESCRIPTION = "Discordo is a lightweight, secure, and feature-rich Discord \
terminal (TUI) client."
HOMEPAGE = "https://github.com/ayn2op/discordo"
SECTION = "console/network"

LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://src/${GO_IMPORT}/LICENSE;md5=1ebbd3e34237af26da5dc08a4e440464"

inherit go-mod

# No tagged releases upstream; pin main as of 2026-11-17.
SRC_URI = "\
    git://${GO_IMPORT};destsuffix=git/src/${GO_IMPORT};nobranch=1;name=${BPN};protocol=https \
"

SRCREV = "976d7584f1a9db706c4304eba0d2b1782ffc4450"

S = "${WORKDIR}/git"

GO_IMPORT = "github.com/ayn2op/discordo"

# go-mod fetches the Go modules from GOPROXY during do_compile. Bitbake runs
# do_compile without network where it can isolate the task, so declare the
# access instead of relying on the isolation failing (same as termsonic).
do_compile[network] = "1"

# Voice support needs a C compiler plus libpulse/libasound; the text client is
# the point on PicoCalc, so use upstream's no_voice build tag.
GOBUILDFLAGS:append = " -tags no_voice"

# TLS to Discord's API needs a CA bundle; the base image does not install one.
RDEPENDS:${PN} += "ca-certificates"

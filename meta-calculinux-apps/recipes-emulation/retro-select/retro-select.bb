SUMMARY = "Basic RetroRun ROM selector and launcher"
DESCRIPTION = "Retro select is a basic RetroRun ROM selector and launcher"
HOMEPAGE = "https://github.com/gurubook/retro-select"
SECTION = "emulation"

LICENSE = "MIT & BSD-3-Clause & OFL-1.1"
LIC_FILES_CHKSUM = " \
    file://${S}/src/${GO_IMPORT}/LICENSE;md5=d1b829da56d7b83e03cae6b1204aa38e \
    file://${S}/pkg/mod/github.com/veandco/go-sdl2@v0.4.40/LICENSE;md5=8bd363de9cfc2208b76bde191549452f \
    file://${S}/src/${GO_IMPORT}/internal/font/OFL.txt;md5=c0e4a8dc44030994b5f7f62afb80d2ee \
" 

inherit go-mod pkgconfig

# go-mod fetches Go modules from GOPROXY during do_compile; allow network
# access because bitbake isolates tasks that do not declare it.
do_compile[network] = "1"

PV = "1.1.0"

SRC_URI = "\
    git://${GO_IMPORT};destsuffix=git/src/${GO_IMPORT};branch=main;name=${BPN};protocol=https \
"
SRCREV = "65af13e4e278c4f776f4f255441842efdf14cd15"

S = "${WORKDIR}/git"

GO_IMPORT = "github.com/gurubook/retro-select"

# Install the retro-select  binary from bin/retro-select
GO_INSTALL = "${GO_IMPORT}/cmd/retro-select"

# Build with SDL support
CGO_ENABLED = "1"
GOBUILDFLAGS:append = " -tags sdl"

# Build-time dependency on SDL2 support
DEPENDS += " \
	pkgconfig \
    libsdl2 \
"

# Runtime dependency on SDL2 for graphical support
RDEPENDS:${PN} += "libsdl2"

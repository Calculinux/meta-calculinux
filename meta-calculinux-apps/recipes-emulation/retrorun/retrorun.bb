# Recipe created by recipetool
# This is the basis of a recipe and may need further editing in order to be fully functional.
# (Feel free to remove these comments when editing.)

# The tree is a mix of components, all compiled into the binary: retrorun
# itself (GPL-2.0-or-later), libchdr (BSD-3-Clause), the bundled LZMA SDK
# (public domain), minizip (zlib/MIT) and rcheevos (MIT).
LICENSE = "GPL-2.0-or-later & MIT & BSD-3-Clause"
LIC_FILES_CHKSUM = "file://LICENSE;md5=3cb79dafc1fb222af3f1c5e010bdc39a \
                    file://deps/libchdr/LICENSE.txt;md5=bbefe6d56c3df4080ce1f8e0541c2b34 \
                    file://deps/libchdr/deps/lzma-25.01/LICENSE;md5=3d1ec3e25748dcd6bbe8f0fb938a4fcf \
                    file://deps/minizip/LICENSE;md5=3b64f9defa09db5b9646e20f4f431b25 \
                    file://deps/rcheevos/LICENSE;md5=466b936a0a89a7677882b9a92c189c2f"

SRC_URI = "gitsm://github.com/gurubook/retrorun;protocol=https;branch=picocalc"

# Modify these as desired
PV = "1.1+git"
SRCREV = "1f9322d4f12094db3439cf94c2ce581d9f02a299"

S = "${WORKDIR}/git"

DEPENDS = " \
	pkgconfig \
    libsdl2 \
    libpng \
	curl \
"

inherit pkgconfig

# NOTE: this is a Makefile-only piece of software, so we cannot generate much of the
# recipe automatically - you will need to examine the Makefile yourself and ensure
# that the appropriate arguments are passed in.

do_configure () {
	# Specify any needed configure commands here
	:
}

do_compile () {
	# You will almost certainly need to add additional arguments here
	oe_runmake linux-sdl2-picocalc config=release
}

do_install () {
	# NOTE: unable to determine what to put here - there is a Makefile but no
	# target named "install", so you will need to define this yourself
    install -d ${D}${bindir}
	install -m 0755 ${S}/retrorun-sdl2-picocalc ${D}${bindir}/
}

FILES:${PN} = "${bindir}/retrorun-sdl2-picocalc"

# alsa-lib is not linked by the binary: this SDL build uses SDL_ALSA_SHARED,
# so the audio backend is loaded dynamically by SDL and shlibdeps cannot see
# it.
RDEPENDS:${PN} = " \
    libpng \
    alsa-lib \
    libsdl2 \
"

# The upstream Makefile strips the binary with -s, so skip this QA check
INSANE_SKIP:${PN} += "already-stripped"
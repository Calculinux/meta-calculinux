# Bump the base version when the SRCREV moves: PV is compared as a string,
# and a new SRCREV is not necessarily lexically higher than the old one
# (fc7e0477 sorted above c86eb883, leaving opkg on the older driver package).
# picocalc-drivers also puts the kernel generation into PKGV; keep the base
# in one place so both recipes move together. The recipes are named _git.bb
# so a version bump is this line only, and the filename never disagrees with
# PV.
PICOCALC_DRIVERS_BASE_VERSION = "1.1"
PV = "${PICOCALC_DRIVERS_BASE_VERSION}+git${SRCPV}"
SRC_URI = "git://github.com/Calculinux/picocalc-drivers.git;protocol=https;nobranch=1"
# bitbang-i2c-gp45 overlay (picocalc-drivers#46)
SRCREV = "0637678bcb8dcb030725086c419061c62caf83b4"
S = "${WORKDIR}/git"

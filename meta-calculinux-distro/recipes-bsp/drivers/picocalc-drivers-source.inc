PV = "1.0+git${SRCPV}"
SRC_URI = "git://github.com/Calculinux/picocalc-drivers.git;protocol=https;nobranch=1"
# bitbang-i2c-gp45 overlay (picocalc-drivers#46)
SRCREV = "0637678bcb8dcb030725086c419061c62caf83b4"
S = "${WORKDIR}/git"

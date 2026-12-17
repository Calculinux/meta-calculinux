SUMMARY = "Meta Calculinux Apps package group"
DESCRIPTION = "Package group for additional applications and tools for Calculinux"

LICENSE = "MIT"

inherit packagegroup

# Terminal vim only (see distro.conf). x11 must stay off with DISTRO_FEATURES.
PACKAGECONFIG:remove:pn-vim = "gtkgui sound x11"

PACKAGES = "${PN}"

# Add packages that should be available in the apps layer
# These will be built as IPKs and made available in the package feed
# Optional / large packages stay in this group so CI publishes IPKs to the
# feed (opkg install …) without putting them in calculinux-image.
#
# The curated set below is documented per category in
# docs/user-guide/packages.md (website repo). Packages that the image already
# ships through packagegroup-calculinux-base-utils or IMAGE_INSTALL are not
# repeated here.
RDEPENDS:${PN} = " \
    amfora \
    atftp \
    autoconf \
    automake \
    avahi-daemon \
    basilisk-ii \
    beetle-pce-fast-libretro \
    binutils \
    bison \
    bluez-alsa \
    bluez5 \
    bluetui \
    bmon \
    bombadillo \
    circumflex \
    cmake \
    cmatrix \
    cmus \
    contact \
    criu \
    cryptsetup \
    dfu-util \
    diffutils \
    discordo \
    dnsmasq \
    dosbox-x \
    emacs-full \
    ethtool \
    fceumm-libretro \
    file \
    flashrom \
    flex \
    fping \
    frodo-libretro \
    gambatte-libretro \
    gdb \
    gdbserver \
    gemini-cli \
    gettext \
    glkcli \
    glkterm \
    gpm \
    hexedit \
    iftop \
    inetutils-tftp \
    iotop \
    iperf3 \
    irssi \
    jq \
    kiwix-tools \
    kmsgrab \
    libgpiod-cli \
    libtool \
    lmsensors-sensors \
    lsof \
    ltrace \
    lua \
    m4 \
    mame2003-plus-libretro \
    mc \
    meshtastic-cli \
    meshtasticd \
    meshtui \
    meson \
    minicom \
    mosh \
    mosh-server \
    mpg123 \
    nano \
    nfs-utils \
    ninja \
    nmap \
    notcurses \
    notcurses-demos \
    ntp \
    nvme-cli \
    openocd \
    openvpn \
    parted \
    patch \
    patchelf \
    pcsx-rearmed \
    pcsx-rearmed-libretro \
    picoarch \
    picocalc-kbd-test \
    picodrive-libretro \
    python3 \
    python3-binwalk \
    python3-pip \
    python3-wik \
    reddit-tui \
    retro8-libretro \
    retrorun \
    rpcbind \
    rsync \
    screen \
    sdl2-test \
    ser2net \
    smartmontools \
    snes9x-libretro \
    socat \
    sox \
    spidev-test \
    spitools \
    sshfs-fuse \
    strace \
    sysstat \
    tcpdump \
    termsonic \
    tic-80 \
    tmux \
    tree \
    uwific \
    valgrind \
    vice-libretro \
    vim \
    wavemon \
    wireguard-tools \
    x48ng \
    zerotier-one \
    zstd \
"

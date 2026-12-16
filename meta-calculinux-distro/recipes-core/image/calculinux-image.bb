SUMMARY = "Minimal fast booting image"
LICENSE = "MIT"

inherit core-image extrausers
# password hash of "root"
PASSWD = "\$6\$mwqqduWKbrqg9ufl\$i6fl1JW5RP0KABiva.fBfzyt6bAj5so4Tg5OpwuhqhCOSFfwD9dq8V8u3BEvkYTf5oSreqFnVBecE78DeZXCV0"

# password hash of "calc"
PICO_PASSWORD = "\$6\$G4enDnQY4liXfauo\$UUz007.Y/oxzq6A5.LaTizALFZVjlEA3iDbMqHhqcUilx2H.19rYEnWKWQvcA2yI7YtgJappJTlrb3SfiETYe."


EXTRA_USERS_PARAMS = "\
    useradd -G wheel,video,render,input,audio -s /bin/bash pico; \
    usermod -s /bin/bash -p '${PASSWD}' root; \
    usermod -p '${PICO_PASSWORD}' pico; \
"

IMAGE_FEATURES += "\
    overlayfs-etc \
    package-management \
    doc-pkgs \
"

IMAGE_INSTALL += " \
    alsa-lib \
    alsa-plugins \
    alsa-tools \
    alsa-utils \
    autoconf \
    bash \
    bash-completion \
    btrfs-tools \
    calculinux-config \
    calculinux-update \
    cloud-utils-growpart \
    curl \
    diffutils \
    dosfstools \
    e2fsprogs \
    e2fsprogs-resize2fs \
    ffmpeg \
    file \
    findutils \
    gcompat \
    gdb \
    git \
    gptfdisk \
    grep \
    groff \
    htop \
    i2c-tools \
    inetutils-telnet \
    iw \
    iwd \
    kmsgrab \
    kbd-keymaps \
    kernel-modules \
    less \
    libdrm-tests \
    libsdl \
    libsdl2 \
    freetype \
    links \
    man-db \
    mmb4l \
    mtd-utils \
    musl-locales \
    nano \
    notcurses \
    notcurses-tools \
    openssh \
    opkg \
    overlayfs-tools \
    ovl-restore \
    packagegroup-core-buildessential \
    rauc \
    sdl2-test \
    shadow \
    sudo \
    systemd-analyze \
    default-merged-fit \
    hwclock-save \
    merge-dt-overlays-boot \
    tmux \
    tree \
    tzdata \
    u-boot-fw-config \
    calculinux-bootscript \
    console-font \
    miniwi-console \
    unifont-console \
    unzip \
    usbutils \
    uwific \
    util-linux \
    wget \
    which \
    wifi-naming \
    wireless-regdb-static \
    cruft \
    zip \
"

# Board-specific packages (bootloader blobs, device-tree overlays, hardware
# tools) come from MACHINE_EXTRA_RDEPENDS in the machine configuration via
# packagegroup-base, so this list stays hardware-neutral.

OVERLAYFS_ETC_INIT_TEMPLATE = "${CALCULINUX_DISTRO_LAYER_DIR}/files/overlayfs-etc-preinit.sh.in"

# rockchip-image.bbclass do_fixup_wks only greps *.img. Mainline U-Boot deploys
# u-boot-rockchip.bin; an empty grep exits 1 under set -e and aborts the image.
# Also treat .bin blobs as optional the same way .img was.
do_fixup_wks() {
	[ -f "${WKS_FULL_PATH}" ] || return 0

	IMAGES=$(grep -oE '[^=[:space:]]+\.(img|bin)' "${WKS_FULL_PATH}" || true)

	for image in ${IMAGES}; do
		if [ ! -f "${DEPLOY_DIR_IMAGE}/${image}" ]; then
			echo "${image} not provided, ignoring it."
			sed -i "/file=${image}/d" "${WKS_FULL_PATH}"
		fi
	done
}

ROOTFS_POSTPROCESS_COMMAND += " calculinux_create_version_manifest;"
# Must run after the rootfs is final: ROOTFS_POSTPROCESS_COMMAND runs before
# _uninstall_unneeded(), which drops ROOTFS_RO_UNNEEDED through opkg and then
# runs ROOTFS_POSTUNINSTALL_COMMAND (write_image_manifest). Emptying the opkg
# status any earlier skips that cleanup and leaves an empty image manifest.
ROOTFS_POSTUNINSTALL_COMMAND += " calculinux_install_opkg_image_status;"
IMAGE_POSTPROCESS_COMMAND += " calculinux_export_bundle_extras;"

calculinux_create_version_manifest() {
    manifest_dir="${IMAGE_ROOTFS}/var/lib/calculinux"
    manifest_file="${manifest_dir}/version-manifest.env"
    install -d "${manifest_dir}"
    # KERNEL_VERSION and PYTHON_BASEVERSION are recipe-local variables on the
    # kernel and python3 recipes, so they are empty here. Derive both from
    # what actually shipped in the rootfs.
    kernel_version="$(ls "${IMAGE_ROOTFS}/lib/modules" 2>/dev/null | grep -E '^[0-9]' \
        | sort -V | tail -n1)"
    python_so="$(find "${IMAGE_ROOTFS}/${base_libdir}" -maxdepth 1 -name 'libpython3.*.so*' \
        2>/dev/null | head -n1)"
    python_version="$(basename "${python_so:-/dev/null}" \
        | sed -n 's/^libpython\(3\.[0-9][0-9]*\)\.so.*/\1/p')"
    {
        echo "# Distribution Version Manifest (generated at image build time)"
        echo "CALCULINUX_VERSION=\"${DISTRO_VERSION}\""
        echo "CALCULINUX_CODENAME=\"${DISTRO_CODENAME}\""
        echo "MIN_CALCULINUX_VERSION=\"${CALCULINUX_MIN_VERSION}\""
        echo "MIN_BUILD_TIMESTAMP=\"${CALCULINUX_MIN_BUILD_TIMESTAMP}\""
        echo "YOCTO_VERSION=\"${LAYERSERIES_CORENAMES}\""
        echo "KERNEL_VERSION=\"${kernel_version}\""
        echo "PYTHON_VERSION=\"${python_version}\""
        echo "FEED_BASE_URL=\"${PACKAGE_FEED_URIS}\""
        echo "FEED_PATH=\"${PACKAGE_FEED_BASE_PATHS}\""
        # The layer commit's date (CALCULINUX_BUILD_EPOCH): reproducible per
        # commit, unlike SOURCE_DATE_EPOCH here, which for this recipe is the
        # fixed 2011 fallback because it has no do_unpack. That fallback cannot
        # order two builds, so say so loudly rather than shipping 2011.
        case "${CALCULINUX_BUILD_EPOCH}" in
            ""|1302044400)
                bbwarn "BUILD_TIMESTAMP fell back to SOURCE_DATE_EPOCH (2011): the layer commit date was unavailable, so this image cannot be ordered against a tailable CALCULINUX_MIN_VERSION"
                ;;
        esac
        build_ts="$(date -u -d "@${CALCULINUX_BUILD_EPOCH}" +%Y-%m-%dT%H:%M:%SZ 2>/dev/null \
            || date -u +%Y-%m-%dT%H:%M:%SZ)"
        echo "BUILD_TIMESTAMP=\"${build_ts}\""
    } > "${manifest_file}"
    chmod 644 "${manifest_file}"
}

calculinux_install_opkg_image_status() {
    status_dir="${IMAGE_ROOTFS}/var/lib/opkg"
    status_file="${status_dir}/status"
    image_status_file="${status_dir}/status.image"
    image_status_dir="$(dirname "${image_status_file}")"

    install -d "${status_dir}"
    install -d "${image_status_dir}"

    if [ -f "${status_file}" ]; then
        install -m 0644 "${status_file}" "${image_status_file}"
    else
        : > "${image_status_file}"
    fi

    : > "${status_file}"
}

calculinux_export_bundle_extras() {
    extras_work="${WORKDIR}/bundle-extras"
    extras_base="${extras_work}/extras"
    extras_dir="${extras_base}/opkg"
    extras_tar="${IMGDEPLOYDIR}/bundle-extras.tar.gz"
    extras_manifest="${IMGDEPLOYDIR}/version-manifest.env"
    rm -rf "${extras_work}"
    rm -f "${extras_tar}" "${extras_manifest}"

    has_data=0

    if [ -d "${IMAGE_ROOTFS}/etc/opkg" ]; then
        install -d "${extras_dir}/etc"
        cp -r "${IMAGE_ROOTFS}/etc/opkg" "${extras_dir}/etc/"
        has_data=1
    fi

    if [ -f "${IMAGE_ROOTFS}/var/lib/opkg/status.image" ]; then
        install -d "${extras_dir}"
        install -m 0644 "${IMAGE_ROOTFS}/var/lib/opkg/status.image" "${extras_dir}/status.image"
        has_data=1
    fi

    if [ -f "${IMAGE_ROOTFS}/var/lib/calculinux/version-manifest.env" ]; then
        install -d "${extras_base}"
        install -m 0644 "${IMAGE_ROOTFS}/var/lib/calculinux/version-manifest.env" \
            "${extras_base}/version-manifest.env"
        install -m 0644 "${IMAGE_ROOTFS}/var/lib/calculinux/version-manifest.env" \
            "${extras_manifest}"
        has_data=1
    fi

    if [ "$has_data" = "1" ] && [ -d "${extras_base}" ]; then
        tar -czf "${extras_tar}" -C "${extras_work}" extras
    fi
}

# Override rockchip-image.bbclass to remove Android-style firmware symlinks
#
# The upstream meta-rockchip layer creates /system/etc/firmware and /vendor/etc/firmware
# symlinks pointing to /usr/lib/firmware for compatibility with Rockchip's Android-based
# rkwifibt drivers. Calculinux uses standard Linux firmware loading and doesn't need these.
ROOTFS_POSTPROCESS_COMMAND:remove = " do_post_rootfs;"
ROOTFS_POSTPROCESS_COMMAND:append = " do_post_rootfs_calculinux;"

do_post_rootfs_calculinux() {
        # Apply RK_OVERLAY_DIRS without creating Android firmware symlinks
        for overlay in ${RK_OVERLAY_DIRS};do
                [ -d "${overlay}" ] || continue
                echo "Installing overlay: ${overlay}..."
                rsync -av --chmod=u=rwX,go=rX "${overlay}/" "${IMAGE_ROOTFS}"
        done

        # Run post-rootfs scripts
        for script in ${RK_POST_ROOTFS_SCRIPTS};do
                [ -f "${script}" ] || continue
                echo "Running script: ${script}..."
                cd "${script%/*}"
                "${script}" "${IMAGE_ROOTFS}"
        done
}

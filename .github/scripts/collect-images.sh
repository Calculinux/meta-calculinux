#!/bin/bash
# Collect image build artifacts
# Copies WIC images, RAUC bundles, u-boot files, and manifests to artifacts directory

set -euo pipefail

MACHINE="${1:?Usage: $0 <machine> <artifacts_dir>}"
ARTIFACTS_DIR="${2:?Usage: $0 <machine> <artifacts_dir>}"

echo "Collecting build artifacts for machine: $MACHINE"

# Find the build directory
BUILD_DIR=$(bash "$(dirname "$0")/build-dir.sh")
DEPLOY_DIR="${BUILD_DIR}/deploy/images/${MACHINE}"

echo "Deploy directory: $DEPLOY_DIR"

if [ ! -d "$DEPLOY_DIR" ]; then
    echo "ERROR: Deploy directory not found: $DEPLOY_DIR"
    echo "Available directories:"
    find build -type d -name "deploy" || true
    exit 1
fi

# Create artifacts directory
mkdir -p "$ARTIFACTS_DIR"

# Copy image files
echo "Collecting WIC images..."
find "$DEPLOY_DIR" -name "*.wic.gz" -o -name "*.wic.bz2" -o -name "*.wic.xz" | \
    xargs -I {} cp {} "$ARTIFACTS_DIR/" || true

# Copy update bundles (RAUC bundles)
echo "Collecting RAUC bundles..."
find "$DEPLOY_DIR" -name "*.raucb" | \
    xargs -I {} cp {} "$ARTIFACTS_DIR/" || true

# Copy u-boot files
echo "Collecting u-boot files..."
cp "$DEPLOY_DIR"/uboot-"${MACHINE}"-*.bin "$ARTIFACTS_DIR/" 2>/dev/null || true
cp "$DEPLOY_DIR"/u-boot-*initial-env-"${MACHINE}"-* "$ARTIFACTS_DIR/" 2>/dev/null || true

# Copy other important files
echo "Collecting manifests and test data..."
find "$DEPLOY_DIR" -name "*.manifest" -o -name "*.testdata.json" | \
    xargs -I {} cp {} "$ARTIFACTS_DIR/" || true
# Every image recipe writes this (calculinux-image.bb), so a missing file means
# the manifest step failed - do not let that silently skip the check below.
if [ ! -f "$DEPLOY_DIR/version-manifest.env" ]; then
    echo "ERROR: $DEPLOY_DIR/version-manifest.env is missing." >&2
    echo "calculinux-image.bb writes it in every image build; without it the" >&2
    echo "bundle carries no version/compatibility metadata." >&2
    exit 1
fi
cp "$DEPLOY_DIR/version-manifest.env" "$ARTIFACTS_DIR/"

# BUILD_TIMESTAMP is the only value that can order two builds of the same
# CALCULINUX_VERSION, so a placeholder (the SOURCE_DATE_EPOCH fallback,
# 2011-04-05) must never reach a published image or a mirror index. The image
# recipe warns when it falls back; this is the hard stop.
build_ts=$(sed -n 's/^BUILD_TIMESTAMP="\(.*\)"$/\1/p' "$ARTIFACTS_DIR/version-manifest.env")
if [ -z "$build_ts" ]; then
    echo "ERROR: version-manifest.env has no BUILD_TIMESTAMP= line" >&2
    exit 1
fi
if ! printf '%s' "$build_ts" | grep -qE '^20[0-9][0-9]-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])T([01][0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]Z$'; then
    echo "ERROR: BUILD_TIMESTAMP='$build_ts' is not an ISO-8601 UTC timestamp" >&2
    exit 1
fi
if [ "${build_ts%%-*}" -lt 2024 ]; then
    echo "ERROR: version-manifest.env carries BUILD_TIMESTAMP='$build_ts'." >&2
    echo "That is the SOURCE_DATE_EPOCH fallback, not the layer commit date:" >&2
    echo "CALCULINUX_BUILD_EPOCH could not read git from CALCULINUX_LAYER_TOPDIR." >&2
    echo "A tailable CALCULINUX_MIN_VERSION cannot order this image. Fix the" >&2
    echo "checkout (or the variable), then rebuild." >&2
    exit 1
fi

# List what we collected
echo ""
echo "Collected artifacts:"
ls -lh "$ARTIFACTS_DIR/" || echo "No artifacts collected"

# Generate checksums
echo ""
echo "Generating SHA256 checksums..."
pushd "$ARTIFACTS_DIR" >/dev/null
shopt -s nullglob

for bundle in *.raucb; do
    [ -e "$bundle" ] || continue
    sha256sum "$bundle" > "$bundle.sha256"
    echo "  Generated checksum for $bundle"
done

for image in *.wic.gz *.wic.bz2 *.wic.xz; do
    [ -e "$image" ] || continue
    sha256sum "$image" > "$image.sha256"
    echo "  Generated checksum for $image"
done

popd >/dev/null

echo ""
echo "Image artifact collection complete"

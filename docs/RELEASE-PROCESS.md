# Release process

Calculinux releases are **tag-driven**. Pushing a `v*` tag to `main` starts the
release workflow, which builds the images, RAUC bundle, SDKs and emulator,
publishes them to the feeds, and creates the GitHub release.

There is no separate release branch: `main` is the active distribution, and the
next major line develops on its own branch until it is ready to merge (see
[Version model](#version-model)).

## Version model

`calculinux-distro.conf` defaults `CALCULINUX_VERSION` to a git-stamped
development string and assigns it to `DISTRO_VERSION`. CI overrides
`CALCULINUX_VERSION` (never `DISTRO_VERSION`) through the generated
`kas-ci-override.yaml`; `local.conf` is parsed before the distro conf, so a
`DISTRO_VERSION` set there is silently discarded.

| Build | `CALCULINUX_VERSION` / `DISTRO_VERSION` |
|---|---|
| Tag `vX.Y.Z` | the tag itself (`v1.0.0`) |
| `main` | `1.0.0-continuous+<sha>` |
| `develop` | `1.0.0-develop+<sha>` |
| Pull request | `1.0.0-pr-<number>+<sha>` |
| Any other branch | `1.0.0-<sanitized-branch>+<sha>` |

`CALCULINUX_CODENAME` is the Yocto codename (`walnascar` on the current line)
and drives the feed path (`ipk/<codename>/…`). The migration to wrynose changes
the codename and therefore the feed; it is a separate release line, not a
rename of an existing one.

### Stable vs prerelease

A tag is a **prerelease** when its name contains `alpha`, `beta` or `rc`.
Prereleases get a GitHub prerelease and are published to the feed **without**
moving the unversioned "latest" pointers. Any other tag is **stable**: it also
replaces the unversioned RAUC bundle, WIC image and SDK names that devices and
docs resolve as "latest".

Because a stable tag overwrites those pointers, validate with a prerelease
first. The `1.0.0` line uses a beta ladder: `v1.0.0-beta1`, `v1.0.0-beta2`, ...
until field testing stops finding defects, then `v1.0.0-rc1`, and `v1.0.0`
only after the release candidate has been validated.

## Channels and paths

`OPKG_REPO_DIR` is `/mnt/opkg-repo` on the self-hosted runner, served at
`https://opkg.calculinux.org`. Each build derives:

| Ref | Feed | Subfolder |
|---|---|---|
| `main` | `walnascar` | `continuous` |
| Tag `v*` | `walnascar` | `release` |
| `develop` | `develop` | `continuous` |
| Pull request | `walnascar` (testing feed) | `testing` |

Published paths:

- `ipk/<feed>/<subfolder>/` — opkg packages and indexes
- `update/<feed>/<subfolder>/` — RAUC bundles (`calculinux-bundle-luckfox-lyra*.raucb`)
- `image/<feed>/<subfolder>/` — WIC images (`calculinux-image-luckfox-lyra*.wic.gz`)
- `sdk/<feed>/<subfolder>/{x86_64,aarch64}/` — SDK installers and manifests

Pull requests publish a bundle and WIC to `update|image/<feed>/pr/` and the
packages they built to `ipk/<feed>/testing/`; both are removed when the PR
closes.

## Cutting a prerelease (beta or rc)

1. **Start from `main`, up to date, with green CI.** Check the latest
   `Build Calculinux` and `QEMU Boot Test and Emulator` runs on `main`.
2. Confirm nothing release-blocking is open (see the release notes draft,
   `docs/RELEASE-NOTES-<version>.md`, and the blocker checklist issue).
3. Tag and push:

   ```bash
   cd meta-calculinux
   make release TAG=v1.0.0-beta1
   ```

   `make release` requires `gh`, refuses to run off `main`, runs
   `git pull origin main`, then creates and pushes the tag. It does **not**
   check CI status first.

4. Watch the tag-triggered runs in the Actions tab:
   - `Build Calculinux` — image, bundle, packages, both SDKs
   - `QEMU Boot Test and Emulator` — QEMU boot + overlay tests, AppImages
   - the `publish` job runs on the **self-hosted** runner; a queued publish
     job usually means that runner is offline.

5. Verify the outputs:
   - GitHub release has the `.raucb`, `.wic.gz`, U-Boot binaries, SDKs and
     `.sha256` files, and is marked *Pre-release* for an RC
   - `https://opkg.calculinux.org/update/walnascar/release/` contains the
     versioned bundle
   - `https://opkg.calculinux.org/ipk/walnascar/release/` indexes the new packages
   - the Discord notification fired

6. Run the [validation matrix](#validation-matrix) on hardware.

## Validation matrix

Automated by CI:

- image, RAUC bundle and packagegroup build
- QEMU boot: U-Boot → `boot.scr` → merged FIT, login, overlayfs, RAUC A/B
  switch, `A B` slot-order handling
- overlayfs upper-layer ioctl test
- emulator AppImage build and x86_64 boot test
- SDK build for x86_64 and aarch64

Manual on a PicoCalc:

- [ ] flash the WIC and boot to login
- [ ] LCD, keyboard and backlight behave
- [ ] audio plays; no pop on start/stop
- [ ] `uwific` connects to Wi-Fi; reconnect after unplug/replug
- [ ] USB networking works
- [ ] external SD card mounts at `/run/media/sdcard` and `/sdcard`
- [ ] `opkg update` and `opkg install <package>` from the release feed
- [ ] install a RAUC bundle over the running system, boot slot B
- [ ] power-cycle during the first boot and confirm rollback to A
- [ ] user data and `/etc` overlay survive a reboot and an update
- [ ] `/etc/issue` and MOTD show the release version

## Cutting the stable release

1. Merge the fixes found during prerelease validation; re-run a prerelease
   (`beta<N+1>`, or `rc1` once the betas are clean) if the image changed
   materially.
2. From `main`:

   ```bash
   make release TAG=v1.0.0
   ```

3. Verify the unversioned `latest` bundle, WIC and SDK names were replaced,
   and that the GitHub release is **not** marked prerelease.
4. Publish release notes: highlights, upgrade path from the previous stable
   release, and known issues.
5. Announce on Discord and the ClockworkPi forum.

## Rollback and recovery

- A device that fails to boot a freshly installed slot falls back through the
  U-Boot `BOOT_ORDER` / `BOOT_*_LEFT` counters.
- On a running system: `rauc status`, `rauc status mark-good`, and
  `rauc status mark-active other` to switch slots.
- Never delete or rewrite a published release asset. Ship a new patch release
  instead; the unversioned "latest" pointers are replaced by the newer tag.
- If a stable tag was published by mistake, publish the replacement release
  before devices update; delete the incorrect GitHub release only after its
  assets are no longer referenced.

## Operational dependencies

- **Self-hosted runner** — the publish job, the opkg repository and the source
  mirror live there. Hosted runners only build and upload artifacts.
- **Source mirror** — `https://opkg.calculinux.org/.sources/`, kept current by
  `sync-source-mirror.sh` from the persistent `DL_DIR`. It uses
  `rsync --ignore-existing`, so a source that an upstream replaces in place
  keeps the old bytes on the mirror; BitBake discards a checksum-failing copy
  and falls through to upstream, but the mirror copy should be replaced to
  avoid a wasted download per build.
- **Upstream watches** — the daily workflow that regenerates checksums for
  in-place upstream replacements. Its PR step needs the organisation to allow
  GitHub Actions to create pull requests (Settings → Actions → General →
  Workflow permissions), or a PAT secret supplied to the workflow. If it is
  red, check upstream downloads manually before a release.

## Troubleshooting

| Symptom | Check |
|---|---|
| Tagged build fails at `do_fetch` | rotating upstream; run `.github/scripts/check-upstream-watches.sh` or inspect the watches run |
| Publish job queued or failed | self-hosted runner labels and disk space |
| Image reports the wrong version | `CALCULINUX_VERSION` in the CI override, not `DISTRO_VERSION` in `local.conf` |
| Feed has versioned files but "latest" still old | tag was treated as a prerelease (name contains alpha/beta/rc) |
| RAUC update does not boot the new slot | `fw_printenv BOOT_ORDER BOOT_A_LEFT BOOT_B_LEFT`, `rauc status` |

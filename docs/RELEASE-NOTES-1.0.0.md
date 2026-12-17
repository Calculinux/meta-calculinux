# Calculinux 1.0.0 release notes (draft)

**Status: draft — do not publish.** This file is the working draft for the
`v1.0.0` GitHub release body. `docs/RELEASE-PROCESS.md` points here from the
"Cutting a release candidate" checklist. Remove this block when the release
is tagged.

- Tag: `v1.0.0` (stable — replaces the unversioned `latest` bundle, WIC and SDK)
- Line: walnascar (Yocto 5.2), kernel 6.1.99-rockchip
- Previous stable: none — this is the first stable release. Previous
  prerelease: `v1.0.0-beta3` (highlights below are cumulative since
  `v1.0.0-alpha7`).
- Release blockers: Calculinux/meta-calculinux#274

## What 1.0.0 is

The first stable Calculinux release: a Yocto 5.2 (walnascar) distribution for
the ClockworkPi PicoCalc with a Luckfox Lyra (RK3506B) module. It boots to a
console — a terminal with a status bar and scrollback, not a desktop — on a
read-only root filesystem with an overlay for local changes, and updates
itself through A/B RAUC slots.

## Highlights since alpha7

### Console and footprint

- **cruft replaces yaft** as the console terminal, with a status bar,
  scrollback and a configuration file; the image ships its own console font.
- **busybox is gone.** Standard GNU tools (coreutils, procps, util-linux),
  `dash` as `/bin/sh` and systemd as the only init manager replace it, which
  also removed the `init-ifupdown` failure that left the boot degraded.
- Out-of-the-box memory use is lower: fewer running services, a smaller
  kernel configuration, and `vim` built without X11.

### Updates and packages

- **calculinux-update 0.9.5**: bundles are refused when they do not fit the
  running system, packages that the new image invalidates are downloaded
  *before* the reboot (prefetch), the first boot of the new slot reconciles
  them without needing the network, leftovers wait for `cup reconcile`, and a
  rollback is detected and handled. 0.9.5 also restores image-version package
  files and keeps packages intact when reconciliation partially fails.
- **opkg 0.9.3** (Calculinux fork): image status file support, `opkg restore`,
  a durable removal journal for image-only packages, and restoration of
  `update-alternatives` links with the package that owns them.
- A curated package set is published to the release feed, so the tools the
  documentation recommends can be installed with `opkg` rather than rebuilt.

### Hardware support

- **Mainline U-Boot 2026.07** with a fixed A/B `BOOT_ORDER`, so a fresh card
  boots and slot fallback works.
- Device-tree overlays are merged at boot and rebuilt at install time, so a
  user's overlays survive an update.
- **PicoCalc M0 audio** (DAC playback, quieter SPI SD reads, a fade at
  start/stop so there is no pop) and the **100 MHz display SPI** overlay are
  enabled by default on a fresh install; the `pico` user is in the `audio`
  group.
- The **DS3231 RTC** is written back at shutdown and daily after boot, so the
  clock keeps time across long power-offs when the RTC overlay is enabled.
- Drivers for the RTC (DS3231), an I2S DAC (PCM5102A), an SX1262 LoRa radio,
  a NEO-M8N GPS and a bit-banged I2C bus on the side header, each documented
  with its overlay.
- **WiFi**: `iwd` owns the address configuration on wireless interfaces
  (systemd-networkd leaves `wl*` unmanaged), the `uwific` TUI manages
  connections, and the rtw89 driver supports the RTL8851BU adapter. The
  `iwd` 3.6 fast-transition roam crash is fixed, and a hung rtw89 USB adapter
  is reset and reprobed instead of staying enumerated but unusable.
- **Bluetooth**: bluez, bluez-alsa (A2DP/HFP) and the `bluetui` TUI are
  present. **Experimental** — the adapter comes up, but pairing and audio
  have not been validated end to end.

### Software

- **retrorun**, a libretro frontend, joins `picoarch` (now built against SDL 2)
  and the libretro core set; `libsdl12-compat` runs SDL 1.2 software on SDL 2.
- `dosbox-x`, `cmus`, `mmb4l`, `glkterm`/`glkcli`, `notcurses` and `ffmpeg`
  are in the image; `tic-80`, `basilisk-ii`, `amfora` and `x48ng` are in the
  feed.
- **Meshtastic** support ships `meshtasticd` 2.7.26 and `meshtastic-cli`
  2.7.11 with working SX1262 PicoCalc configuration, plus the `meshtui` and
  Contact terminal UIs.
- **Audio switching and music clients:** `switch-audio` toggles the ALSA
  default between the M0 DAC and BlueALSA A2DP output, with a cmus binding;
  `termsonic` and `discordo` are available from the feed.
- **calculinux-config** TUI for first-time setup, including the time zone.

### Tooling and documentation

- **SDK** installers for x86_64 and aarch64, and a **calculinux-emulator**
  AppImage: QEMU with a visible display, so the image can be tried without a
  device. Published images are indexed so the emulator can boot them.
- The QEMU boot test runs on every PR (U-Boot → `boot.scr` → merged FIT →
  login → overlay → RAUC A/B switch) and the emulator is built alongside.
- Documentation at <https://calculinux.org/> is now versioned per release
  (`latest`, `1.0.0`, `dev`), covers the package set, the update system and
  troubleshooting from a rewritten base, and is linted with Vale.

## Upgrading

### From `v1.0.0-alpha7` or another `1.0.0-*` image

```shell
sudo cup list                 # browse the release channel
sudo cup install              # download, verify, prefetch, install
sudo reboot
```

`cup` writes the bundle to the inactive slot. Before rebooting it downloads the
packages the new image invalidates while the device is still online, so the
first boot does not need the network. If something could not be fetched, the
login notice says so and `cup reconcile` finishes the job once you are online.

`/etc`, `/home`, `/var`, `/usr`, `/opt` and `/srv` are on the overlay and
survive the update; the root filesystem itself is replaced.

### From 0.x

Reflash with the WIC image rather than updating in place. The partition layout
changed (`OVERLAY_DATA` is partition 5), the init system changed to systemd
only, and busybox was removed, so an in-place update from 0.x is not supported.

## Behaviour changes to know about

| Change | Consequence |
|---|---|
| busybox removed | Scripts that relied on busybox applets must use the GNU tools; `opkg` is the package manager, not `busybox` |
| yaft → cruft | The console terminal, its configuration and its key bindings changed |
| systemd only | SysV init scripts no longer run |
| `iwd` owns `wl*` addresses | `systemd-networkd` keeps wireless links unmanaged; configure WiFi with `uwific` or `iwctl` |
| root's home is `/home/root` | `/root` is on the read-only rootfs and not overlaid |
| Console login | `root` / `root` — change it after the first boot |

## Known issues

- **Console scrollback:** no Ctrl+Home / Ctrl+End jump to the oldest row or the
  live tail — the keyboard driver only composes Home/End for the shift
  combination (Calculinux/picocalc-drivers#42). Use **Shift+Up** / **Shift+Down**
  for paging.
- **Bluetooth** is experimental (see above).
- Custom keyboard firmware that runs the key matrix I2C at 100 kHz needs the
  matching overlay (Calculinux/meta-calculinux#113).
- The rtl8821au and rtl8723bu USB WiFi drivers do not build
  (Calculinux/meta-calculinux#12, #11); use a supported adapter.
- The U-Boot A/B failover window is limited (Calculinux/meta-calculinux#169).
- An out-of-band overlayfs whiteout can hide a file (Calculinux/overlayfs#2);
  `ovl-restore` works around it.

## Verifying the download

Every published asset has a `.sha256` next to it:

```shell
sha256sum -c calculinux-bundle-luckfox-lyra-v1.0.0.raucb.sha256
```

`cup` verifies the bundle checksum against the mirror's `index.json` before it
installs anything.

## Reporting problems

- Issues: <https://github.com/Calculinux/meta-calculinux/issues>
- Documentation: <https://github.com/Calculinux/docs/issues>
- Include the output of `cat /etc/issue`, `rauc status` and
  `journalctl -b -p warning` when reporting a problem with an update.

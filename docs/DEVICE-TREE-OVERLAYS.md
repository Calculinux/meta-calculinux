# Device Tree Overlays for Calculinux

Calculinux can apply overlays in two ways:

- **Persistent (FIT-at-boot)**: list names in `/etc/device-tree-overlays.conf`, reboot. `merge-dt-overlays-boot` writes `/data/fit/zboot_merged_<slot>.img` for this RAUC slot. U-Boot prefers that FIT, then `/boot/zboot_merged.img`, then unmerged `zboot.img`.
- **Runtime (ConfigFS)**: apply a `.dtbo` now. Does not persist across reboot. Works for I2C-child overlays such as DS3231. Overlays that add new pinctrl groups need the FIT path (or unused groups already in the base DTB).

Compiled overlays ship in both `/boot/devicetree/` (FIT) and `/lib/firmware/overlays/` (ConfigFS). Package: `picocalc-dt-overlays`.

## Available Overlays

### DS3231 I2C RTC Module

**File**: `ds3231-rtc.dtbo`  
**Documentation**: [DS3231-RTC.md](DS3231-RTC.md)

Enables the Maxim DS3231 Real-Time Clock on I2C bus 2.

### I2C Bus 2 @ 100 kHz

**File**: `100khz-i2c.dtbo`

Reduces the I2C2 bus clock from 400 kHz to 100 kHz.

### Bitbanged I2C on GP4/GP5

**File**: `bitbang-i2c-gp45.dtbo`

Adds an independent `i2c-gpio` bitbang bus on the PicoCalc side header:
GP4 = SCL, GP5 = SDA (Lyra RMIO0/RMIO1, RK3506 GPIO0_A0/GPIO0_A1).
Registers as `/dev/i2c-4` at ~100 kHz. External 4.7k–10k pull-ups to
3V3 recommended. FIT-at-boot only: the overlay adds a new pinctrl
group, so a ConfigFS apply leaves the pins unconfigured.

### PCM5102A I2S DAC Module

**File**: `pcm5102a-i2s.dtbo`  
**Documentation**: [PCM5102A-I2S-DAC.md](PCM5102A-I2S-DAC.md)

Enables I2S audio output via the PCM5102A DAC on RMII1 test pads. Prefer FIT-at-boot (pinctrl groups).

### SX1262 LoRA Module (Meshtastic)

**File**: `sx1262-lora.dtbo`  
**Documentation**: [SX1262-LORA-MESHTASTIC.md](SX1262-LORA-MESHTASTIC.md)

GPIO bitbang SPI for the Waveshare SX1262 on RMII1 test pads. Prefer FIT-at-boot.

### u-blox NEO-M8N GPS Module

**File**: `neo-m8n-gps.dtbo`  
**Documentation**: [NEO-M8N-GPS.md](NEO-M8N-GPS.md)

Enables UART5 for the NEO-M8N on RMII1 test pads. Compatible with gpsd; can share pads with SX1262 for GPS-equipped Meshtastic nodes.

### LCD SPI @ 100 MHz

**File**: `lcd-spi-100mhz.dtbo`

Raises the ILI9488 display's SPI limit from 80 MHz to 100 MHz. With `clk_spi0` at 187.5 MHz, the SPI clock goes from 46.875 MHz to 93.75 MHz, roughly halving full-frame time (~28 → ~49 fps). This is well past Rockchip's documented 50 MHz, so it is off by default. FIT-at-boot only: the display driver reads its speed once at probe, so a ConfigFS apply has no effect.

## Persistent: merge for next boot

Use `sudo calculinux-config` → Hardware → Overlays to toggle entries, or edit
`/etc/device-tree-overlays.conf` by hand (one name or absolute `.dtbo` path per line):

```
ds3231-rtc
```

Reboot. `merge-dt-overlays-boot` rebuilds this slot’s FIT on `/data`. A RAUC update invalidates the updated slot’s merged FIT and the post-install handler rebuilds it right away from that slot’s new kernel, so the first boot after an update already carries your overlays. Overlays are resolved from the new slot’s filesystem first, then from the running system — overlays you added yourself live on the persistent `/data` overlay layer, which the newly installed rootfs does not contain. If the rebuild fails (or the update path bypasses the RAUC handler), the slot first boots `/boot/zboot_merged.img` (its own kernel, no user overlays) until the boot-time merge runs again.

Names resolve in `/etc/devicetree/`, then `/boot/devicetree/`, then `/lib/firmware/overlays/`.

Self-check (from the source tree):

```bash
bash meta-calculinux-distro/recipes-core/systemd/files/merge-dt-overlays-boot-check.sh
```

## Runtime: ConfigFS

```bash
mkdir -p /sys/kernel/config/device-tree/overlays/ds3231
cat /lib/firmware/overlays/ds3231-rtc.dtbo > /sys/kernel/config/device-tree/overlays/ds3231/dtbo
cat /sys/kernel/config/device-tree/overlays/ds3231/status
```

Writing the dtbo applies the overlay. ConfigFS apply does not persist.

## Creating New Overlays

Add `*-overlay.dts` under `devicetree-overlays/`, `overlays/`, or `luckfox-lyra/overlays/` in [picocalc-drivers](https://github.com/Calculinux/picocalc-drivers). Put new label references in `overlays/overlay-symbols.txt`. Bump `SRCREV` in `picocalc-drivers-source.inc`, and bump `PICOCALC_DRIVERS_BASE_VERSION` in the same file: `opkg` compares versions as strings, and a new `SRCREV` does not necessarily sort above the old one, so the device would keep the old driver package. `picocalc-dt-overlays` builds all of them.

## Kernel Support

- Selective `__symbols__` in the base DTB (kernel recipe) for ConfigFS and `fdtoverlay`
- `CONFIG_OF_OVERLAY=y` and `CONFIG_OF_CONFIGFS=y` (`dto.cfg`)
- ConfigFS patch: `0001-of-configfs-overlay-interface.patch`

## References

- [Linux overlay notes](https://www.kernel.org/doc/html/latest/devicetree/overlay-notes.html)
- [picocalc-drivers](https://github.com/Calculinux/picocalc-drivers)

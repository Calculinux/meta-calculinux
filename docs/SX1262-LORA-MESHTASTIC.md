# Waveshare SX1262HF LoRA Module for PicoCalc + Meshtastic

## Hardware Setup

### Module: Waveshare Core1262-868M SX1262HF
- **Frequency**: 868 MHz (also available: 433 MHz, 915 MHz)
- **Power**: 3.3V @ ~50mA active
- **SPI Interface**: Up to 10 MHz (will use 2 MHz bitbang)
- **Datasheet**: https://www.waveshare.com/wiki/Core1262-868M

### Pin Connections

```
PicoCalc Lyra              SX1262 Module
────────────────────────────────────────
GPIO3_B2 (Pin 30)  →  CLK
GPIO3_B5 (Pin 27)  →  MOSI
GPIO3_A6 (Pin 34)  →  MISO
GPIO3_B6 (Pin 26)  →  DIO1
GPIO1_D0 (Pin 115) →  BUSY
GPIO3_B0 (Pin 32)  →  CS / NSS
GPIO3_A7 (Pin 33)  →  RESET
GND                →  GND
3.3V               →  VCC
```

> **Important:** CS must be driven by a GPIO. Tying CS to GND does not work:
> the SX1262 starts every SPI transfer on an NSS falling edge and processes
> the command on the rising edge (Datasheet §8.2/§10.2). With CS fixed low
> the chip never responds and initialization fails with `-2`
> (`RADIOLIB_ERR_CHIP_NOT_FOUND`).

### RESET Pin Handling

The SX1262 `NRESET` pin is active-low. Meshtastic's RadioLib stack performs a
hardware reset during initialization (holds the pin low for ~1 ms, then
high), so it must be connected to a GPIO rather than tied high. A pull-up
resistor to 3.3 V is optional and harmless; do not tie RESET to GND.
If `Reset:` is omitted from the YAML, the pin stays `RADIOLIB_NC` and
RadioLib's pin toggles are no-ops, so the chip gets no hardware reset pulse
(that only works if RESET is held high externally and the chip is already
responsive). Connect RESET to a GPIO.

### RF Switch Control

The SX1262 module includes automatic RF switching. Configuration:
- **DIO2_AS_RF_SWITCH: true** in Meshtastic config enables internal control
- **DIO2** pin controls the switch mode (optional hardware control)
- Tie **RXEN** and **TXEN** to GND for default RX mode, or control via DIO2

## Bitbang SPI Performance

### Why Software SPI Works

| Metric | Value | Impact |
|--------|-------|--------|
| ARM CPU Clock | 100 MHz | Fast GPIO toggle |
| Target SPI Speed | 2 MHz | Bitbang capable |
| LoRA Air Interface | ~1 second | SPI not the bottleneck |
| Data Rate | 50 kbps max | Plenty of margin |

**Calculation:** At 100 MHz CPU, minimum GPIO toggle time is ~10 ns. A 2 MHz SPI clock needs 250 ns per bit-period, which is achievable with ample headroom for software overhead.

### Performance Expectations

- **SPI Throughput**: ~2 Mbps (bitbang at 2 MHz, 1 data bit per clock)
- **Typical SPI Transaction**: 50-100 bytes @ 2 MHz = 200-400 microseconds
- **Meshtastic Operation**: Fully functional, no noticeable lag
- **Real-world Bottleneck**: LoRA air interface (1-10 second packet times)

## Meshtastic Configuration

Shipped Meshtastic samples (Luckfox Pico modules, not this PicoCalc wiring) live in
`meta-meshtastic/recipes-connectivity/meshtasticd/files/config.d/` and install to
`/etc/meshtasticd/available.d/`. Enable a sample by linking it into `/etc/meshtasticd/config.d/`.

The shipped profile is
`/etc/meshtasticd/available.d/lora-lyra-picocalc-waveshare-sx1262.yaml`.
For the Waveshare wiring above, copy it into `/etc/meshtasticd/config.d/`:

```yaml
Lora:
  Module: sx1262
  DIO2_AS_RF_SWITCH: true
  DIO3_TCXO_VOLTAGE: true
  spidev: spidev3.0
  spiSpeed: 2000000
  gpiochip: 3
  IRQ: 14           # GPIO3_B6 (DIO1)
  Busy:
    pin: 56         # gpiochip1*32 + line 24
    gpiochip: 1     # GPIO1_D0
    line: 24
  CS:
    pin: 104        # gpiochip3*32 + line 8
    gpiochip: 3     # GPIO3_B0
    line: 8
  Reset:
    pin: 103        # gpiochip3*32 + line 7
    gpiochip: 3     # GPIO3_A7
    line: 7
```

Every map-form GPIO entry (`Busy`, `CS`, `Reset`) **must include `pin`**.
Portduino uses it as the index into its GPIO table and as RadioLib's pin id
(actual hardware access uses `gpiochip` + `line` via libgpiod); omitting it
leaves `pin` at `RADIOLIB_NC`, which crashes during GPIO bind with
`getPinNum 255 isn't smaller than max ...`. The numbers below follow the
Linux global GPIO numbering on RK3506 (`gpiochip * 32 + line`).

### GPIO Mapping (for the wiring above)

`gpiochip` 3 is bank 3; line = group*8+X (A=0, B=1, …). Busy is on gpiochip 1.

| Pin | yaml | Function |
|-----|------|----------|
| GPIO3_B2 | gpiochip 3, CLK: 10 | SPI Clock |
| GPIO3_B5 | gpiochip 3, MOSI: 13 | SPI MOSI |
| GPIO3_A6 | gpiochip 3, MISO: 6 | SPI MISO |
| GPIO3_B6 | gpiochip 3, IRQ: 14 | DIO1 |
| GPIO1_D0 | gpiochip 1, Busy line: 24, pin: 56 | Busy |
| GPIO3_B0 | gpiochip 3, CS line: 8, pin: 104 | CS / NSS |
| GPIO3_A7 | gpiochip 3, Reset line: 7, pin: 103 | RESET |

## Assembly Instructions

### 1. Prepare the Module

```bash
# Check module orientation - antenna connector should face outward
# Verify all pins are straight and not bent
```

### 2. Solder Test Pad Connections

Wire the 6 signal pins to the test pads:
- Use 24-28 AWG wire for reliability
- Keep traces short (under 5cm if possible)
- Twist CLK + MOSI together (reduce EMI)
- Separate MISO from CLK/MOSI if possible

### 3. RESET Pin (Important!)

Connect the SX1262 RESET pin to GPIO3_A7 (Pin 33). An optional 10 kΩ pull-up
to 3.3 V is fine, but do not leave RESET floating or tied to GND.

### 4. Chip Select

**CS / NSS must be driven by a GPIO:**

```
[CS pin] ── [GPIO3_B0 / Pin 32 test pad]
```

Do not tie CS permanently to GND — the SX1262 needs NSS low/high edges around
every SPI transaction. Configure `CS:` in the YAML as shown above.

### 5. Power and Ground

- Connect **VCC** to any **3.3V test pad**
- Connect **GND** to any **GND test pad** (multiple connections recommended)
- Add **10µF decoupling capacitor** near VCC pin

### 6. RF Connections

- **Antenna**: Connect to ANT connector
- **RXEN**: Tie to GND (RX default)
- **TXEN**: Tie to GND (or control via GPIO if desired)
- **DIO2**: Module-internal RF switch (`DIO2_AS_RF_SWITCH`); GPIO1_D0 is Busy, not DIO2

## Software Setup

### 1. Build with Meshtastic Support

```bash
cd calculinux-build
./meta-calculinux/kas-container build ./meta-calculinux/kas-luckfox-lyra-bundle.yaml
```

### 2. Deploy Device Tree Overlay

The overlay should be compiled and installed in the image:
```
/boot/devicetree/sx1262-lora.dtbo
```

### 3. Enable Overlay (default: merged for next boot)

Add `sx1262-lora` to `/etc/device-tree-overlays.conf`, then reboot. Calculinux will merge overlays
into the boot DTB/FIT for the **next boot**.

### 4. Apply Overlay at Runtime (developer option)

```bash
ssh pico@192.168.7.2
mkdir -p /sys/kernel/config/device-tree/overlays/sx1262
cat /boot/devicetree/sx1262-lora.dtbo > \
    /sys/kernel/config/device-tree/overlays/sx1262/dtbo
cat /sys/kernel/config/device-tree/overlays/sx1262/status   # expect: applied
```

If you see `rockchip-pinctrl ... unable to find group for node sx1262-pins`, use the merged-boot workflow
and reboot, or use the runtime-friendly overlay `sx1262-lora-runtime.dtbo`.

## Meshtastic setup

### 1. Enable the daemon and load the radio profile

The `meshtasticd` and `meshtastic-cli` packages are in the opkg feed (not
baked into the image). Install them first; the service ships disabled and
the PicoCalc SX1262 profile is under `available.d`:

```bash
sudo opkg update
sudo opkg install meshtasticd meshtastic-cli
sudo cp /etc/meshtasticd/available.d/lora-lyra-picocalc-waveshare-sx1262.yaml \
        /etc/meshtasticd/config.d/
sudo systemctl enable meshtasticd
sudo systemctl restart meshtasticd
journalctl -u meshtasticd -f
```

Successful startup logs `SX126x init result 0`, `sx1262 init success`, and
`API server listen on TCP port 4403`. Verify with the CLI:

```bash
meshtastic --host 127.0.0.1 --info
```

The overlay creates `/dev/spidev3.0`, which the shipped profile uses. If
another SPI overlay changes the bus numbering, update `spidev:` in the copied
profile to match and restart the daemon.

Set your radio region before using the radio (replace `US` with your region
code):

```bash
meshtastic --host 127.0.0.1 --set lora.region US
```

### 2. Install and run Contact (TUI)

Contact is in the opkg feed (not baked into the image):

```bash
sudo opkg update
sudo opkg install contact
contact --host 127.0.0.1
```

With no arguments Contact first tries serial and then localhost TCP. Commands
including `--settings` and `--host` remain available while the TUI is closed.

For the PicoCalc's small display, enable **single-pane mode** either in the UI:

- Settings (`` ` `` or F12) → App Settings → **Single pane mode** → `True`

or in Contact's `config.json` (`"single_pane_mode": "True"`). The file lives
next to the installed package; print its path with:

```bash
python3 -c 'import contact.ui.default_config as c; print(c.json_file_path)'
```

### 3. Enable public MQTT (direct mode)

meshtasticd can connect directly to `mqtt.meshtastic.org`; no phone proxy is
needed. Three settings are required — MQTT enabled, **client proxy off**, and
at least one channel with `downlink` (or `uplink`) enabled, because the firmware
disables MQTT completely without one of those:

```bash
meshtastic --host 127.0.0.1 --set mqtt.enabled true
meshtastic --host 127.0.0.1 --set mqtt.proxy_to_client_enabled false
meshtastic --host 127.0.0.1 --ch-index 0 --ch-set downlink_enabled true
# optional: also publish your local LongFast traffic to the public broker
# meshtastic --host 127.0.0.1 --ch-index 0 --ch-set uplink_enabled true
sudo systemctl restart meshtasticd
```

Notes:

- `proxy_to_client_enabled` tells the daemon to wait for a client (typically
  the phone app) to relay MQTT messages. Contact is a local client and does
  not proxy MQTT, so leave this `false` on a networked meshtasticd.
- Region (e.g. `US`) must be set; it selects the MQTT topic root
  (`msh/US/...`).
- With `downlink` enabled, nodes heard via MQTT populate the local NodeDB and
  therefore appear in Contact. Verify:

```bash
journalctl -u meshtasticd -f | grep -i mqtt   # "Received MQTT topic ..."
meshtastic --host 127.0.0.1 --info           # nodedbCount grows
```

Restart Contact if it was already open so it reloads the larger node list.
Some public-broker packets without a channel hash log
`No suitable channel found for decoding, hash was 0x0!`; valid LongFast
packets still decode and populate nodes.

## Troubleshooting

### Module Not Detected

```bash
# Check kernel device tree
dtc -I fs /sys/firmware/devicetree/base > /tmp/dt.dts
grep -i "sx1262\|lora" /tmp/dt.dts

# Check GPIO pins are exported
ls -la /sys/class/gpio/ | grep gpio[0-9]

# Verify Meshtastic config (edit a sample from available.d to match this wiring)
ls /etc/meshtasticd/available.d/
ls /etc/meshtasticd/config.d/
```

### SPI Communication Issues

```bash
# Test SPI bitbang manually (if pins are accessible)
cd /sys/class/gpio

# Export CLK pin
echo 106 > export

# Toggle CLK to verify GPIO is functional
echo out > gpio106/direction
echo 1 > gpio106/value
echo 0 > gpio106/value

# If this works, SPI bitbang should work
```

### Intermittent Packet Loss

- **Reduce SPI speed** (change spiSpeed to 1000000 in config)
- **Check wiring quality** (solder joints, wire gauge)
- **Improve antenna placement** (elevate, away from ground plane)
- **Add shielding** if needed (wrap module in foil, keep away from power traces)

### RESET Pin Issues

If the module fails to initialize:
1. Verify RESET is connected to GPIO3_A7 (not floating or tied low)
2. Verify the YAML has a `Reset:` entry with a `pin:` field
3. Check for shorts to GND
4. Try adding the optional 10 kΩ pull-up to 3.3 V

## References

- **Waveshare Documentation**: https://www.waveshare.com/wiki/Core1262-868M
- **SX1262 Datasheet**: Contact Semtech or check Waveshare site
- **Meshtastic Docs**: https://meshtastic.org/
- **GPIO Bitbang Performance**: Standard for embedded systems at 2 MHz

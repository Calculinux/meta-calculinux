# Meta Calculinux Meshtastic Layer

This layer provides recipes for building the Meshtastic native daemon and its supporting utilities.

## Provided recipes

- `meshtasticd`: Builds the Meshtastic Linux daemon from the upstream firmware Portduino environment using PlatformIO.
- `python3-platformio`: Host and target builds for the PlatformIO core tooling required to build `meshtasticd`.

## Adding the layer

Add this layer to your `bblayers.conf` alongside the other Calculinux layers, for example:

```
BBLAYERS += "${TOPDIR}/../meta-calculinux/meta-meshtastic"
```

Ensure the dependencies listed in `conf/layer.conf` (core layers plus Python support from meta-python/meta-openembedded) are present in your build configuration.

## Notes

- `meshtasticd` builds the upstream `[env:buildroot]` environment
  (`variants/native/portduino-buildroot`), which consumes the `TARGET_*`
  toolchain variables the recipe exports. The `platform-native` package is
  fetched by BitBake at the revision upstream pins in
  `variants/native/portduino.ini` and pre-seeded into PlatformIO's platforms
  directory (with the `.piopm` descriptor PlatformIO requires); the remaining
  PlatformIO library/framework dependencies are still downloaded from the
  network during `do_compile` until they are mirrored explicitly.
- The optional `avahi` PACKAGECONFIG flag enables Avahi advertisement support. The upstream experimental web interface is not packaged: it requires libulfius/liborcania/libyder, which no enabled layer provides.

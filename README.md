# ACustom 4 Vic's

Client-side Fabric add-on for Vic's Point Blank on Minecraft 1.21.1.

## Version 1.0.8

- Fixes a world-load crash caused by loading a helper class from the reserved Mixin package.
- Moves Point Blank gun detection into a regular compatibility package, outside the Mixin package.
- Keeps slider synchronization and configuration saving.
- Weapon FOV is applied only to the held item's first-person render matrix.
- The world camera FOV is not modified.
- Keeps X/Y/Z position and weapon scale controls.
- Press **O** to open the settings screen.

### Weapon FOV behavior

90 is the neutral value. Lower values enlarge the held item; higher values shrink it. This is a local item-render transform and does not change the camera FOV.

## Build

Requires Java 21 and Gradle 8.10.2 or compatible.

```bash
gradle build
```

The build produces the mod JAR and a sources JAR in `build/libs/`.

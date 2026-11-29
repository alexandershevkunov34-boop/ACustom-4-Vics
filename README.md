# ACustom 4 Vic's

Client-side Fabric add-on for Vic's Point Blank on Minecraft 1.21.1.

## Version 1.0.9

- Fixes a world-load crash caused by loading a helper class from the reserved Mixin package.
- Moves Point Blank gun detection into a regular compatibility package, outside the Mixin package.
- Removes the misleading Weapon FOV slider: the previous implementation only scaled the held item and was not a true weapon FOV control.
- Keeps X/Y/Z position and weapon scale controls.
- Keeps slider synchronization and configuration saving.
- Press **O** to open the settings screen.

Old configuration files remain compatible; the obsolete `fov` value is ignored.

## Build

Requires Java 21 and Gradle 8.10.2 or compatible.

```bash
gradle build
```

The build produces the mod JAR and a sources JAR in `build/libs/`.

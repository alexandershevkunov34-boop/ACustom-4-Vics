# ACustom 4 Vic's

Client-side Fabric add-on for Vic's Point Blank on Minecraft 1.21.1.

## Version 1.0.7

- Fixes slider synchronization: values update the configuration while dragging.
- Saves settings when using **Save & close** or closing the screen with Escape.
- Weapon FOV is applied only to the held item's first-person render matrix.
- The world camera FOV is no longer modified.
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

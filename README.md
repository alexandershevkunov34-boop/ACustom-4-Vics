# ACustom 4 Vic's

Client-side Fabric add-on for Vic's Point Blank on Minecraft 1.21.1.

## Version 1.1.0

- Press **O** to open a compact settings panel in the top-right corner without pausing the game.
- The panel contains X/Y/Z weapon position and weapon scale sliders.
- Keeps the original slider appearance while expanding the adjustment ranges:
  - X: -3.0 to 3.0
  - Y: -3.0 to 3.0
  - Z: -4.0 to 4.0
  - Scale: 0.10 to 4.00
- Includes Reset and Close buttons; settings are saved when the panel closes.
- Keeps compatibility with older config files; the obsolete `fov` value is ignored.

## Build

Requires Java 21 and Gradle 8.10.2 or compatible.

```bash
gradle build
```

The build produces the mod JAR and a sources JAR in `build/libs/`.

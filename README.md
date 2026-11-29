# ACustom 4 Vic's

Client-side Fabric add-on for Vic's Point Blank on Minecraft 1.21.1.

## Version 1.2.5

- Press **O** to open the compact settings panel without pausing the game.
- Adjust first-person item X/Y/Z position and scale with the existing sliders.
- Press **M** to toggle optional ambient mist made from vanilla cloud particles.
- Ambient mist is a standalone decorative world effect. It does not depend on held items, weapon state, or gameplay actions.
- The mist setting is saved in `config/acustom4vics.json` and is disabled by default.

## Build

Requires Java 21 and Gradle 8.10.2 or compatible.

```bash
gradle build
```

The build produces the mod JAR and a sources JAR in `build/libs/`.

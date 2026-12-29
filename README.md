# Quality of Craft (Fabric)

Version 1.3.0, for Minecraft 1.21.11 and 26.1 to 26.4.1.

Build with Java 21 and Gradle 9.2+: `gradle build` (jar ends up in `build/libs/`).
Or push to GitHub and run the "build" workflow under Actions.

That project is for 1.21.11. The one in `26/` is for 26.1 and newer: Java 25, Gradle 9.9+,
`cd 26 && gradle build -Pmc=26.4.1`. What differs between those versions is in `26/compat/`.

Uses Yarn names (Mojang's in `26/`). Code is in `src/main/java/com/qualityofcraft/`:
- `QualityOfCraft.java` keybinds and startup
- `MenuScreen.java` the menu
- `MenuAnimation.java` how the menu and blur come and go
- `Theme.java` menu font and colors, and `Shade.java` which color goes where
- `MenuButton.java` the title screen and pause menu button
- `Updates.java` looks for a new version when the game starts, and `NewsButton.java` tells you about it on the title screen
- `Toast.java` the message at the top when you use a module's key
- `EnabledList.java` the modules that are on, in the corner of the screen, and your status effects
- `ColorMixer.java` the page for mixing any color
- `ModuleList.java` the names you gave modules, and your favorites
- `Friends.java` the players you've added as friends
- `Freecam.java` the Freecam module
- `Speed.java` the Speed module
- `AutoStep.java`, `Fly.java`, `Jesus.java`, `NoFallDamage.java`, `AutoSwing.java`, `Critical.java`,
  `AirJump.java`, `SpeedMine.java`, `PacketMine.java`,
  `XRay.java`, `Reach.java`, `Hitboxes.java`, `AutoTotem.java`, `KillAura.java`, `AimAssist.java`,
  `BlockEsp.java`, `Tracers.java`, `Esp.java`, `LongJump.java`, `JumpPower.java`, `AntiHunger.java`, `ToggleSneak.java`, `Spectate.java` and `Blink.java`, the other modules
- `Config.java` saved settings, `Setting.java` their limits, and `Profiles.java` the profiles
- `mixin/` hooks for the camera, mouse look and blocking clicks


# Quality of Craft

A client-side Fabric mod with quality of life features, all in one menu.

![The Quality of Craft menu](docs/menu.png)

Version 1.3.0, for Minecraft 1.21.11 and 26.1 to 26.4.1.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) and put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder.
2. Download the jar for your Minecraft version from the [latest release](https://github.com/spawndotenter/Quality-of-Craft/releases/latest) and put it in there too. Delete any older one.
3. Start the game and press `~` to open the menu. There's also a button for it on the title screen and in the pause menu.

1.21.11 needs Java 21 or newer, and 26.1 and up need Java 25. The Minecraft launcher comes with the right one.

The only official places to get this mod are this page and [spawndotenter.men](https://spawndotenter.men/QoC).

## Using the menu

- Click a module to turn it on or off, and its gear for settings and a keybind.
- Right-click a module to favorite or rename it.
- **Theme** changes the font, colors and size, and how the list of enabled modules looks.
- **Config** has the animations, what to hide, and the key that opens the menu.
- **Friends** are left alone by Kill Aura, Aim Assist and Auto Swing.
- **Profiles** saves up to 20 setups to switch between.

| Key | |
|---|---|
| `~` | Open the menu |
| `F8` | Freecam |
| `G` | Speed |
| `N` | Aim Assist |
| `X` | X-Ray |
| `Q` / `E` | Previous / next player in Spectate |

The other modules have no key until you pick one.

## Modules

**Movement**

| Module | What it does |
|---|---|
| Speed | Move at a speed you pick, or that much faster than normal |
| Fly | Fly like in creative |
| Auto Step | Walk straight up one-block ledges |
| Jesus | Walk on water and lava |
| Air Jump | Jump again in the air |
| Long Jump | Jump farther |
| Jump Power | Jump higher |
| No Fall Damage | Falling never hurts you |
| Toggle Sneak | Always sneak, even in menus |
| Anti-Hunger | Lose hunger slower |
| Blink | The server doesn't see you move until you turn it off |

**Combat**

| Module | What it does |
|---|---|
| Kill Aura | Attacks everything on your lists that's in range |
| Aim Assist | Turns you toward the closest target on your list |
| Auto Swing | Attacks what you aim at each time your weapon is charged |
| Critical | Makes melee hits critical |
| Reach | Reach further than normal |
| Hitboxes | Your aim still counts a little outside the entities you pick |
| Auto Totem | Holds a totem in your offhand, always or when you're in danger |

**Seeing**

| Module | What it does |
|---|---|
| Freecam | Fly the camera while you stay still |
| Spectate | See what the players around you see |
| X-Ray | Makes every block invisible except ores |
| Block ESP | Highlights the blocks you pick through walls |
| ESP | Outlines the entities you pick, even through walls |
| Tracers | Draws a line to the entities you pick |

**Mining**

| Module | What it does |
|---|---|
| Speed Mine | Mine faster |
| Packet Mine | Click blocks to queue them for mining |

Servers have their own limits, so some modules do less there than in singleplayer. Check a server's rules before using these on it.

## Building

The project in this folder is for 1.21.11: Java 21 and Gradle 9.2+, `gradle build`. The jar ends up in `build/libs/`.

The one in `26/` is for 26.1 and newer: Java 25 and Gradle 9.9+, `cd 26 && gradle build -Pmc=26.4.1`.
What differs between those versions is in `26/compat/`.

Or push to GitHub and run the "build" workflow under Actions.

<details>
<summary>Where things are in the code</summary>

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

</details>

# celeste-updated: Celeste for Paper, Purpur and Fabric on Minecraft 26.2+

Shooting stars, falling stars and meteor showers for your Minecraft server. Server-side only: players join with an unmodified client.

This is an unofficial continuation of [Celeste](https://github.com/IdreesInc/Celeste) by Idrees ([IdreesInc](https://github.com/IdreesInc)), modified by jaredlyon. It is not affiliated with or endorsed by the original author. Like the original, it is licensed under the [GNU GPL v3](LICENSE).

| Minecraft | Paper / Purpur | Fabric |
|---|---|---|
| 26.4 | [v3.0-paper](https://github.com/jaredlyon/celeste-updated/releases/tag/v3.0-paper) | [v3.0-fabric-26.4](https://github.com/jaredlyon/celeste-updated/releases/tag/v3.0-fabric-26.4) |
| 26.3 | [v3.0-paper](https://github.com/jaredlyon/celeste-updated/releases/tag/v3.0-paper) | [v3.0-fabric-26.3](https://github.com/jaredlyon/celeste-updated/releases/tag/v3.0-fabric-26.3) |
| 26.2 | [v3.0-paper](https://github.com/jaredlyon/celeste-updated/releases/tag/v3.0-paper) | [v3.0-fabric-26.2](https://github.com/jaredlyon/celeste-updated/releases/tag/v3.0-fabric-26.2) |

One Paper jar covers every version in the table, and it also runs on Purpur. Fabric needs the jar built for your Minecraft version. Every jar needs Java 25 and is tested on a fresh server for each platform and version before release. Each release page lists the SHA-256 and what was verified.

**Update check:** at startup, on `/celeste reload` and every 24 hours, Celeste asks `api.github.com` whether a newer build exists for your platform (and, on Fabric, your Minecraft version). If one does, it says so in the server log and to ops when they join. Nothing is downloaded. Set `check-for-updates: false` in the config to turn it off.

## What changed from the original
- Runs on Paper and Purpur 26.2+ and on Fabric 26.2, 26.3 and 26.4. The Fabric version has every feature of the Paper one.
- The Spigot update check is replaced by the GitHub check above. bStats metrics are removed.
- Loot tables are spawned with `execute in <world>` instead of a temporary armor stand marker.
- Version 3.0. Commands, permissions, config keys and defaults are unchanged, so an existing `plugins/Celeste/config.yml` keeps working.

## Installation
- **Paper / Purpur:** put `Celeste-3.0-paper.jar` in `plugins/` and restart. The config is `plugins/Celeste/config.yml`.
- **Fabric:** put `Celeste-3.0-fabric-<version>.jar` and [Fabric API](https://modrinth.com/mod/fabric-api) in `mods/` and restart. The config is `config/celeste/config.yml`. Optionally add [fabric-permissions-api](https://github.com/lucko/fabric-permissions-api) (for example with LuckPerms) to control the commands with the permission nodes below; without it they need op level 2.

## Building
Needs JDK 25. `./gradlew build` writes every jar to `target/`. Modules: `common` holds the star logic and config, `paper` the plugin, and `fabric/` the mod sources that each `fabric-26.x` module builds against its own Minecraft version.

---

## Features
- Add shooting stars to the night sky, with configurable frequency
- Find rare falling stars that deliver precious materials in a sparkling package
- Watch meteor showers that occur every new moon, increasing the rate of shooting and falling stars

![Shooting stars and a falling star in the corner](/images/meteor_shower.gif)

Inspired by the shooting stars from Animal Crossing and the falling stars from Breath of the Wild. The original author's [overview video](https://www.youtube.com/watch?v=TXdrECjVTiU) and [Discord](https://discord.gg/6yxE9prcNc) cover upstream Celeste, not this fork.

### Shooting stars
Shooting stars occur once every 10 seconds by default (6 times a minute), but due to how large the area around a player is, you would usually only see one every few minutes unless you were stargazing. They have no functional purpose and are only there to sparkle and look pretty.
To more accurately emulate real world meteors, these virtual shooting stars vary in speed, length, and can even break up into multiple parts while burning up!

![Falling star](/images/falling_star_close.gif)

### Falling stars
Inspired by the star fragments from The Legend of Zelda: Breath of the Wild, these rare stars fall from the sky only once or twice a night! They are marked by a streak of light and resonating sound as they fall towards the earth, and once they land the stars spark and sizzle for 10 seconds by default to help players find them. They can be easy to miss, with players only knowing one has fallen by the distinctly resonating sound they make on impact. But if a player is lucky enough to find one, they may receive a rare treasure as well as some experience! This loot is completely customizable, see below.

## In-Depth Functionality
Shooting stars and falling stars spawn on a per-world basis. This means that the number of players in a world does not affect the spawning rate. When either type of star is given a chance to spawn, Celeste picks a random player within that world and centers the spawn in a large radius around them, to avoid sending stars to unloaded chunks where they would never be found.
Additionally, the worlds that shooting and falling stars can spawn in must meet the following conditions:
- Must have players in the world currently
- Must be nighttime (between 13000 and 23000 in game time by default, but this can be configured)
- Must be clear weather (no rain or snow)
- Will not spawn in the nether or end (or any world that is not overworld-type) unless that world has an entry in `world-overrides`

## Configuration
A config file with the defaults below is created on first start. A file created by an older version may lack keys added later; missing keys use these defaults, and you can copy any line from here into your file.
### Defaults
``` yaml
# Whether to check GitHub for a newer build at startup, on reload and every 24 hours (nothing is downloaded)
check-for-updates: true
# Whether to spawn shooting stars or not
shooting-stars-enabled: true
# Whether to spawn falling stars or not
falling-stars-enabled: true
# When to begin spawning shooting and falling stars
begin-spawning-stars-time: 13000
# When to stop spawning shooting and falling stars
end-spawning-stars-time: 23000
# The average number of shooting stars to create per minute for each world
shooting-stars-per-minute: 6
# The minimum y level where a shooting star can spawn
shooting-stars-min-height: 130
# The "maximum" y level where a shooting star can spawn
# Note that shooting stars will always spawn at least 50 blocks above a player which can overrule this limit
shooting-stars-max-height: 160
# The average number of falling stars to create per minute for each world
falling-stars-per-minute: 0.2
# The maximum distance around a player within which a falling star may spawn
falling-stars-radius: 75
# Whether falling stars should play a sound when falling
falling-stars-sound-enabled: true
# The volume at which falling star sounds should play
# Note that this maxes out at 1.0, with anything more increasing range by a factor of ~15 blocks per step
falling-stars-volume: 6
# How many ticks a falling star should spark for once it has landed (20 ticks is a second)
falling-stars-spark-time: 200
# How many experience points (not levels) to provide from catching a falling star
falling-stars-experience: 100
# The possible loot from a falling star, and the weighted chance of each item appearing
falling-stars-loot:
  diamond: 60
  emerald: 20
  fire_charge: 20
# Whether to have meteor showers on nights with a new moon, increasing the spawn rates
new-moon-meteor-shower: true
# The number of shooting stars to create per minute during meteor showers
shooting-stars-per-minute-during-meteor-showers: 15
# The number of falling stars to create per minute during meteor showers
falling-stars-per-minute-during-meteor-showers: 0.3
# The message shown to whoever runs /shootingstar
shooting-stars-summon-text: "Make a wish!"
# The message shown to whoever runs /fallingstar
falling-stars-summon-text: "Make a wish!"
# Log every star and loot drop
debug: false
```
### Falling Star Loot
Falling stars drop loot wherever they fall, and spark for 10 seconds (200 ticks) by default to show their location. The loot they drop is randomly selected from the loot list in the config, with each item being given a weight. For instance, in the default config, there is a 60% chance for a diamond, 20% for an emerald, and 20% for a fire_charge. Experience also drops from falling stars, 100 points (not levels) by default.

**You have the option of defining a simple list of items in the config or using Minecraft's built-in [loot table](https://minecraft.wiki/w/Loot_table) system.** The config-based loot system is simpler as it doesn't require data packs, but it is limited to one item at a time and cannot produce items with components attached. For more advanced loot, use loot tables. Both kinds of loot can be configured at the same time, in which case both drop.

#### Simple Config-Based Loot

Add the `falling-stars-loot` attribute to your config and list each item you want with its weight. **Item names are Minecraft item ids** such as `diamond` or `fire_charge` (on Paper these are the [Material](https://jd.papermc.io/paper/org/bukkit/Material.html) names). Unknown names are skipped with an error in the log. Only one item spawns at a time; for more items or items with components, use loot tables.

Here is an example of a custom config-based loot configuration:

``` yaml
falling-stars-loot:
  nether_star: 0.05
  apple: 33
  blaze_spawn_egg: 33
  blue_orchid: 33
```

#### Loot Tables

Using Minecraft's built-in loot table feature, you can fully customize the type of items dropped, the number of items, and their components. Loot tables come from data packs, and [this](https://misode.github.io/loot-table/) generator makes them easier to write. Thanks to [@Trico-Everfire](https://github.com/Trico-Everfire) for this feature's inclusion in the original plugin.

Here is an example of how to use a built-in loot table for the falling star drops:

``` yaml
falling-stars-loot-table: "minecraft:chests/simple_dungeon"
```

### Custom World Settings

To use different settings for particular worlds, add a `world-overrides` section to your config. **On Paper the keys are world names** (`world`, `world_nether`, ...). **On Fabric the keys are dimension ids** (`minecraft:overworld`, `minecraft:the_nether`, `minecraft:the_end`, or a modded dimension id; quote them, since they contain a colon). For example, on Paper:

``` yaml
falling-stars-spark-time: 200
falling-stars-experience: 100
falling-stars-loot:
  diamond: 60
  emerald: 20
  fire_charge: 20
# These settings override the above global settings for the specified worlds
world-overrides:
  some_world:
    falling-stars-enabled: false
  another_world:
    falling-stars-loot-table: "minecraft:chests/simple_dungeon"
    falling-stars-experience: 300
```

The same on Fabric, with stars also enabled in the nether:

``` yaml
world-overrides:
  "minecraft:overworld":
    falling-stars-enabled: false
  "minecraft:the_nether":
    falling-stars-loot-table: "minecraft:chests/simple_dungeon"
    falling-stars-experience: 300
```

In these examples, falling stars are disabled in the first world, and the second uses a loot table instead of the simple loot list. A world that overrides either kind of loot inherits neither from the global settings. Worlds not listed in `world-overrides` follow the global settings, or the built-in defaults for keys missing from the file.

## Commands
**/shootingstar [player]** summons a shooting star in the sky directly above the player. If no player is given, spawns one above the summoner.  
*Permission: celeste.shootingstar*

**/fallingstar [player]** summons a falling star directly above the player. If no player is given, spawns one above the summoner.  
*Permission: celeste.fallingstar*

**/celeste reload** reloads the config file, recalculates the falling star loot, and checks for updates (if enabled)  
*Permission: celeste.reload*

**/celeste info** displays the version and whether shooting stars, falling stars, and meteor showers are enabled  
*Permission: celeste.info*

`celeste.*` grants all four. On Paper they default to ops. On Fabric they are checked through fabric-permissions-api when it is installed, otherwise they need op level 2.

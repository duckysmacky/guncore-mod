<p align="center">
  <img src="media/title_blueprint.png" alt="Guncore" width="640">
</p>

![Minecraft 1.20.1](https://img.shields.io/badge/Minecraft-1.20.1-green)
![Forge](https://img.shields.io/badge/Loader-Forge-orange)
[![Version](https://img.shields.io/github/v/release/duckysmacky/guncore-mod?include_prereleases&label=version)](https://github.com/duckysmacky/guncore-mod/releases)
[![CurseForge](https://img.shields.io/badge/CurseForge-Guncore-F16436?logo=curseforge)](https://www.curseforge.com/minecraft/mc-mods/guncore)
[![Modrinth](https://img.shields.io/modrinth/dt/guncore?logo=modrinth&label=Modrinth&color=00AF5C)](https://modrinth.com/mod/guncore)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

Guncore is a Forge mod adding a game-control layer for gun PVP servers. It adds no guns or items: it manages the game around the ones from your other mods, referenced by item ID.

This is the **1.20.1** branch. The 1.12.2 version is on the [`1.12.2`](https://github.com/duckysmacky/guncore-mod/tree/1.12.2) branch, with the same features.

## Features

- FFA, Team Deathmatch and Hostage rounds with time, lives or kill-target win conditions
- Loadouts from premade kits or build-a-class, with optional rarity score limits
- Teams, spawnpoints, map locations, HUD sidebar and scoreboard
- Persistent player profiles and server leaderboards (SQLite)
- In-game menu, and data-driven JSON config that reloads without a restart

Works with any 1.20.1 weapon mod. [TACZ](https://www.curseforge.com/minecraft/mc-mods/timeless-and-classics-zero) and [Vic's Point Blank](https://www.curseforge.com/minecraft/mc-mods/vics-point-blank) are supported natively and are optional.

## Documentation

Setup, configuration and commands are in the **[wiki](https://github.com/duckysmacky/guncore-mod/wiki)**. Start with [Getting Started](https://github.com/duckysmacky/guncore-mod/wiki/Getting-Started). A config from a real server is in [`example_config/`](example_config).

## Download

Get the jar from [Modrinth](https://modrinth.com/mod/guncore) or [CurseForge](https://www.curseforge.com/minecraft/mc-mods/guncore). It goes on both the server and the client, in the same version.

## Building

Requires JDK 17.

```sh
./gradlew build       # jar in build/libs/ (the one without -slim)
./gradlew runClient   # dev client
./gradlew runServer   # dev server
```

## License

[GPL-3.0](LICENSE)

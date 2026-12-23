![Guncore](https://raw.githubusercontent.com/duckysmacky/guncore-mod/1.12.2/media/title_blueprint.png)

**Run gun PVP matches on your Minecraft server.** Rounds, teams, loadouts and stats, all from one in-game menu.

Guncore is for server owners and event hosts who already have weapon mods they like. It adds **no guns of its own**.

## About and features

Guncore adds support for hosting custom gun-based PVP events on your server by providing a foundational framework. It's built for the gun-PVP styled modpacks and servers, sitting on top of a other mods for the actual items.

- **Game modes:** Free For All, Team Deathmatch and Hostage
- **Win by** time, lives or kill target
- **Loadouts:** ready-made kits, or build-a-class where players pick guns, attachments, gear and armor
- **Balance:** optional rarity points that limit how strong a loadout can be
- **Stats:** player profiles and server leaderboards
- **Easy control:** press **M** for the menu, and edit simple JSON files that reload without a restart

Guncore itself doesn't add any guns or items - it manages the game around them (rounds, kits, loadouts, kills/deaths/lives, teams) and expects guns, ammo, armor, gadgets and other items to come from whichever mods you use, referenced in the catalog by their item registry IDs. It is a fully (90%) data-driven mod and everything is configureable via a **Catalog system**.

## Screenshots

I strongly recommend checking out mod's screenshots to get a feel on how it works with the proper configuration. They show menus (accessible via `M` or `/guncore menu`) and the custom HUD elements which mod adds: a custom game scoreboard and custom HUD info screen on the right. The menu is rendered as a vanilla chest layout for easier navigation.

*Note: Mod's screenshots were taken in the 1.12.2, but everything is identical in the 1.20.1 version.*

## Versions

| Minecraft | Loader | Works with |
|---|---|---|
| **1.12.2** | Forge | Any weapon mod, such as Vic's Modern Warfare |
| **1.20.1** | Forge | Any weapon mod, with extra support for TACZ and Vic's Point Blank |

Both versions have the same features. Weapon mods are optional: Guncore has no required dependencies.

Install it on **both the server and the client**.

## Mod setup

- [Getting Started](https://github.com/duckysmacky/guncore-mod/wiki/Getting-Started): how to setup and start your first round
- [Mod's Wiki](https://github.com/duckysmacky/guncore-mod/wiki): full guide on the mod, every setting, command and how to work with catalogs

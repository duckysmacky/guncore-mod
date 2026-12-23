## v1.0.0

First public release for Minecraft 1.20.1, at feature parity with 1.12.2. Changes since 0.3.0:

#### Added

- Kit mode with Guncore's own kits (`/guncore kits save|list|give|delete`), switchable with build-a-class.
- Configurable build-a-class presets, custom equipment catalogs and multiple picks per slot.
- Weapon attachments.
- Rarity Score loadout limits and a toggle for mythic items.
- Player profiles with persistent stats and server leaderboards.
- Automatic vanilla teams with team colors, and a glow on teammates.
- Menu categories, kit classes and maps defined in config, with paging and chat prompts for values.
- Support for Vic's Point Blank and for any weapon mod by item ID and NBT.
- `/guncore location add` and `/guncore getitemnbt`.
- Extra items given with an entry can have an amount and NBT.
- Equipment announcements, a setting for duplicate items, and more world settings.
- Mod icon in the in-game mod list.
- A full setup and configuration guide in the GitHub wiki.

#### Changed

- TACZ is now optional.
- Only operators can change the game mode, control rounds and change settings from the menu. Players can still choose equipment, teleport and join teams.
- All commands now live under `/guncore`: `/menu` is now `/guncore menu` and `/game ...` is now `/guncore ...`.
- Config is split into `config.json`, `settings.json`, `kits.json` and manifest-based catalogs, replacing `game.json` and the old catalog files.
- Equipment can't be changed while a round is running.
- The mod is now licensed under GPL-3.0.

#### Fixed

- Security: a modified client could run server commands, including `/op`, and send messages as the server.

Configs from 0.3.0 have to be recreated.

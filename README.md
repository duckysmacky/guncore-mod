# Guncore

Guncore is a Forge mod adding a full game-control layer for gun PVP servers: round-based gamemodes (FFA, Team Deathmatch, Hostage), switchable kit-based and build-a-class loadout systems with optional rarity-score limits, live stats (kills/deaths/lives) shown via a HUD overlay and text scoreboard, persistent player profiles with server-wide leaderboards, and an in-game GUI menu for players and admins.

## Supported versions

This mod is developed on two parallel version branches:
- `1.12.2`
- `1.20.1`

They target different Minecraft versions and different underlying weapon mods, so weapon configuration differs between them. Pick the branch matching your modpack's Minecraft version.

| Feature | 1.12.2 | 1.20.1 |
|---|---|---|
| Gamemodes (FFA / TDM / Hostage) | Yes | Yes |
| Equipment system | Switchable: premade kits or build-a-class | Switchable: premade kits or build-a-class |
| Attachments | Multi-select attachment catalog | Multi-select attachment catalog (TACZ + generic items) |
| Lives / kill-only death toggle | Yes | Yes |
| Rarity Score loadout limits | Yes | Yes |
| Player profiles + global stats | Yes | Yes |
| Menu sections (categories, classes, maps) from config | Yes | Yes |
| Spawnpoint utility commands | Yes | Yes |
| Custom HUD | Sidebar & tab menu | Sidebar & tab menu |
| Weapon mod | Any (item IDs, e.g. Vic's Modern Warfare) | TACZ (Timeless and Classics Zero) |

## Installation

Download the `.jar` matching your branch/Minecraft version from the [Releases](https://github.com/duckysmacky/guncore-mod/releases) page and drop it into your server's (and client's) `mods` folder, alongside the required weapon mod listed above.

This is **both** a client and server mod, so the version of the mod should match in both places.

---

# Guncore 1.20.1 overview

Targets Minecraft 1.20.1 / Forge. Guncore owns the whole equipment and kit system (kits, weapons, attachments, gadgets, armor, perks) and hands out items directly, building guns, ammo, and attachments through TACZ's item format while supporting any vanilla or modded item in catalogs and kits.

## Mod dependencies

- [TACZ (Timeless and Classics Zero)](https://www.curseforge.com/minecraft/mc-mods/tacz) - source of gun, ammo, and attachment items, and the kill-attribution event Guncore listens to for stats (`EntityKillByGunEvent`).

Kits are handled by Guncore itself (see [`kits.json`](#kitsjson)); no external kit mod is required.

## Commands

- `/menu` - opens the equipment/game GUI
- `/guncore config_reload` - (ops) reloads config from disk without a restart, re-applies world gamerules, and refreshes every online player's open menu
- `/guncore location add <map> <name> [<x> <y> <z>]` - (ops) adds an entry to `locations.json` and refreshes menus. Uses your position when no coordinates are given (`~` works). Wrap names with spaces in quotes, e.g. `"Main Spawn"`
- `/guncore kits save <id>` - (ops) saves your inventory (main, armor, offhand) as a kit in `kits.json`, replacing a kit with the same id
- `/guncore kits list` - (ops) lists all kit ids
- `/guncore kits give <id> [player]` - (ops) gives a kit to you or the given player
- `/guncore kits delete <id>` - (ops) deletes a kit from `kits.json`
- `/guncore help` - lists all of the mod's commands
- `/getitemnbt` - (ops) prints the held item's id and SNBT in a clickable chat message (copies NBT to clipboard) and logs it
- `/game start|end|reset|pause` - controls the current round
- `/game mode <ffa|tdm|hostage>` - sets the gamemode
- `/game mode_variant <time|lives|kills>` - sets the win condition
- `/game equipment <kits|builder>` - switches the equipment selection system (default `builder`, saved in `settings.json`, cannot be changed during a round)
- `/game loadout_system <flexible|rarity_score>` - switches how loadouts are limited (default `flexible`)
- `/game mythics <true|false>` - enables or disables mythic items and kits (default enabled)
- `/game announce_equipment <true|false>` - toggles chat announcements telling other players what a player selected (default enabled)
- `/game same_equipment <true|false>` - allows or forbids selecting the same item in several build-a-class slots (default disabled)
- `/game kills|lives|deaths <add|remove|set> <player> <amount>` - edits player stats
- `/game register_kill <victim> [killer]` - registers a kill/death for the victim, attributed to `killer` (or to whoever ran the command if omitted)
- `/game kill_only_lives <true|false>` - toggles whether only player-caused kills cost a life (vs. all deaths)
- `/game world <gamerule> <true|false>` - sets a world gamerule from `world.gamerules` (saved to `settings.json`); `/game world setup` resets them to defaults and creates vanilla teams
- `/game item_pickup <true|false>` - toggles whether players can pick up items (default `true`)
- `/game item_cleanup <true|false>` - toggles automatic removal of dropped items and falling blocks every `world.itemCleanupIntervalSec` seconds (default `false`)
- `/game clear_items` - removes all dropped items and falling blocks once
- `/game spawnpoint [player]` / `/game spawnpoint_all` - sets spawnpoint, survival mode, and places bedrock underneath
- `/game scoreboard` / `/game teams` - prints current stats/team rosters
- `/game stats [player]` - opens the profile of yourself or another player (online or offline); console receives a chat printout. Available to non-ops

Items handed out by the equipment menu (guns, ammo, attachments, build-a-class items, armor; not kit contents) cannot be dropped while a round is not running. During an active round they can be dropped.

In team modes, vanilla scoreboard teams are created automatically with matching team colors, and teammates get a client-side glowing outline.

## Player profiles

Every player has a persistent profile, opened from the player head in the middle of the main menu or with `/game stats`:

- **Stats** - games played, wins, losses, win rate, kills, deaths, K/D
- **Records** - most kills in a round, best kill streak, times MVP, time played, average kills per round
- **Favorites** - top 5 game modes, kits, weapons, attachments, lethals, tacticals, gadgets, utility, consumables, perks, and armor

Stats are saved when a round ends (`/game end` or a win condition), never on `/game reset`. Favorites record the equipment a player had selected when the round started.

The gold block on the profile page opens the **Global stats** menu showing the top 10 players per stat/record (win rate, K/D, and average kills per round require at least 5 games) and the 10 most picked items per category across all players.

Profiles are stored in a SQLite database at `config/guncore/stats.db` (the SQLite JDBC driver is bundled via JarInJar). Delete the file to reset all stats.

## Configuration

All config is **server-side only**, under `<server_root>/config/guncore/`, generated with example content on first start.

```
config/guncore/
|-- config.json                 # mod behaviour options (file only)
|-- settings.json               # game / world / equipment settings (also edited in-game)
|-- kits.json                   # kit contents (also edited with /guncore kits)
|-- stats.db                    # player profiles (SQLite)
|-- menus/
|   |-- gun_categories.json     # weapon categories shown in weapon menus
|   |-- attachment_types.json   # attachment types shown in attachment menus
|   |-- kit_classes.json        # kit classes shown in kit menus
|   |-- build_a_class.json      # build-a-class presets and equipment slots
|   `-- maps.json               # maps shown in location menus
`-- catalog/
    |-- kits.json               # kit-based: loadout kits shown in the menu
    |-- kit-gadgets.json        # kit-based: gadgets
    |-- main-weapons.json       # both modes: primary TACZ guns + ammo
    |-- secondary-weapons.json  # both modes: secondary TACZ guns + ammo
    |-- attachments.json        # both modes: weapon attachments (TACZ or generic items)
    |-- lethals.json            # build-a-class: grenades, throwables
    |-- tacticals.json          # build-a-class: flashbangs, smokes, etc.
    |-- gadgets.json            # build-a-class: utility gadgets
    |-- utility.json            # build-a-class: misc utility items
    |-- consumables.json        # build-a-class: medkits, food, etc.
    |-- perks.json              # build-a-class: passive perks
    |-- armor.json              # build-a-class: full armor sets
    `-- locations.json          # named teleport/spawn points per map
```

Edit the JSON, then run `/guncore config_reload` - the server re-reads every file, re-applies world settings, and refreshes menus for connected players. Entries with missing required fields are skipped with a warning in the server log.

### `config.json`

File-only mod behaviour options:
- `kitsOverrideInventory` - whether giving a kit clears the whole inventory first (`false` by default; only the slots defined by the kit are overwritten).

### `kits.json`

A JSON **array** of kit definitions, editable by hand or via `/guncore kits save|delete`:

```json
[
  {
    "id": "hunter",
    "inventory": {
      "0:1": { "id": "minecraft:iron_sword", "amount": 1 },
      "0:2": { "id": "minecraft:bow", "amount": 1 },
      "1:2": { "id": "minecraft:arrow", "amount": 32 },
      "0:9": { "id": "minecraft:cooked_beef", "amount": 64 }
    },
    "armor": {
      "helmet": { "id": "minecraft:leather_helmet", "amount": 1 },
      "chestplate": { "id": "minecraft:leather_chestplate", "amount": 1 },
      "leggings": { "id": "minecraft:leather_leggings", "amount": 1 },
      "boots": { "id": "minecraft:leather_boots", "amount": 1 }
    },
    "offhand": { "id": "minecraft:shield", "amount": 1 }
  }
]
```

`inventory` keys are `"<line>:<column>"` (line `0` = hotbar, `1` = storage row above hotbar, `3` = top row; columns `1`-`9`). Optional `damage` and `nbtData` (SNBT) fields are supported.

### `settings.json`

Created with defaults on first start and saved whenever a setting changes in-game or via command:
- `game`: `mode`, `variant`, `killOnlyLifeLoss`, `statsByUsername` (keys stats by lowercase username and merges existing UUID rows on server start), and per-mode `ffa`/`tdm`/`hostage` (`roundLengthSec`, `startingLives`, `killTarget`, also editable in chat from Menu -> Settings -> Game).
- `world`: `itemPickup`, `itemCleanup`, `itemCleanupIntervalSec`, and `gamerules` (`keepInventory` is always forced to `true`).
- `equipment`: `mode` (`kits`/`builder`), `mythicsEnabled`, `announceEquipment`, `maxAttachments`, `loadoutSystem` (`flexible`/`rarity_score`), `rarityPreset`, `rarityPresets` (`tight`, `balanced`, `loose`, plus custom presets), `buildPreset`, `allowSameEquipment`.

### `menus/*.json`

- `gun_categories.json`, `attachment_types.json`, `kit_classes.json`, `maps.json`: JSON arrays of `{ enabled, id, name, iconItemId, descriptionLines }`. Empty sections are automatically hidden.
- `build_a_class.json`: map of preset name -> array of slots. Slot types: `single` (`catalog`), `multiple` (`catalog` array), `flex` (all equipment catalogs), and `items` (fixed list of items given together). Catalog ids are `lethals`, `tacticals`, `gadgets`, `utility`, `consumables`, `perks`. Slots support optional `name`, `description`, and `max` (`1` by default).

### `catalog/*.json`

Each file is a JSON **array** of entries sharing `enabled`, `name`, and `descriptionLines` (`&`-color codes supported). `rarity` is one of `common`, `uncommon`, `rare`, `epic`, `legendary`, `mythic`, `secret`.

- **`kits.json`**: `{ enabled, name, class, tier, kitId, iconItemId, variantIds, descriptionLines }` (`tier`: `basic`, `advanced`, `complex`, `professional`, `forbidden`, `special`).
- **`main-weapons.json` / `secondary-weapons.json`**: `{ enabled, name, category, rarity, gunId, fireMode, ammoId, ammoAmount, ammoNbtData, descriptionLines }`. `category` references an id in `menus/gun_categories.json`.
- **`attachments.json`**: `{ enabled, name, type, rarity, attachmentId, itemId, nbtData, compatibleWith, descriptionLines }`. Use `attachmentId` for TACZ attachments (e.g. `"tacz:sight_sro_dot"`) or `itemId` (+ optional `nbtData`) for generic items. `type` references an id in `menus/attachment_types.json` (`other` if omitted).
- **`kit-gadgets.json`, `lethals.json`, `tacticals.json`, `gadgets.json`, `utility.json`, `consumables.json`, `perks.json`**: `{ enabled, name, rarity, itemId, itemAmount, nbtData, additionalItems, descriptionLines }`. Each additional item is `{ id, amount, nbtData }`.
- **`armor.json`**: `{ enabled, name, rarity, helmetItemId, chestplateItemId, leggingsItemId, bootsItemId, descriptionLines }` (any piece may be omitted).
- **`locations.json`**: `{ enabled, mapId, name, coordinates: { x, y, z }, descriptionLines }`. `mapId` references an id in `menus/maps.json`.

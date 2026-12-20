# Guncore

![Platform](https://img.shields.io/badge/platform-Forge-E04E14)
![Minecraft](https://img.shields.io/badge/minecraft-1.20.1-62B47A)
[![Version](https://img.shields.io/github/v/release/duckysmacky/guncore-mod?include_prereleases&label=version)](https://github.com/duckysmacky/guncore-mod/releases)
[![Downloads](https://img.shields.io/github/downloads/duckysmacky/guncore-mod/total?label=downloads)](https://github.com/duckysmacky/guncore-mod/releases)

Guncore is a Forge mod adding a full game-control layer for gun PVP servers.

## About & features

Guncore adds support for hosting custom gun-based PVP events on your server by providing a foundational framework. It's built for the gun-PVP styled modpacks and servers, sitting on top of other mods for the actual guns and items.

The mod features and adds support for:

- round-based gamemodes (FFA, Team Deathmatch, Hostage)
- kit-based or build-a-class loadout systems with optional rarity-based limits
- live stats (kills/deaths/lives) shown via a HUD overlay and scoreboards
- persistent player profiles with server-wide leaderboards
- an in-game GUI menu for players and admins

Guncore itself doesn't add any guns or items - it manages the game around them (rounds, kits, loadouts, kills/deaths/lives, teams) and expects guns, ammo, armor, gadgets and other items to come from whichever mods you use, referenced in the catalog by their IDs. It is a fully (90%) data-driven mod and everything is configurable via a **Catalog system** (see the [Configuration](#configuration) section for more details on how to configure and use the mod).

## Supported versions

This mod is developed on two parallel version branches:
- `1.12.2` (upstream)
- `1.20.1`

They target different Minecraft versions and different underlying weapon mods, so features and configuration differ between them. Pick the branch matching your modpack's Minecraft version.

| Feature | 1.12.2 | 1.20.1 |
|---|---|---|
| Gamemodes (FFA / TDM / Hostage) | ✅ | ✅ |
| Equipment system | Switchable: premade kits **or** build-a-class | Switchable: premade kits **or** build-a-class |
| Lives / kill-only death toggle | ✅ | ✅ |
| In-game GUI menu + HUD overlay | ✅ | ✅ |
| Rarity Score loadout limits | ✅ | ✅ |
| Player profiles + global stats | ✅ | ✅ |
| Menu sections (categories, classes, maps) from config | ✅ | ✅ |
| Spawnpoint utility commands | ✅ | ✅ |
| Weapon mod | Any, referenced by item ID (e.g. Vic's Modern Warfare) | Any, with native TACZ & Vic's Point Blank support (or any mod via item ID/NBT) |

The **1.12.2 version of the mod is the upstream version**, while the `1.20.1` branch is the port to modern Minecraft. With time features from 1.12.2 are ported to 1.20.1, and potentially other more modern versions will be added in the future.

## Installation

Download the `.jar` matching your branch/Minecraft version from the [Releases](https://github.com/duckysmacky/guncore-mod/releases) page and drop it into your server's (and client's) `mods` folder, alongside the mods listed below.

This is **both** a client and server mod, so the version of the mod should match in both places.

---

# Guncore 1.20.1 overview

Targets Minecraft Forge 1.20.1.

## Dependencies

None required. Kits are handled by Guncore itself (see [`kits.json`](#kitsjson)).

### Weapon mod (optional)

Guncore has no hard weapon mod dependency and works with any 1.20.1 weapon mod (or even vanilla items):

- **[TACZ (Timeless and Classics Zero)](https://www.curseforge.com/minecraft/mc-mods/tacz)** - detected automatically at runtime to hook TACZ's gun kill event (`EntityKillByGunEvent`), with shorthand `taczGunId` / `taczFireMode` / `taczAmmoId` and `taczAttachmentId` fields in the weapon and attachment catalogs.
- **[Vic's Point Blank](https://www.curseforge.com/minecraft/mc-mods/vics-point-blank)** - supported directly via standard `gunItemId`, `ammoItemId` and `itemId` fields (e.g. `pointblank:m4a1`, `pointblank:ammo556`, `pointblank:moa`); Point Blank already attributes gun kills through standard Minecraft `LivingDeathEvent`.
- **Any other weapon mod** - reference its guns, ammo and attachments by registry ID (`gunItemId`, `ammoItemId`, `itemId`) with optional `gunNbtData` / `ammoNbtData` / `nbtData` SNBT.

The generated example catalogs only use vanilla items (a bow, arrows and a spyglass) so the mod works out of the box without any weapon mod installed.

## Commands

- `/menu` - opens the equipment/game GUI
- `/guncore config_reload` - (ops) reloads config from disk without a restart, re-applies world settings and refreshes every player's menu
- `/guncore location add <map> <name> [<x> <y> <z>]` - (ops) adds an entry to `locations.json` and refreshes the menus. Uses your position when no coordinates are given (`~` works). Wrap a name with spaces in double quotes, e.g. `"Main Spawn"`. The command rewrites the whole file, so anything in it that is not a regular location field (e.g. unknown keys) is dropped
- `/guncore kits save <id>` - (ops) saves your inventory (main, armor, offhand) as a kit in `kits.json`, replacing a kit with the same id. Empty slots are not saved
- `/guncore kits list` - (ops) lists all kit ids
- `/guncore kits give <id> [player]` - (ops) gives a kit to you or the given player (see [`kits.json`](#kitsjson))
- `/guncore kits delete <id>` - (ops) deletes a kit from `kits.json`
- `/getitemnbt` - (ops) prints the held item's id and NBT in a clickable chat message (copies to clipboard) and logs it, in the same format as the `nbtData` field of the item catalogs
- `/game start|end|reset|pause` - controls the current round
- `/game mode <ffa|tdm|hostage>` / `/game mode_variant <time|lives|kills>` - sets gamemode and win condition
- `/game kills|lives|deaths <add|remove|set> <player> <amount>` - edits player stats
- `/game register_kill <victim> [killer]` - registers a kill/death for the victim, attributed to `killer` (or to whoever ran the command if omitted)
- `/game equipment <kits|builder>` - switches the equipment selection system (default `builder`; global, saved in `settings.json`, can't be changed during a round)
- `/game loadout_system <flexible|rarity_score>` - switches how loadouts are limited (default `flexible`, see [Rarity Score system](#rarity-score-system))
- `/game mythics <true|false>` - enables or disables mythic items and kits (default enabled); disabled mythics are hidden from the menus and can't be equipped
- `/game announce_equipment <true|false>` - enables or disables chat announcements telling the other players what a player selected (default enabled)
- `/game same_equipment <true|false>` - allows or forbids selecting the same item in several build-a-class slots (default forbidden)
- `/game world <gamerule> <true|false>` - sets a world gamerule from `world.gamerules` (saved to `settings.json`); `/game world setup` resets them to defaults and applies them
- `/game kill_only_lives <true|false>` - toggles whether only player-caused kills cost a life (vs. all deaths)
- `/game item_pickup <true|false>` - toggles whether players can pick up items (default `true`; useful when other mods still drop items)
- `/game item_cleanup <true|false>` - toggles automatic removal of all dropped items and falling blocks every `world.itemCleanupIntervalSec` seconds (default `false`)
- `/game clear_items` - removes all dropped items and falling blocks once (same as the Clear item drops button)
- `/game spawnpoint [player]` / `/game spawnpoint_all` - sets spawnpoint, survival mode, and bedrock under the target(s)
- `/game scoreboard` / `/game teams` - prints current stats/team rosters
- `/game stats [player]` - opens the profile of yourself or another player (online or offline); the console gets a chat printout. The only `/game` subcommand available to non-ops

Run `/guncore help` in-game for the full up-to-date list.

Items handed out by the equipment menu (guns, ammo, attachments, build-a-class items, armor; not kit contents) can't be dropped while a round isn't running. During a round they can be thrown out.

In team modes, vanilla scoreboard teams are created automatically with matching colors and teammates get a glowing outline visible only to allies.

## Player profiles

Every player has a persistent profile, opened from the player head in the middle of the main menu or with `/game stats`. It shows:

- **Stats** - games played, wins, losses, win rate, kills, deaths, K/D
- **Records** - most kills in a round, best kill streak, times MVP (top player of a round), time played, average kills per round
- **Favorites** - top 5 game modes, kits, weapons (primary and secondary), attachments, lethals, tacticals, gadgets, utility, consumables, perks and armor

Stats are saved only when a round **ends** (`/game end` or a win condition), never on `/game reset`. Favorites count the equipment a player had selected when the round **started**, so browsing items before the round doesn't count. In team modes everyone on the winning team gets a win; players on no team and everyone else get a loss.

The gold block on the profile page (between Stats and Records) opens the **global stats** menu: one button per stat and record showing the top 10 players on the server, plus the 10 most picked kits, weapons, attachments, game modes and equipment across all players. Win rate, K/D and average kills per round only rank players with at least 5 games.

Profiles are stored in a SQLite database at `config/guncore/stats.db`, created on the first server start (the SQLite driver is bundled in the mod jar). Favorites are keyed by the catalog entry `name`, so renaming an entry starts a new count. Delete the file to reset all stats.

## Configuration

All config lives **server-side** only, under the server's Forge config directory (the same folder holding `config/` for every other mod - typically `<server_root>/config/guncore/`). Files are generated with example content the first time the server starts; only the server's copy matters, clients never read local config files.

```
config/guncore/
├── config.json             # mod behaviour options (file only)
├── settings.json           # game / world / equipment settings (also edited in-game)
├── kits.json               # kit contents (also edited with /guncore kits)
├── stats.db                # player profiles (SQLite, written by the mod, see "Player profiles")
├── menus/
│   ├── gun_categories.json     # weapon categories shown in the weapon menus
│   ├── attachment_types.json   # attachment types shown in the attachments menu
│   ├── kit_classes.json        # kit classes shown in the kits menu
│   ├── build_a_class.json      # build-a-class presets: the equipment slots of the builder menu
│   └── maps.json               # maps shown in the locations menu
└── catalog/
    ├── kits.json               # kit-based: loadout kits shown in the menu
    ├── kit-gadgets.json        # kit-based: gadgets
    ├── main-weapons.json       # both modes: primary weapons + ammo (TACZ, Vic's Point Blank, or any mod)
    ├── secondary-weapons.json  # both modes: secondary weapons + ammo
    ├── attachments.json        # both modes: weapon attachments (several can be selected)
    ├── lethals.json            # build-a-class: explosives and other killing tools
    ├── tacticals.json          # build-a-class: debuff / utility grenades
    ├── gadgets.json            # build-a-class: main special item (movement, deployables, etc.)
    ├── utility.json            # build-a-class: helpful items
    ├── consumables.json        # build-a-class: healing, food, blocks, single-use items
    ├── perks.json              # build-a-class: passive perks
    ├── armor.json              # build-a-class: full armor sets
    └── locations.json          # named teleport/spawn points per map
```

Edit the JSON, then run `/guncore config_reload` (or restart) - the server re-reads the files, re-applies world settings and refreshes open menus for every connected player, no client-side files or restarts needed.

### `config.json`

Options for how the mod itself behaves (as opposed to `settings.json`, which defines the game). Only edited in the file: created with defaults on first start, missing values are filled in on load. Apply changes with `/guncore config_reload` (or a restart).

- `kitsOverrideInventory` - whether giving a kit clears the whole inventory (main, armor and offhand) first. When `false` (default), only the slots the kit defines are overwritten and the rest of the inventory is left as is.

### `kits.json`

The kits Guncore gives out: a JSON **array**, one object per kit, ids must be unique. Edit by hand or with `/guncore kits save|delete` (those rewrite the whole file, so comments and unknown keys are dropped). Reload hand edits with `/guncore config_reload`.

```json
[
  {
    "id": "hunter",
    "inventory": {
      "0:1": { "id": "minecraft:iron_sword", "amount": 1 },
      "0:2": { "id": "minecraft:bow", "amount": 1, "nbtData": "{Enchantments:[{id:\"minecraft:power\",lvl:2s}]}" },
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

- `inventory` keys are `"<line>:<column>"`: line `0` is the hotbar, `1` the storage row right above it, `3` the top row; columns go `1` (left) to `9` (right).
- Items have an `id` (item registry name) and `amount`; `damage` and `nbtData` (SNBT, see `/getitemnbt`) are optional.
- `inventory`, `armor` pieces and `offhand` are all optional. Slots a kit doesn't define are left untouched when it's given, unless `kitsOverrideInventory` is on in `config.json`.
- Invalid slot keys and unknown item ids are logged on load and skipped when the kit is given.

### `settings.json`

Created with defaults on first start and rewritten whenever a setting is changed in-game or by command, so values survive restarts. Missing values are filled with defaults on load.

- `game.mode` (`FFA`, `TDM`, `HOSTAGE`), `game.variant` (`TIME`, `LIVES`, `KILLS`) and `game.killOnlyLifeLoss` - the current game mode, win condition and life loss rule.
- `game.ffa` / `game.tdm` / `game.hostage` - per-gamemode `roundLengthSec`, `startingLives`, `killTarget`. Editable in the file or in-game: click the value in Menu -> Settings -> Game and type the new number in chat (round time in minutes; send `cancel` to abort).
- `game.statsByUsername` - keys lifetime stats by username instead of account UUID, so the same name gets the same stats on `online-mode` true and false servers (`false` by default). Existing stats are merged by name on the next server start, so restart after enabling it; turning it off doesn't split them back.
- `equipment.mode` (`kits` or `builder`) - updated by `/game equipment`.
- `equipment.mythicsEnabled` - whether mythic items and kits can be selected, updated by `/game mythics`.
- `equipment.announceEquipment` - whether every equipment selection is announced to the other players (`true` by default), updated by `/game announce_equipment`.
- `equipment.maxAttachments` - how many attachments a player can select (`3` by default). Editable in Menu -> Settings -> Equipment.
- `equipment.loadoutSystem` (`flexible` or `rarity_score`) - updated by `/game loadout_system`.
- `equipment.rarityPreset` / `equipment.rarityPresets` - the selected and all available rarity score presets, see [Rarity Score system](#rarity-score-system).
- `equipment.buildPreset` - the selected preset from `menus/build_a_class.json` (`default` by default), see [Build-a-class presets](#build-a-class-presets). Selected in Menu -> Settings -> Equipment (builder mode only).
- `equipment.allowSameEquipment` - whether the same item (from the same catalog) can be selected in several build-a-class slots (`false` by default), updated by `/game same_equipment` and the toggle in Menu -> Settings -> Equipment.
- `world.itemPickup` - whether players can pick up items (`true` by default).
- `world.itemCleanup` / `world.itemCleanupIntervalSec` - whether all dropped items and falling blocks are removed automatically (`false` by default) and how often, in seconds (`30` by default).
- `world.gamerules` - gamerules (`true`/`false`). Applied to the world on server start and on `/guncore config_reload`. `keepInventory` is always forced to `true` and is not configurable.

### `menus/*.json`

Sections the menus group catalog entries by: gun categories (`gun_categories.json`), attachment types (`attachment_types.json`), kit classes (`kit_classes.json`) and maps (`maps.json`). Each file is a JSON **array**; the menu shows sections in file order, centered, and hides sections without any catalog entries. Catalog entries reference a section by its `id` (`category` for guns, `type` for attachments, `class` for kits, `mapId` for locations). `iconItemId` is any item registry name, `name` is the display name and `descriptionLines` the tooltip (`&`-color codes):

```json
{
  "enabled": true,
  "id": "assault_rifle",
  "name": "Assault Rifles",
  "iconItemId": "minecraft:iron_sword",
  "descriptionLines": ["&7Versatile automatic rifles"]
}
```

Default gun categories: `assault_rifle`, `battle_rifle`, `dmr`, `lmg`, `smg`, `shotgun`, `sniper_rifle`, `pistol`, `melee`, `special`. Default attachment types: `sights`, `muzzles`, `foregrips`, `lasers`, `mounts`, `handguards`, `stocks`, `grips`, `receivers`, `conversions`, `magazines`, `skins`, `other`. Kit classes and maps default to a single `default` placeholder - replace them with your own.

### `catalog/*.json`

Each catalog file is a JSON **array** of entries. Every entry shares `enabled`, `name` and `descriptionLines` (supports `&`-color codes); the rest depends on the catalog. Set `enabled: false` to hide an entry without deleting it. Entries with missing required fields are skipped with a warning in the server log.

**`kits.json`** - `kitId` is the `id` of a kit in `config/guncore/kits.json` (its contents); `variantIds` lists optional kit variants, given with `/guncore kits give <id>`:

```json
{
  "enabled": true,
  "name": "Hunter",
  "class": "default",
  "tier": "basic",
  "kitId": "hunter",
  "iconItemId": "minecraft:iron_sword",
  "variantIds": [],
  "descriptionLines": [
    "&7The Hunter Kit is perfect for players who want a balanced loadout for various combat situations."
  ]
}
```
`class` is an `id` from `menus/kit_classes.json`; `tier` is one of `basic`, `advanced`, `complex`, `professional`, `forbidden`, `special`.

**`main-weapons.json` / `secondary-weapons.json`** - Primary guns go to hotbar slot 1, secondary to slot 2, and ammo is placed in the column above them (regular ammo items above their max stack size are automatically split into multiple stacks). The same gun may be listed in both files. Ammo fields may be omitted for melee weapons.

For **Vic's Point Blank** or any mod using regular item registry IDs, use `gunItemId` and `ammoItemId` (with optional `gunNbtData` and `ammoNbtData`):

```json
{
  "enabled": true,
  "name": "M4A1",
  "category": "assault_rifle",
  "rarity": "rare",
  "gunItemId": "pointblank:m4a1",
  "ammoItemId": "pointblank:ammo556",
  "ammoItemAmount": 90,
  "descriptionLines": ["&7A reliable, all-purpose assault rifle."]
}
```

For **TACZ**, you can use the shorthand `taczGunId` / `taczFireMode` / `taczAmmoId` fields (builds `tacz:modern_kinetic_gun` and `tacz:ammo_box` automatically; `taczFireMode` defaults to `"SEMI"` when `null`):

```json
{
  "enabled": true,
  "name": "Glock 17",
  "category": "pistol",
  "rarity": "common",
  "taczGunId": "tacz:glock_17",
  "taczFireMode": null,
  "taczAmmoId": "tacz:9mm",
  "ammoItemAmount": 32,
  "descriptionLines": ["&7The classic pistol"]
}
```
`category` is an `id` from `menus/gun_categories.json`; `rarity` uses the shared values below.

**`attachments.json`** - weapon attachments. Use `itemId` (with optional `nbtData`) for **Vic's Point Blank** (e.g. `"pointblank:moa"`) or any mod using regular item IDs, or use `taczAttachmentId` as shorthand for **TACZ** attachments (e.g. `"tacz:sight_sro_dot"`). `compatibleWith` (list of gun names) is optional and only shown in the tooltip, the mod doesn't check it:

```json
{
  "enabled": true,
  "name": "MOA Scope",
  "type": "sights",
  "rarity": "rare",
  "itemId": "pointblank:moa",
  "compatibleWith": ["M4A1"],
  "descriptionLines": ["&7Magnified optic."]
}
```

TACZ shorthand example:

```json
{
  "enabled": true,
  "name": "SRO Red Dot",
  "type": "sights",
  "rarity": "uncommon",
  "taczAttachmentId": "tacz:sight_sro_dot",
  "compatibleWith": ["Glock 17"],
  "descriptionLines": ["&7Compact reflex sight for pistols."]
}
```
`type` is an `id` from `menus/attachment_types.json` (`other` if omitted); `rarity` uses the same values as items, below.

**`kit-gadgets.json`, `gadgets.json`, `lethals.json`, `tacticals.json`, `utility.json`, `consumables.json`, `perks.json`** - same item format everywhere: any vanilla or modded item, optionally with `nbtData` (SNBT) and bundled extra items (`additionalItems`):

```json
{
  "enabled": true,
  "name": "Water Bucket",
  "rarity": "common",
  "itemId": "minecraft:water_bucket",
  "itemAmount": 1,
  "nbtData": null,
  "additionalItems": [
    { "id": "minecraft:bucket", "amount": 2, "nbtData": null }
  ],
  "descriptionLines": ["&7A bucket filled with water."]
}
```
`nbtData` (also inside `additionalItems`) is optional. `rarity` is one of `common`, `uncommon`, `rare`, `epic`, `legendary`, `mythic`, `secret`.

**`armor.json`** - a set of armor pieces (any piece may be omitted): `helmetItemId`, `chestplateItemId`, `leggingsItemId`, `bootsItemId`, plus `name`, `rarity`, `descriptionLines`.

```json
{
  "enabled": true,
  "name": "Iron Armor",
  "rarity": "common",
  "helmetItemId": "minecraft:iron_helmet",
  "chestplateItemId": "minecraft:iron_chestplate",
  "leggingsItemId": "minecraft:iron_leggings",
  "bootsItemId": "minecraft:iron_boots",
  "descriptionLines": ["&7The most basic armor"]
}
```

**`locations.json`** - named points used by teleport/spawn features, tied to a map:

```json
{
  "enabled": true,
  "mapId": "default",
  "name": "Spawn",
  "coordinates": { "x": 0, "y": 80, "z": 0 },
  "descriptionLines": ["&7This is an example location."]
}
```
`mapId` is an `id` from `menus/maps.json`.

## Equipment modes

Switch with `/game equipment <kits|builder>` (ops, not during a round). `/menu` -> Equipment opens the menu of the active mode.

- **kits**: a kit from `kits.json`, a primary + secondary weapon (Weapons -> Primary/Secondary), attachments, and a gadget from `kit-gadgets.json`.
- **builder** (default): pick every slot yourself - primary weapon, secondary weapon, attachments, an armor set, and the active preset's slots under **Equipment** (see [Build-a-class presets](#build-a-class-presets)). "Restore selection" gives back everything you selected (e.g. after a round), "Reset selection" removes it all and frees the rarity score.

### Build-a-class presets

`menus/build_a_class.json` defines the equipment slots of the builder menu. Each preset lists as many slots as you need. The Equipment menu shows them in preset order and adds pages as needed. Slots 1-7 start in hotbar columns 3-9. Slots 8-14 start one row above in the same columns, and the pattern repeats through the top inventory row. Slots 29 and up use free inventory space. Slot types:

- `single` - one catalog, e.g. `"catalog": "lethals"`. Shown as "Lethals".
- `multiple` - several catalogs combined into one list, e.g. `"catalog": ["utility", "consumables"]`. Shown as "Multi-equipment".
- `flex` - all equipment catalogs combined. Shown as "Flex equipment".
- `items` - a button giving a fixed list of `items` at once, e.g. the base items every class starts with. Items use the catalog item format without `rarity` and `additionalItems`. They follow the same placement rules as selected items. Pressing it again replaces the items it gave before. Shown as "Items".

Catalogs are `lethals`, `tacticals`, `gadgets`, `utility`, `consumables` and `perks` (the catalog file names). Combined lists are sorted by rarity, and every item shows the equipment type it comes from (e.g. "Lethal") above its rarity. An optional `name` replaces the generated name, e.g. `"name": "Grenades"` for a `multiple` slot of lethals and tacticals. An optional `description` (a string or a list of lines, color codes allowed) likewise replaces the generated description of the slot button; the max and hotbar slot lines are always shown. Slots with the same name get numbered ("Utility 1", "Utility 2"). Every slot can also set `max` - how many items can be selected in it (`1` by default). Clicking an item selects it and clicking it again deselects it; the "Deselect" button removes everything selected in the slot. In a full slot with a max of 1 a new pick replaces the old one, a full slot with a higher max has to be freed first. Slots sharing a column stack from bottom to top in preset order. Each slot starts at its configured row or above the preceding slot's stacks, whichever is higher. The menu places each pick followed by its additional items, then moves to the next pick. Overflow uses the first free inventory slot, scanning storage before the hotbar. If the starting cell contains an unrelated stack, that stack moves to a free cell. Changing a lower slot refits the existing stacks from higher slots in that column. If the grant cannot fit, the menu warns you and rejects it. Restore processes slots in preset order. Deselecting removes only the stacks handed out for that pick, so the same item selected in another slot or picked up elsewhere stays. Invalid slots are skipped with a warning in the server log.

```json
{
  "default": [
    { "type": "single", "catalog": "lethals" },
    { "type": "single", "catalog": "tacticals" },
    { "type": "single", "catalog": "gadgets" },
    { "type": "single", "catalog": "utility" },
    { "type": "single", "catalog": "utility" },
    { "type": "single", "catalog": "consumables" },
    {
      "name": "Base items",
      "type": "items",
      "items": [
        { "enabled": true, "name": "Cooked Beef", "itemId": "minecraft:cooked_beef", "itemAmount": 64, "descriptionLines": [] },
        { "enabled": true, "name": "Ladders", "itemId": "minecraft:ladder", "itemAmount": 64, "descriptionLines": [] }
      ]
    }
  ],
  "flexible": [
    { "type": "single", "catalog": "lethals" },
    { "type": "multiple", "catalog": ["utility", "consumables"], "max": 2 },
    { "type": "flex" },
    { "type": "flex" },
    { "type": "multiple", "catalog": ["lethals", "tacticals"], "name": "Grenades", "description": "Anything that can be thrown" }
  ]
}
```

The active preset is `equipment.buildPreset` in `settings.json`, also selectable in Menu -> Settings -> Equipment. Switching presets resets every player's selection and isn't allowed during a round. Unless `equipment.allowSameEquipment` is enabled, an item can't be selected in two slots at once. Items count as the same only if they come from the same catalog: an item with the same name in `utility.json` and `consumables.json` is two different items.

Every selection list has a "Deselect" button left of "Select random" in the top row: it removes that pick and frees its rarity score. Deselecting a kit empties the kit's slots and gives back the selected weapons, gadget and attachments.

Equipment can't be changed while a round is running (paused and not-started rounds are fine).

### Attachments

Both modes have an **Attachments** button (kits: Weapons -> between primary and secondary; builder: next to the armor button). Attachments are grouped by type (`menus/attachment_types.json`). Unlike other equipment, several can be selected at once: click an attachment to select it, click it again to deselect it. Each attachment can be selected only once, up to `equipment.maxAttachments` in total. Every attachment costs rarity score like any other pick. Selected attachments go into the first free inventory slot (main inventory before the hotbar) and are given back by "Restore selection" and when a kit is equipped.

### Rarity Score system

With `/game loadout_system rarity_score` every pick costs points by its rarity, and a loadout can't go over the max score of the active equipment mode. Picks that would go over it are denied, and each accepted pick shows the loadout's score in chat. The equipment menus also show the current score in the middle of the top row. With `flexible` (default) there are no limits. Turning mythics off (`/game mythics false`) works with both systems.

- **Kit-based**: the kit, both weapons, the kit gadget and attachments count. Picking a kit only replaces the previous kit's cost: the previous kit's slots are emptied, the new kit is given, then the selected weapons, gadget and attachments are given back on top.
- **Build-a-class**: every slot counts; replacing a slot only counts the new item.
- Kits count by tier: basic = common, advanced = uncommon, complex = rare, professional = epic, forbidden = legendary, special = mythic.

Scores come from the selected preset in `equipment.rarityPresets`. The built-in presets keep one mythic per loadout (two mythics always go over the max).

Common items cost 0 in every built-in preset. Menu -> Settings -> Equipment selects a preset by name in chat and shows its scores; the scores themselves are edited in `settings.json`. To add a preset, add an entry to `equipment.rarityPresets` in `settings.json` and run `/guncore config_reload`; values left out are taken from the built-in preset of the same name, or from `balanced`. Removed built-in presets are not added back.

## v1.0.0

#### Added

- Custom build-a-class equipment catalogs: add your own in `catalog/equipment.json`, each with its own name, icon and description.
- `sameItemDetection` option in `config.json` to set when two catalog entries count as the same item.
- `allowSameItemsInSlot` option in `config.json` to control duplicate items from different catalogs in one build-a-class slot.
- Mod icon in the in-game mod list.
- A full setup and configuration guide in the GitHub wiki.

#### Changed

- All commands now live under `/guncore`: `/menu` is now `/guncore menu` and `/game ...` is now `/guncore ...`. Every command and group has its own `help`.
- Weapons, attachments, kits and locations are defined by a manifest file plus one folder of catalogs, for example `catalog/primary-weapons.json` and `catalog/primary-weapons/`. The manifests replace the separate menu section files.
- `menus/build_a_class.json` is now `menus/equipment_slots.json`.
- Profile and leaderboard equipment favorites are counted in one "equipment" category.
- The mod is now licensed under GPL-3.0.

#### Removed

- Kit tiers. Kits use the same rarity values as items.

#### Fixed

- Security: any player could run server commands, including `/op`, and send messages as the server. **Update from 0.9.0 or older.**
- Only operators can change the game mode, control rounds and change settings from the menu. Players can still choose equipment, teleport and join teams.

Configs from 0.9.0 have to be updated by hand to the new layout.

## v0.9.0

#### Added

- **Own kit engine**: kits are now defined in `config/guncore/kits.json` (inventory slots, armor, offhand, item IDs, damage and NBT data) instead of relying on CSG Kits. Manage them in-game with `/guncore kits save|list|give|delete`, and choose whether giving a kit overwrites the whole inventory with `kitsOverrideInventory` in `config.json`.
- **Configurable build-a-class presets**: `menus/build_a_class.json` defines the equipment slots of the builder menu. Slots can be a single catalog, several catalogs combined, all equipment catalogs combined, or a fixed list of items. Slots support custom names, descriptions and how many items can be picked, and presets can be switched in the Equipment settings.
- `same_equipment` toggle (`/game same_equipment` and in Equipment settings) to allow or forbid picking the same item in multiple build-a-class slots.
- Global equipment announcements with a `/game announce_equipment` toggle (on by default, also in Equipment settings), announcing which equipment each player selected.
- `game.statsByUsername` setting to key player stats by username, so online-mode and offline-mode players with the same name share stats. Existing stats are merged by name on the next server start.

#### Changed

- Build-a-class slots now stack their picks vertically in their column, move unrelated items aside instead of overwriting them, and only remove the stacks belonging to the pick being deselected.
- Items in combined build-a-class lists show their equipment type, and slots can allow more than one pick each.
- Reworked the build-a-class, equipment settings and chat prompt layouts.
- Deselecting a kit now empties only the kit's slots and returns your selected weapons, gadget and attachments.
- Catalog entries with missing required fields are skipped with a warning in the server log instead of breaking the menu.

#### Removed

- CSG Kits is no longer a dependency; kits are provided by Guncore itself.
- `catalog/base-items.json` was replaced by `items` slots in `build_a_class.json`.

#### Fixed

- Fixed the menu freezing caused by player head skin lookups.

## v0.8.0

#### Added

- Added attachment support: attachments have their own catalog and can be selected in the menu, with a favorites tracker like the one for weapons

#### Changed

- Selected equipment is now highlighted in the kit, gun, gadget and build menus
- Reordered the profile menu

#### Fixed

- Equip results now come only from the server. A failed equip no longer shows a success message or plays the success sound; it plays a "no" sound and shows the error instead
- Sounds meant for a single player now reach that player

## v0.7.2

#### Added

- **Restore selection** and **Reset selection** buttons in the build-a-class equipment menu. Restore gives back everything you selected, for example after a round. Reset removes it all and frees the rarity score.
- **Deselect** buttons on every selection list. Deselecting a pick removes it and frees its rarity score.
- The current rarity score is shown in the top row of the equipment menus.
- **Automatic item cleanup**, a toggle in the World settings menu and `/game item_cleanup <true|false>`. When on, all dropped items and falling blocks are removed every `world.itemCleanupIntervalSec` seconds (30 by default). It is off by default.
- `/game clear_items` and a **Clear item drops** button, which remove all dropped items and falling blocks once.
- Base items for build-a-class are now configurable in `base-items.json`. It defaults to 64 cooked beef.

#### Changed

- **Get base items** no longer uses the CSG `base` kit. It fills the last hotbar column from `base-items.json` and leaves the rest of the inventory as it is. The CSG `base` kit is no longer needed.
- Picking a kit now gives back your selected weapons and gadget after the kit is handed out. The rarity score only replaces the previous kit's cost.
- Deselecting a kit clears the inventory, since kit items aren't tracked, and then gives back your selected weapons and gadget.

## v0.7.1

#### Added

- Added optional `ammoNbtData` for gun entries, so the issued ammo stack can carry NBT data (for example, `{Ammo:30}` for a 30-round magazine).

#### Fixed

- Fixed equipped items still being dropped with Q. The dropped stack is now returned to the inventory and the "Cannot drop equipped items" message is shown.

## v0.7.0

#### Added

- **Player profiles**: every player has a saved profile with stats (games, wins, losses, K/D), records (best kill streak, times MVP, time played) and top 5 favorites for game modes, kits, weapons and equipment. Open it from the player head in the main menu or with `/game stats [player]`. Stats are saved to `config/guncore/stats.db` when a round ends.
- **Global stats menu**: opens from the profile page and shows the top 10 players for each stat and record, plus the most picked kits, weapons, game modes and equipment.
- **Rarity Score loadout system**: switch with `/game loadout_system rarity_score`. Each pick costs points by its rarity, and a loadout can't go over the max score of the active equipment mode. Comes with `tight`, `balanced` and `loose` presets that can be edited in the settings menu or `settings.json`. The loadout's score is shown in item lore, and gun names are colored by rarity.
- `/game mythics <true|false>` to turn mythic items and kits on or off.
- **World settings**: `/game item_pickup <true|false>` controls whether players can pick up items, and `/game world <gamerule> <true|false>` sets gamerules. Both are saved and applied on server start and config reload.
- **Menu config**: gun categories, kit classes and maps are now defined in `config/guncore/menus/*.json` and shown as centered category pages.
- Random buttons for weapons, kits and locations at the top of every selection menu.
- Pagination for menus with more entries than fit on one page.
- Edit per-gamemode round time, lives and kill target in chat by clicking the value in the settings menu.
- `/guncore location add <map> <name> [<x> <y> <z>]` to add a location from in-game, using your position by default.
- `/getitemnbt` to print the held item's id, damage and NBT in a clickable chat message, in the format used by the item catalogs.

#### Changed

- **Custom Starting Gear (CSG Kits) is now a required dependency.** Guncore won't load without it, on the server or on any client.
- `game.json` is replaced by `settings.json`, which also holds equipment and world settings and is saved whenever a setting changes. Settings from an old `game.json` are not carried over.
- The settings menu is split into Game, World and Equipment pages.
- Kit tiers now map to rarities, and weapon menu icons use vanilla items instead of Modern Warfare items.
- Setting changes are announced to players with a consistent message.
- Items handed out by the equipment menu can't be dropped, so the selection rules can't be bypassed by dropping and re-picking up items.

## v0.6.2

#### Added

- Tab completion for every `/game` and `/guncore` subcommand.

#### Changed

- The selected equipment mode is now saved in `game.json` and kept across server restarts.
- `/guncore config_reload` is now limited to operators, and it refreshes the menu of every online player instead of only the sender.

## v0.6.1

#### Added

- Teammates get a glowing outline in team modes, so allies are easy to spot.

#### Changed

- Vanilla teams are created automatically when a player joins a team, and their colors match the mod teams.

## v0.6.0

#### Added

- **Build-a-class equipment mode**: players assemble their own loadout from a weapon, lethal, tactical, gadget, two utilities, a consumable and armor, instead of picking a premade kit. Adds an armor catalog and new build menus.
- `/game equipment` command to switch between kit mode and build-a-class mode.

#### Changed

- Guns are split into primary and secondary weapon catalogs, each with its own category menu.
- Equipment can no longer be changed while a round is running.

#### Fixed

- Wrong gamerule names in the settings menu.

## v0.5.0

#### Added

- **Kill-based win condition**: a round can now end when a player (or team) reaches a kill target. Set it per gamemode with `killTarget` and switch with `/game mode_variant kills`.
- Kill-only life loss setting: lose a life only to player kills instead of any death.
- `/game spawnpoint` and `/game spawnpoint_all` to set spawnpoints for players, with a button in the game menu.
- **Sidebar scoreboard** and a **tab-list scoreboard** drawn in the GUI.
- A proper README with the config and command docs.

#### Changed

- `/game register_death` is replaced by `/game register_kill <victim> [killer]`.
- Reworked HUD overlay design and more accurate round duration.
- The mod config system and the `/guncore` command were refactored.

#### Fixed

- The player with the most kills could win over the last player alive in the Lives gamemode.
- Config was not loading on the client side.
- Config reload bug.

## v0.4.0

First release under the name Guncore, for Minecraft 1.12.2.

#### Added

- **Rounds** with three gamemodes (FFA, Team Deathmatch and Hostage) and time or lives win conditions, controlled with the `/game` command.
- **Server-side game logic**: the server holds the game state, config and equipment, and works on dedicated servers.
- **In-game menu** (`/menu` or a keybind) to join teams, pick kits, guns and gadgets, choose locations, toggle settings and run game events. Menu pages are filled dynamically from the catalogs.
- **Loadouts** from CSG Kits, plus guns and gadgets, all defined in JSON catalogs under `config/guncore`. Melee weapons count as main weapons.
- Random kit selection and location teleporting.
- Player stats (kills, deaths and lives), editable with `/game kills|lives|deaths`, shown on a basic info HUD and a text scoreboard.
- `/game register_death` to count a death by hand.
- `/guncore config_reload` to reload config without a restart. The server pushes the updated config to all clients.
- Global sound playing support.

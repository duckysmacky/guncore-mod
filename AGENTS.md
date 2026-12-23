# AGENTS.md

This file provides guidance to agents when working with code in this repository.

## Project

Guncore is a Forge mod (Minecraft 1.12.2, Java 8, ForgeGradle 3) that adds a game-control layer for gun PVP servers: 
rounds (FFA / TDM / Hostage), equipment selection (kits or build-a-class), stats, HUD and an in-game GUI menu. It 
adds no guns itself; it references weapon items from any weapon mod by ID (Vic's Modern Warfare 2.0 in the examples). Kits are its own (`config/guncore/kits.json`, `server/kits/`). The player/admin-facing config and command docs
are in the GitHub wiki (cloned at `../guncore-mod.wiki`), shared by both versions; keep it in sync when changing commands or
JSON formats. `media/DESCRIPTION.md` is the CurseForge/Modrinth page text.

Two version branches live in this repo: `1.12.2` (this one) and `1.20.1` (separate codebase, TACZ). Do not port code 
between them blindly.

## Commands

```
./gradlew build          # builds + reobfuscates jar (jar.finalizedBy reobfJar) -> build/libs/guncore-1.12.2-<version>.jar
./gradlew runClient      # dev client, working dir run/ (uses -noverify because weaponlib coremod breaks stackmap frames)
./gradlew runServer      # dev server, working dir run/
```

- No tests exist (`src/test` is empty). Verify by building and running in the dev client/server.
- The mod version is set in `build.gradle` (`version`); `GuncoreMod.VERSION` is a separate, stale constant - bump
`build.gradle` for releases.
- `mods/` (weapon mod jars), `run/` and `server_config/` (copy of the live server's `config/guncore`) are 
local-only; `run/` and `server_config/` are gitignored.

## Releases

Each version branch releases on its own: bump `mod_version`, add a `## vX.Y.Z` section to `CHANGELOG.md`, tag
`vX.Y.Z-<minecraft version>`. The tag's workflow publishes to CurseForge and Modrinth and drafts a GitHub release
without a jar.

## Architecture

Single mod, source split by side under `io.github.duckysmacky.guncore`:

- `common/` - shared code. `config/`, `game/` (enums/DTOs: `GameMode`, `GameState`, `Team`, `EquipmentMode`, 
`PlayerStats`, `CommandExecutor`), `network/` (packets), `util/`.
- `server/` - authoritative game logic: `GameManager` (round state machine, teams, stats, lives), 
`EquipmentManager`/`EquipmentController` (giving kits/builds/guns to players), `commands/` (`/guncore`), `events/ServerEventHandler`.
- `client/` - GUI menu (`gui/menu`: `MenuManager`/`MenuGui` + one `*MenuPage` per screen built from `entries/`), 
HUD overlays (`gui/hud`), keybinds, `game/ClientGameInfo` (client mirror of server state). `ClientProxy` vs `CommonProxy`
are wired via `@SidedProxy` in `GuncoreMod`.

### Server-authoritative model

- The server holds all state and config. Clients never read config files; `ConfigManager.load()` (server) reads JSON from the Forge config dir (`config/guncore/`), then each registry pushes its files to all clients via `SyncRegistryPacket`. Menu pages render from the client's cached registries.
- `game.json` (`GameConfig`) is server-side only and is written back on load to fill missing fields, and on `setEquipmentMode` (equipment mode persists across restarts).
- Catalogs are split between flat `Registry`s (`common/config/registry/`, `CatalogType`: `kit-gadgets.json`, `armor.json`, synced via `SyncRegistryPacket`) and manifest-backed `ManifestRegistry`s (`catalog/<name>.json` + `catalog/<name>/*.json`: equipment, locations, primary/secondary weapons, attachments, kits, synced via `SyncManifestRegistryPacket`). `ConfigManager` loads them in order before parsing `menus/equipment_slots.json` (`BuildSlot`).
- All packets are registered in `PacketHandler.init()`; the `packetId++` order defines the wire IDs, so client and server must run the same mod version and new packets must be appended consistently. Each packet is a nested `Handler` class and does its work in `addScheduledTask` on the world thread.
- GUI actions are mostly implemented by sending a packet or a command string: `CommandExecutor.execute()` runs the command directly on a server, or sends `ExecuteCommandPacket` from a client, which the server runs **as the server**. New GUI features usually mean either a new packet or a new `/guncore` subcommand.

### Equipment modes

`EquipmentMode.KITS` (kit + primary + secondary + kit gadget) vs `BUILDER` (build-a-class: weapon/lethal/tactical/gadget/2 utilities/consumable/armor), switched via `/guncore equipment`, not allowed while a round is running. Builder mode puts base items into the last inventory column (indexes 8, 17, 26, 35).

### Kits

`server/kits/`: `KitManager` holds `kits.json` (loaded on server start and `/guncore config_reload`, rewritten by `/guncore kits save|delete`), `KitGiver` applies/clears/captures kits on a player inventory, `data/KitSlot` translates `"<line>:<column>"` keys (line 0 = hotbar, 3 = top row) to `mainInventory` indexes. Catalog `KitEntry.kitId` references a kit id. `config.json` (`ModConfig`, file-only) holds mod behaviour such as `kitsOverrideInventory`.

## Gotchas

- Dev-environment code uses MCP names; `reobfJar` remaps to SRG for production. Test the built jar (not only `runClient`) before releasing if you touch reflection or obfuscated names.
- Commands are built with the reusable tree builder under `server/commands/framework/` (`CommandNode`, `Args`, `BuiltCommand`, `HelpFormatter`). Permissions, tab completion, usage strings, and contextual `help` are derived directly from each node definition.

# Mob Spawn Border (Forge 1.20.1) - src only

- Mod id: `excluded_mob_spawns`, base package `com.thunderstrike.excluded_mob_spawns` (rename if your template uses another).
- No dependencies beyond Forge 47.x. No Flywheel, no access transformers, no mixins.
- `src/main/resources/META-INF/mods.toml` is hard-coded (no `${}` placeholders). Replace it with your template's version if you prefer gradle-expanded values; keep modId `excluded_mob_spawns`.

## Package layout
- `api/` - IBorderTorch, SpawnControlLevel(s), MobGroup, MobSpawnBorderApi (the extension points)
- `block/` - BorderTorchBlock / BorderWallTorchBlock (soul-torch based)
- `item/` - WardingWandItem
- `registry/` - DeferredRegisters for blocks, items, creative tab
- `border/` - Border, BorderShape (staircase rasterizer + fill), BorderSavedData (per dimension), edit sessions
- `event/` - spawn blocking, player sync, level load/unload
- `network/` - SimpleChannel + packets
- `client/` - client cache, input (left click cancel), `render/` gizmo
- `config/` - server config (serverconfig/excluded_mob_spawns-server.toml)

## Adding a new torch tier
1. Register a level in `SpawnControlLevels` (or your own class), e.g.
   `SpawnControlLevel.builder(id("hostile_only")).tier(1).blocks(MobGroup.HOSTILE).color(0xFF5555).build()`.
   Override `shouldBlock(Mob, MobSpawnType)` in a subclass for custom rules.
2. Register a `BorderTorchBlock` + `BorderWallTorchBlock` pair with that level in `ModBlocks`, and a
   `StandingAndWallBlockItem` in `ModItems`. Each torch block is its own border type automatically.
3. Add blockstates/models/lang/loot table like `ward_torch`.

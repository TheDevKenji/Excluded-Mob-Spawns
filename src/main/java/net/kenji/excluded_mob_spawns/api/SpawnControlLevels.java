package net.kenji.excluded_mob_spawns.api;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry of spawn control levels. Register yours during mod construction,
 * before your torch blocks are created.
 */
public final class SpawnControlLevels {
    private static final Map<ResourceLocation, SpawnControlLevel> LEVELS = new LinkedHashMap<>();

    /** Blocks only mobs that attack unprompted. */
    public static final SpawnControlLevel HOSTILE_ONLY = register(SpawnControlLevel.builder(MobSpawnBorder.id("hostile_only"))
            .tier(1).blocks(MobGroup.HOSTILE).color(0xFF5555).build());
    /** Blocks only mobs that are passive unless provoked. */
    public static final SpawnControlLevel NEUTRAL_ONLY = register(SpawnControlLevel.builder(MobSpawnBorder.id("neutral_only"))
            .tier(1).blocks(MobGroup.NEUTRAL).color(0xFFAA00).build());
    /** Blocks only passive mobs. */
    public static final SpawnControlLevel PASSIVE_ONLY = register(SpawnControlLevel.builder(MobSpawnBorder.id("passive_only"))
            .tier(1).blocks(MobGroup.PASSIVE).color(0x55FF55).build());
    /** Blocks hostile and neutral mobs. Used by the Ward Torch. */
    public static final SpawnControlLevel HOSTILE_AND_NEUTRAL = register(SpawnControlLevel.builder(MobSpawnBorder.id("hostile_and_neutral"))
            .tier(2).blocks(MobGroup.HOSTILE, MobGroup.NEUTRAL).color(0x55FFFF).build());
    /** Blocks every mob. */
    public static final SpawnControlLevel ALL = register(SpawnControlLevel.builder(MobSpawnBorder.id("all"))
            .tier(3).blocks(MobGroup.values()).color(0xAA55FF).build());

    private SpawnControlLevels() {}

    public static synchronized SpawnControlLevel register(SpawnControlLevel level) {
        if (LEVELS.putIfAbsent(level.getId(), level) != null) {
            throw new IllegalStateException("Duplicate spawn control level " + level.getId());
        }
        return level;
    }

    public static SpawnControlLevel get(ResourceLocation id) {
        return LEVELS.get(id);
    }

    public static Collection<SpawnControlLevel> all() {
        return Collections.unmodifiableCollection(LEVELS.values());
    }

    /** Forces class loading so the built-in levels are registered. */
    public static void bootstrap() {}
}

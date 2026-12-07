package net.kenji.excluded_mob_spawns.border;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.config.BorderConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

import java.util.EnumSet;
import java.util.Set;

/**
 * Where and for which spawns borders apply, beyond the border shape itself: cave rules,
 * disabled dimensions and non-light spawns. All values come from {@link BorderConfig}.
 * Safe to call on the client too (server config is synced to clients); falls back to defaults if not loaded.
 */
public final class SpawnAreaRules {
    /** Mobs whose natural spawns ignore light. Phantoms by default. */
    public static final TagKey<EntityType<?>> NON_LIGHT_SPAWNS =
            TagKey.create(Registries.ENTITY_TYPE, MobSpawnBorder.id("non_light_spawns"));

    /** Spawn reasons that never depend on darkness. */
    private static final Set<MobSpawnType> NON_LIGHT_TYPES = EnumSet.of(
            MobSpawnType.PATROL, MobSpawnType.EVENT, MobSpawnType.REINFORCEMENT,
            MobSpawnType.TRIGGERED, MobSpawnType.MOB_SUMMONED);

    private static final int DEFAULT_CAVE_Y = 50;

    private SpawnAreaRules() {}

    /** Raids, patrols, reinforcements, summons, and tagged mobs like phantoms. */
    public static boolean isNonLightSpawn(Mob mob, MobSpawnType type) {
        if (NON_LIGHT_TYPES.contains(type)) return true;
        EntityType<?> entityType = mob.getType();
        return entityType.is(NON_LIGHT_SPAWNS) || BorderConfig.nonLightMobs().matches(entityType);
    }

    public static boolean blockNonLightSpawns() {
        try {
            return BorderConfig.BLOCK_NON_LIGHT_SPAWNS.get();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
    }

    public static boolean isDisabledDimension(ResourceKey<Level> dimension) {
        return BorderConfig.disabledDimensions().contains(dimension.location().toString());
    }

    /** True when cave spawns should be left alone in this dimension. */
    public static boolean isCaveRuleActive(ResourceKey<Level> dimension) {
        boolean activeInCaves;
        try {
            activeInCaves = BorderConfig.ACTIVE_IN_CAVES.get();
        } catch (IllegalStateException notLoaded) {
            activeInCaves = false;
        }
        if (activeInCaves) return false;
        Set<String> dims = BorderConfig.caveRuleDimensions();
        // Before the config loads the set is empty; fall back to the default (overworld only).
        return dims.isEmpty() ? dimension == Level.OVERWORLD : dims.contains(dimension.location().toString());
    }

    public static int caveYLevel() {
        try {
            return BorderConfig.CAVE_Y_LEVEL.get();
        } catch (IllegalStateException notLoaded) {
            return DEFAULT_CAVE_Y;
        }
    }

    /** Whether this spot counts as a cave: below the cave Y level, or (if enabled) without sky access. */
    public static boolean isInCave(LevelReader level, BlockPos pos) {
        if (pos.getY() < caveYLevel()) return true;
        boolean noSkyIsCave;
        try {
            noSkyIsCave = BorderConfig.NO_SKY_IS_CAVE.get();
        } catch (IllegalStateException notLoaded) {
            noSkyIsCave = false;
        }
        return noSkyIsCave && !level.canSeeSky(pos);
    }
}

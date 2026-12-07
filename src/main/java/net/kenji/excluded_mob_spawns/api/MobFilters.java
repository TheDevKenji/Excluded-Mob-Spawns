package net.kenji.excluded_mob_spawns.api;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.config.BorderConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/**
 * Include/exclude lists for hostile and neutral mobs. Each list is the union of an entity type tag
 * (for datapacks and modpacks) and a config option (editable in game with mods like Configured).
 *
 * <p>Tags: {@code #excluded_mob_spawns:hostile_include}, {@code hostile_exclude},
 * {@code neutral_include}, {@code neutral_exclude}.
 */
public final class MobFilters {
    public static final TagKey<EntityType<?>> HOSTILE_INCLUDE = tag("hostile_include");
    public static final TagKey<EntityType<?>> HOSTILE_EXCLUDE = tag("hostile_exclude");
    public static final TagKey<EntityType<?>> NEUTRAL_INCLUDE = tag("neutral_include");
    public static final TagKey<EntityType<?>> NEUTRAL_EXCLUDE = tag("neutral_exclude");

    private MobFilters() {}

    /** Whether the include list for this temperament names the type. PASSIVE has no lists. */
    public static boolean isIncluded(MobGroup temperament, EntityType<?> type) {
        return switch (temperament) {
            case HOSTILE -> type.is(HOSTILE_INCLUDE) || BorderConfig.hostileInclude().matches(type);
            case NEUTRAL -> type.is(NEUTRAL_INCLUDE) || BorderConfig.neutralInclude().matches(type);
            case PASSIVE -> false;
        };
    }

    /** Whether the exclude list for this temperament names the type. PASSIVE has no lists. */
    public static boolean isExcluded(MobGroup temperament, EntityType<?> type) {
        return switch (temperament) {
            case HOSTILE -> type.is(HOSTILE_EXCLUDE) || BorderConfig.hostileExclude().matches(type);
            case NEUTRAL -> type.is(NEUTRAL_EXCLUDE) || BorderConfig.neutralExclude().matches(type);
            case PASSIVE -> false;
        };
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, MobSpawnBorder.id(name));
    }
}

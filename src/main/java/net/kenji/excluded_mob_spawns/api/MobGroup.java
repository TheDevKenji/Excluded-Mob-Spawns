package net.kenji.excluded_mob_spawns.api;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Behavioural groups a mob can fall into. A {@link SpawnControlLevel} decides which groups it blocks.
 *
 * <p>Classification order:
 * <ol>
 *   <li>Entity type tags {@code #excluded_mob_spawns:hostile}, {@code #excluded_mob_spawns:neutral},
 *       {@code #excluded_mob_spawns:passive} (datapack overrides, checked in that order).</li>
 *   <li>{@link NeutralMob} (endermen, wolves, bees, zombified piglins, ...) is NEUTRAL.</li>
 *   <li>{@link Enemy} or {@link MobCategory#MONSTER} is HOSTILE.</li>
 *   <li>Everything else is PASSIVE.</li>
 * </ol>
 */
public enum MobGroup {
    /** Attacks the player unprompted. */
    HOSTILE,
    /** Passive unless provoked. */
    NEUTRAL,
    /** Never attacks (animals, villagers, ambient and water creatures). */
    PASSIVE;

    public static final TagKey<EntityType<?>> HOSTILE_TAG = tag("hostile");
    public static final TagKey<EntityType<?>> NEUTRAL_TAG = tag("neutral");
    public static final TagKey<EntityType<?>> PASSIVE_TAG = tag("passive");

    public static MobGroup classify(Mob mob) {
        EntityType<?> type = mob.getType();
        if (type.is(HOSTILE_TAG)) return HOSTILE;
        if (type.is(NEUTRAL_TAG)) return NEUTRAL;
        if (type.is(PASSIVE_TAG)) return PASSIVE;
        if (mob instanceof NeutralMob) return NEUTRAL;
        if (mob instanceof Enemy || type.getCategory() == MobCategory.MONSTER) return HOSTILE;
        return PASSIVE;
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, MobSpawnBorder.id(name));
    }
}

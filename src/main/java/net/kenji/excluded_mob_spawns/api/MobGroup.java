package net.kenji.excluded_mob_spawns.api;

import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Behavioural groups a mob can fall into. A {@link SpawnControlLevel} decides which groups it blocks.
 *
 * <p>How a mob is classified ({@link #classify(Mob)}):
 * <ol>
 *   <li>Its <b>temperament</b> ({@link #temperament(Mob)}): {@link NeutralMob} is NEUTRAL
 *       (endermen, wolves, bees, iron golems, ...), otherwise {@link Enemy} or
 *       {@link MobCategory#MONSTER} is HOSTILE, otherwise PASSIVE.</li>
 *   <li><b>Animal exemption</b> ({@link #isAnimalExempt(Mob)}): an {@link AgeableMob} or {@link WaterAnimal}
 *       that is not an {@link Enemy} counts as PASSIVE even if it is neutral (wolves, bees, llamas,
 *       dolphins, modded animals). Hoglins are Enemy, so they stay hostile.</li>
 *   <li><b>Include/exclude lists</b> ({@link MobFilters}, from tags and config) adjust the result, but only
 *       for the list that matches the mob's temperament. An entry in the wrong list is ignored:
 *       <ul>
 *         <li>exclude: a mob that would count as HOSTILE/NEUTRAL counts as PASSIVE instead (spawns pass).</li>
 *         <li>include: an exempt animal counts as its temperament again (spawns get blocked).</li>
 *       </ul></li>
 * </ol>
 */
public enum MobGroup {
    /** Attacks the player unprompted. */
    HOSTILE,
    /** Passive unless provoked. */
    NEUTRAL,
    /** Never attacks, or an exempt animal (villagers, farm animals, ambient and water creatures). */
    PASSIVE;

    /** The group a mob ends up in after the animal exemption and the include/exclude lists. */
    public static MobGroup classify(Mob mob) {
        MobGroup temperament = temperament(mob);
        if (temperament == PASSIVE) return PASSIVE;
        EntityType<?> type = mob.getType();
        if (isAnimalExempt(mob)) {
            // Not blocked by default; an include entry opts it back in.
            return MobFilters.isIncluded(temperament, type) ? temperament : PASSIVE;
        }
        // Blocked by default; an exclude entry lets it through.
        return MobFilters.isExcluded(temperament, type) ? PASSIVE : temperament;
    }

    /** The mob's raw behaviour, before the exemption and lists. Decides which lists apply to it. */
    public static MobGroup temperament(Mob mob) {
        if (mob instanceof NeutralMob) return NEUTRAL;
        if (mob instanceof Enemy || mob.getType().getCategory() == MobCategory.MONSTER) return HOSTILE;
        return PASSIVE;
    }

    /** Animals (breedable or water creatures) that aren't enemies are never blocked unless included. */
    public static boolean isAnimalExempt(Mob mob) {
        return (mob instanceof AgeableMob || mob instanceof WaterAnimal) && !(mob instanceof Enemy);
    }
}

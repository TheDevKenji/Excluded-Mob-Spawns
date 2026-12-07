package net.kenji.excluded_mob_spawns.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Describes what a border torch type blocks. Each border torch block carries one level
 * (see {@link IBorderTorch#getSpawnControlLevel()}).
 *
 * <p>Create new levels with {@link #builder(ResourceLocation)} and register them with
 * {@link SpawnControlLevels#register(SpawnControlLevel)}. For rules that don't fit the
 * group model (e.g. "only undead", "everything except villagers") subclass this and
 * override {@link #shouldBlock(Mob, MobSpawnType)}.
 */
public class SpawnControlLevel {
    private final ResourceLocation id;
    private final int tier;
    private final Set<MobGroup> blockedGroups;
    private final int color;

    protected SpawnControlLevel(ResourceLocation id, int tier, Set<MobGroup> blockedGroups, int color) {
        this.id = Objects.requireNonNull(id);
        this.tier = tier;
        this.blockedGroups = blockedGroups.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(EnumSet.copyOf(blockedGroups));
        this.color = color;
    }

    public ResourceLocation getId() {
        return id;
    }

    /** Strength of this level. Purely informational for now; higher means "blocks more". */
    public int getTier() {
        return tier;
    }

    public Set<MobGroup> getBlockedGroups() {
        return blockedGroups;
    }

    public boolean blocks(MobGroup group) {
        return blockedGroups.contains(group);
    }

    /** RGB colour used for this level's borders in the gizmo renderer. */
    public int getColor() {
        return color;
    }

    /**
     * Whether a mob spawning inside a border of this level should be blocked.
     * The spawn reason filter from the config has already been applied when this is called.
     */
    public boolean shouldBlock(Mob mob, MobSpawnType spawnType) {
        return blocks(MobGroup.classify(mob));
    }

    @Override
    public String toString() {
        return "SpawnControlLevel[" + id + ", tier=" + tier + ", blocks=" + blockedGroups + "]";
    }

    public static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    public static final class Builder {
        private final ResourceLocation id;
        private int tier = 1;
        private final EnumSet<MobGroup> groups = EnumSet.noneOf(MobGroup.class);
        private int color = 0x55FFFF;

        private Builder(ResourceLocation id) {
            this.id = id;
        }

        public Builder tier(int tier) {
            this.tier = tier;
            return this;
        }

        public Builder blocks(MobGroup... groups) {
            Collections.addAll(this.groups, groups);
            return this;
        }

        public Builder color(int rgb) {
            this.color = rgb & 0xFFFFFF;
            return this;
        }

        public SpawnControlLevel build() {
            return new SpawnControlLevel(id, tier, groups, color);
        }
    }
}

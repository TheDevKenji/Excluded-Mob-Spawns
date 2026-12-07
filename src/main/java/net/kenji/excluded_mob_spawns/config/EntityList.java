package net.kenji.excluded_mob_spawns.config;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A config list of entity ids ({@code "minecraft:wolf"}) and entity tags ({@code "#minecraft:raiders"}),
 * resolved once. Malformed or unknown entries are skipped silently, so a typo or a mob from a mod
 * that isn't installed never breaks the config.
 */
public final class EntityList {
    public static final EntityList EMPTY = new EntityList(Set.of(), List.of());

    private final Set<EntityType<?>> types;
    private final List<TagKey<EntityType<?>>> tags;

    private EntityList(Set<EntityType<?>> types, List<TagKey<EntityType<?>>> tags) {
        this.types = types;
        this.tags = tags;
    }

    public static EntityList parse(List<? extends String> entries) {
        Set<EntityType<?>> types = new HashSet<>();
        List<TagKey<EntityType<?>>> tags = new ArrayList<>();
        for (String raw : entries) {
            if (raw == null) continue;
            String s = raw.trim();
            if (s.startsWith("#")) {
                ResourceLocation id = ResourceLocation.tryParse(s.substring(1));
                if (id != null) tags.add(TagKey.create(Registries.ENTITY_TYPE, id));
            } else {
                ResourceLocation id = ResourceLocation.tryParse(s);
                if (id != null && ForgeRegistries.ENTITY_TYPES.containsKey(id)) {
                    types.add(ForgeRegistries.ENTITY_TYPES.getValue(id));
                }
            }
        }
        return new EntityList(Set.copyOf(types), List.copyOf(tags));
    }

    public boolean matches(EntityType<?> type) {
        if (types.contains(type)) return true;
        for (TagKey<EntityType<?>> tag : tags) {
            if (type.is(tag)) return true;
        }
        return false;
    }
}

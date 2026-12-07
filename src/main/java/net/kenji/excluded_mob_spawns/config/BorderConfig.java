package net.kenji.excluded_mob_spawns.config;

import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Server config (saved per world in serverconfig/excluded_mob_spawns-server.toml). */
public final class BorderConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue MAX_BORDER_SPAN;
    public static final ForgeConfigSpec.IntValue MAX_POINTS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOCKED_SPAWN_TYPES;

    private static volatile Set<MobSpawnType> cachedSpawnTypes;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("borders");
        MAX_BORDER_SPAN = b
                .comment("Largest width/depth (in blocks) a single border may cover on the X or Z axis.")
                .defineInRange("maxBorderSpan", 256, 3, 2048);
        MAX_POINTS = b
                .comment("Maximum number of torches in a single border.")
                .defineInRange("maxPoints", 128, 3, 4096);
        b.pop();

        b.push("spawning");
        BLOCKED_SPAWN_TYPES = b
                .comment("Spawn reasons that borders block. Values are MobSpawnType names, e.g.",
                        "NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, PATROL, REINFORCEMENT, EVENT, JOCKEY.",
                        "Spawn eggs, commands, breeding and conversions are left alone by default.")
                .defineListAllowEmpty(List.of("blockedSpawnTypes"),
                        () -> List.of("NATURAL", "CHUNK_GENERATION", "PATROL", "REINFORCEMENT", "EVENT"),
                        o -> o instanceof String s && parse(s) != null);
        b.pop();
        SPEC = b.build();
    }

    private BorderConfig() {}

    public static boolean isBlockedSpawnType(MobSpawnType type) {
        Set<MobSpawnType> set = cachedSpawnTypes;
        if (set == null) {
            set = EnumSet.noneOf(MobSpawnType.class);
            for (String s : BLOCKED_SPAWN_TYPES.get()) {
                MobSpawnType t = parse(s);
                if (t != null) set.add(t);
            }
            cachedSpawnTypes = set;
        }
        return set.contains(type);
    }

    /** Called when the config reloads. */
    public static void invalidate() {
        cachedSpawnTypes = null;
    }

    private static MobSpawnType parse(String s) {
        try {
            return MobSpawnType.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

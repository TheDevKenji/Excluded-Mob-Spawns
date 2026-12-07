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

    public static final ForgeConfigSpec.BooleanValue ACTIVE_IN_CAVES;
    public static final ForgeConfigSpec.IntValue CAVE_Y_LEVEL;
    public static final ForgeConfigSpec.BooleanValue NO_SKY_IS_CAVE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CAVE_RULE_DIMENSIONS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_DIMENSIONS;
    public static final ForgeConfigSpec.BooleanValue BLOCK_NON_LIGHT_SPAWNS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> NON_LIGHT_MOBS;

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> HOSTILE_INCLUDE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> HOSTILE_EXCLUDE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> NEUTRAL_INCLUDE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> NEUTRAL_EXCLUDE;

    private static volatile Set<MobSpawnType> cachedSpawnTypes;
    private static volatile EntityList nonLightMobs;
    private static volatile java.util.Set<String> caveRuleDimensions;
    private static volatile java.util.Set<String> disabledDimensions;
    private static volatile EntityList hostileInclude;
    private static volatile EntityList hostileExclude;
    private static volatile EntityList neutralInclude;
    private static volatile EntityList neutralExclude;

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
                .comment("Light-based spawn reasons that borders block. Values are MobSpawnType names, e.g.",
                        "NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, JOCKEY.",
                        "Mob spawners (SPAWNER), spawn eggs, commands, breeding and conversions are left alone by default.",
                        "Non-light spawns (patrols, raids, reinforcements, summons, phantoms...) are controlled by",
                        "blockNonLightSpawns instead, whatever this list says.")
                .defineListAllowEmpty(List.of("blockedSpawnTypes"),
                        () -> List.of("NATURAL", "CHUNK_GENERATION"),
                        o -> o instanceof String s && parse(s) != null);
        BLOCK_NON_LIGHT_SPAWNS = b
                .comment("Whether borders also block spawns that don't depend on darkness: raids and patrols (EVENT, PATROL),",
                        "zombie reinforcements (REINFORCEMENT), summons such as wardens, vexes and iron golems",
                        "(TRIGGERED, MOB_SUMMONED), and mobs listed in nonLightMobs / #excluded_mob_spawns:non_light_spawns",
                        "(phantoms by default). Default false: these can still spawn inside borders.")
                .define("blockNonLightSpawns", false);
        NON_LIGHT_MOBS = b
                .comment("Extra mobs whose natural spawns ignore light and should count as non-light spawns",
                        "(entity ids or #tags). Adds to the #excluded_mob_spawns:non_light_spawns tag, which holds phantoms.")
                .defineListAllowEmpty(List.of("nonLightMobs"), List::of, o -> o instanceof String);
        b.pop();

        b.push("areas");
        ACTIVE_IN_CAVES = b
                .comment("Excluded Mob Spawns Active In Caves: whether borders also block spawns below caveYLevel.",
                        "Default false, so caves under a border still spawn mobs normally. When false, the Warding Wand",
                        "also refuses torches placed below caveYLevel.")
                .define("activeInCaves", false);
        CAVE_Y_LEVEL = b
                .comment("Cave Y Level: spawns below this Y count as cave spawns. Raise or lower it for world generation",
                        "mods that change cave heights. Borders are also drawn down to this level.")
                .defineInRange("caveYLevel", 50, -2048, 2048);
        NO_SKY_IS_CAVE = b
                .comment("Also treat spawn spots that can't see the sky as caves, even above caveYLevel (catches mountain",
                        "caves and overhangs). Off by default because it also affects roofed buildings.")
                .define("noSkyAccessIsCave", false);
        CAVE_RULE_DIMENSIONS = b
                .comment("Dimensions where the cave rules above apply. Elsewhere borders cover every Y level.",
                        "The Nether and End are left out by default because their layout has no surface/cave split.")
                .defineListAllowEmpty(List.of("caveRuleDimensions"), () -> List.of("minecraft:overworld"), o -> o instanceof String);
        DISABLED_DIMENSIONS = b
                .comment("Dimensions where borders never block spawns (they can still be built and are still drawn).")
                .defineListAllowEmpty(List.of("disabledDimensions"), List::of, o -> o instanceof String);
        b.pop();

        b.push("mobs");
        b.comment("Fine-tune which mobs borders block. Entries are entity ids (\"minecraft:wolf\") or entity",
                "tags (\"#minecraft:raiders\"). Each list only applies to mobs of its own kind: a hostile mob in a",
                "neutral list (or the other way round) is ignored, and so are unknown ids.",
                "These lists add to the matching entity tags #excluded_mob_spawns:<list_name>.",
                "Animals (breedable or water mobs that aren't enemies) are never blocked unless included.");
        HOSTILE_INCLUDE = entityList(b, "hostileInclude",
                "Hostile mobs that would NOT be blocked (because they count as animals) but should be.");
        HOSTILE_EXCLUDE = entityList(b, "hostileExclude",
                "Hostile mobs that would be blocked but should be allowed to spawn.");
        NEUTRAL_INCLUDE = entityList(b, "neutralInclude",
                "Neutral mobs that would NOT be blocked (e.g. wolves, bees, because they count as animals) but should be.");
        NEUTRAL_EXCLUDE = entityList(b, "neutralExclude",
                "Neutral mobs that would be blocked (e.g. endermen) but should be allowed to spawn.");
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

    public static EntityList nonLightMobs() {
        EntityList l = nonLightMobs;
        if (l == null) nonLightMobs = l = load(NON_LIGHT_MOBS);
        return l;
    }

    public static java.util.Set<String> caveRuleDimensions() {
        java.util.Set<String> s = caveRuleDimensions;
        if (s == null) caveRuleDimensions = s = loadStrings(CAVE_RULE_DIMENSIONS);
        return s;
    }

    public static java.util.Set<String> disabledDimensions() {
        java.util.Set<String> s = disabledDimensions;
        if (s == null) disabledDimensions = s = loadStrings(DISABLED_DIMENSIONS);
        return s;
    }

    public static EntityList hostileInclude() {
        EntityList l = hostileInclude;
        if (l == null) hostileInclude = l = load(HOSTILE_INCLUDE);
        return l;
    }

    public static EntityList hostileExclude() {
        EntityList l = hostileExclude;
        if (l == null) hostileExclude = l = load(HOSTILE_EXCLUDE);
        return l;
    }

    public static EntityList neutralInclude() {
        EntityList l = neutralInclude;
        if (l == null) neutralInclude = l = load(NEUTRAL_INCLUDE);
        return l;
    }

    public static EntityList neutralExclude() {
        EntityList l = neutralExclude;
        if (l == null) neutralExclude = l = load(NEUTRAL_EXCLUDE);
        return l;
    }

    /** Called when the config loads or reloads (including edits made in game with Configured). */
    public static void invalidate() {
        cachedSpawnTypes = null;
        nonLightMobs = null;
        caveRuleDimensions = null;
        disabledDimensions = null;
        hostileInclude = null;
        hostileExclude = null;
        neutralInclude = null;
        neutralExclude = null;
    }

    private static ForgeConfigSpec.ConfigValue<List<? extends String>> entityList(ForgeConfigSpec.Builder b, String name, String comment) {
        // Accept any string: bad entries are skipped when the list is read instead of resetting the option.
        return b.comment(comment).defineListAllowEmpty(List.of(name), List::of, o -> o instanceof String);
    }

    private static java.util.Set<String> loadStrings(ForgeConfigSpec.ConfigValue<List<? extends String>> value) {
        try {
            java.util.Set<String> out = new java.util.HashSet<>();
            for (String str : value.get()) {
                net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(str.trim());
                if (id != null) out.add(id.toString());
            }
            return java.util.Set.copyOf(out);
        } catch (IllegalStateException notLoaded) {
            return java.util.Set.of();
        }
    }

    private static EntityList load(ForgeConfigSpec.ConfigValue<List<? extends String>> value) {
        try {
            return EntityList.parse(value.get());
        } catch (IllegalStateException notLoaded) {
            // Config isn't loaded (e.g. no world open yet): behave as if the list were empty.
            return EntityList.EMPTY;
        }
    }

    private static MobSpawnType parse(String s) {
        try {
            return MobSpawnType.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

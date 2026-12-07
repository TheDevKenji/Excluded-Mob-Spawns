package net.kenji.excluded_mob_spawns.api;

import net.kenji.excluded_mob_spawns.border.Border;
import net.kenji.excluded_mob_spawns.border.BorderSavedData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Read-only entry points for other mods (or later parts of this mod). Server side only. */
public final class MobSpawnBorderApi {
    private MobSpawnBorderApi() {}

    /** All completed borders in a dimension. */
    public static List<Border> getBorders(ServerLevel level) {
        return BorderSavedData.get(level).getBorders();
    }

    /** Borders that cover this column (any Y). */
    public static List<Border> getBordersAt(ServerLevel level, int x, int z) {
        return BorderSavedData.get(level).getBordersAt(x, z);
    }

    /** Whether a border would block this mob spawning at x/z. Ignores the spawn reason config. */
    public static boolean wouldBlock(ServerLevel level, Mob mob, int x, int z, MobSpawnType type) {
        for (Border border : getBordersAt(level, x, z)) {
            SpawnControlLevel control = border.getSpawnControlLevel();
            if (control != null && control.shouldBlock(mob, type)) return true;
        }
        return false;
    }

    /** Resolves the spawn control level for a border type id (a torch block id). */
    public static SpawnControlLevel getLevelForType(ResourceLocation borderType) {
        Block block = ForgeRegistries.BLOCKS.getValue(borderType);
        return block instanceof IBorderTorch torch ? torch.getSpawnControlLevel() : null;
    }
}

package net.kenji.excluded_mob_spawns.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Implemented by any block that can be linked into a spawn border with the Warding Wand.
 *
 * <p>Each border type is identified by {@link #getBorderType()}. Borders of different types
 * never interact: they can overlap, and a torch can only join borders of its own type.
 * A wall-mounted variant should return its standing block from {@link #getBorderBlock()}
 * so both variants share one border type.
 */
public interface IBorderTorch {
    SpawnControlLevel getSpawnControlLevel();

    /** The block whose registry id names this torch's border type. Usually {@code this}. */
    Block getBorderBlock();

    default ResourceLocation getBorderType() {
        return ForgeRegistries.BLOCKS.getKey(getBorderBlock());
    }
}

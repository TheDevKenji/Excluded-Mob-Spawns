package net.kenji.excluded_mob_spawns.api;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Lets a block borrow a vanilla block's identity in shader packs.
 *
 * <p>Shader packs (Eclipse, Complementary, BSL, ...) decide light colour per block from their
 * {@code block.properties} file, which lists block ids by name. Modded blocks aren't listed, so they
 * get no coloured light. With Oculus installed, every block implementing this interface is given the
 * same shader id as the state returned here (see {@code ShaderLightCompat}), so e.g. a torch that
 * returns a soul torch state glows soul-torch blue in any pack that colours soul torches.
 */
public interface IShaderLightAlias {
    /** The vanilla state shader packs should treat {@code state} as. Null for no alias. */
    BlockState getShaderAlias(BlockState state);
}

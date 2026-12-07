package net.kenji.excluded_mob_spawns.registry;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.api.SpawnControlLevels;
import net.kenji.excluded_mob_spawns.block.BorderTorchBlock;
import net.kenji.excluded_mob_spawns.block.BorderWallTorchBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MobSpawnBorder.MOD_ID);

    /** Ward Torch: blocks hostile and neutral spawns. Add new torch tiers the same way. */
    public static final RegistryObject<BorderTorchBlock> WARD_TORCH = BLOCKS.register("ward_torch",
            () -> new BorderTorchBlock(BlockBehaviour.Properties.copy(Blocks.SOUL_TORCH),
                    ParticleTypes.SOUL_FIRE_FLAME, SpawnControlLevels.HOSTILE_AND_NEUTRAL));

    public static final RegistryObject<BorderWallTorchBlock> WARD_WALL_TORCH = BLOCKS.register("ward_wall_torch",
            () -> new BorderWallTorchBlock(BlockBehaviour.Properties.copy(Blocks.SOUL_WALL_TORCH).lootFrom(WARD_TORCH),
                    ParticleTypes.SOUL_FIRE_FLAME, WARD_TORCH));

    private ModBlocks() {}
}

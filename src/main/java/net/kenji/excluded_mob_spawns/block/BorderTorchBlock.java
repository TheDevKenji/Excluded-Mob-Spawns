package net.kenji.excluded_mob_spawns.block;

import net.kenji.excluded_mob_spawns.api.IBorderTorch;
import net.kenji.excluded_mob_spawns.api.IShaderLightAlias;
import net.kenji.excluded_mob_spawns.api.SpawnControlLevel;
import net.kenji.excluded_mob_spawns.border.BorderEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Standing border torch. Behaves exactly like a soul torch (same properties, light level and
 * soul flame particles, see {@code ModBlocks}); vanilla's soul torch is a plain {@link TorchBlock}
 * instance rather than its own class, so this extends TorchBlock and copies the soul torch's properties.
 */
public class BorderTorchBlock extends TorchBlock implements IBorderTorch, IShaderLightAlias {
    private final SpawnControlLevel spawnControlLevel;

    public BorderTorchBlock(Properties properties, ParticleOptions flameParticle, SpawnControlLevel spawnControlLevel) {
        super(properties, flameParticle);
        this.spawnControlLevel = spawnControlLevel;
    }

    @Override
    public SpawnControlLevel getSpawnControlLevel() {
        return spawnControlLevel;
    }

    /** Shader packs light this like a soul torch (blue). Override for torches that should glow differently. */
    @Override
    public BlockState getShaderAlias(BlockState state) {
        return Blocks.SOUL_TORCH.defaultBlockState();
    }

    @Override
    public Block getBorderBlock() {
        return this;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        BorderEvents.onTorchRemoved(state, level, pos, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}

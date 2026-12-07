package net.kenji.excluded_mob_spawns.block;

import net.kenji.excluded_mob_spawns.api.IBorderTorch;
import net.kenji.excluded_mob_spawns.api.SpawnControlLevel;
import net.kenji.excluded_mob_spawns.border.BorderEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** Wall-mounted variant. Shares its border type with the standing torch it belongs to. */
public class BorderWallTorchBlock extends WallTorchBlock implements IBorderTorch {
    private final Supplier<? extends BorderTorchBlock> standing;

    public BorderWallTorchBlock(Properties properties, ParticleOptions flameParticle, Supplier<? extends BorderTorchBlock> standing) {
        super(properties, flameParticle);
        this.standing = standing;
    }

    @Override
    public SpawnControlLevel getSpawnControlLevel() {
        return standing.get().getSpawnControlLevel();
    }

    @Override
    public Block getBorderBlock() {
        return standing.get();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        BorderEvents.onTorchRemoved(state, level, pos, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}

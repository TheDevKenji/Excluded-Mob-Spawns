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
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** Wall-mounted variant. Shares its border type with the standing torch it belongs to. */
public class BorderWallTorchBlock extends WallTorchBlock implements IBorderTorch, IShaderLightAlias {
    private final Supplier<? extends BorderTorchBlock> standing;

    public BorderWallTorchBlock(Properties properties, ParticleOptions flameParticle, Supplier<? extends BorderTorchBlock> standing) {
        super(properties, flameParticle);
        this.standing = standing;
    }

    @Override
    public SpawnControlLevel getSpawnControlLevel() {
        return standing.get().getSpawnControlLevel();
    }

    /** Uses the standing torch's alias, turned into its wall form with this torch's facing. */
    @Override
    public BlockState getShaderAlias(BlockState state) {
        BorderTorchBlock torch = this.standing.get();
        BlockState alias = torch.getShaderAlias(torch.defaultBlockState());
        if (alias == null) return null;
        Block wall = null;
        if (alias.is(Blocks.SOUL_TORCH)) wall = Blocks.SOUL_WALL_TORCH;
        else if (alias.is(Blocks.TORCH)) wall = Blocks.WALL_TORCH;
        else if (alias.is(Blocks.REDSTONE_TORCH)) wall = Blocks.REDSTONE_WALL_TORCH;
        if (wall == null) return alias;
        BlockState wallState = wall.defaultBlockState().setValue(FACING, state.getValue(FACING));
        // Redstone torches also have a LIT property; copy it from the standing alias.
        if (wallState.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)
                && alias.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
            wallState = wallState.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,
                    alias.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT));
        }
        return wallState;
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

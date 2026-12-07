package net.kenji.excluded_mob_spawns.border;

import net.kenji.excluded_mob_spawns.api.IBorderTorch;
import net.kenji.excluded_mob_spawns.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Hooks called from the border torch blocks. */
public final class BorderEvents {
    private BorderEvents() {}

    /** Called from {@code onRemove}. Drops the torch from its border and from any edit session. */
    public static void onTorchRemoved(BlockState state, Level level, BlockPos pos, BlockState newState) {
        if (level.isClientSide || !(level instanceof ServerLevel server)) return;
        if (!(state.getBlock() instanceof IBorderTorch torch)) return;
        // Same border type still there (e.g. a blockstate change): nothing to do.
        if (newState.getBlock() instanceof IBorderTorch other && other.getBorderType().equals(torch.getBorderType())) return;

        ResourceLocation type = torch.getBorderType();
        BorderEditManager.onTorchRemoved(server, type, pos);
        if (BorderSavedData.get(server).removePoint(type, pos)) {
            ModNetwork.syncBorders(server);
        }
    }
}

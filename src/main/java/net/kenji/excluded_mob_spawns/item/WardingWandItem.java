package net.kenji.excluded_mob_spawns.item;

import net.kenji.excluded_mob_spawns.api.IBorderTorch;
import net.kenji.excluded_mob_spawns.border.BorderEditManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The tool that links border torches.
 * <ul>
 *   <li>Right click a torch: start editing (or add/remove that torch while editing).</li>
 *   <li>Right click the first torch again: finish the loop and save the border.</li>
 *   <li>Left click: cancel and revert (handled in {@code ClientInputHandler} / {@code PlayerEventHandler}).</li>
 * </ul>
 */
public class WardingWandItem extends Item {
    public WardingWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockState state = level.getBlockState(context.getClickedPos());
        if (!(state.getBlock() instanceof IBorderTorch torch)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && context.getPlayer() instanceof ServerPlayer player) {
            BorderEditManager.onTorchClicked(player, (ServerLevel) level, context.getClickedPos().immutable(), torch);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player) {
        // Never break blocks with the wand; left click is reserved for cancelling an edit.
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.excluded_mob_spawns.warding_wand.tooltip.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.excluded_mob_spawns.warding_wand.tooltip.2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.excluded_mob_spawns.warding_wand.tooltip.3").withStyle(ChatFormatting.GRAY));
    }
}

package net.kenji.excluded_mob_spawns.event;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.border.BorderEditManager;
import net.kenji.excluded_mob_spawns.item.WardingWandItem;
import net.kenji.excluded_mob_spawns.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps clients' border caches in sync and ends edit sessions when they can't continue. */
@Mod.EventBusSubscriber(modid = MobSpawnBorder.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerEventHandler {
    private PlayerEventHandler() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.sendBordersTo(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BorderEditManager.discard(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BorderEditManager.cancel(player, false);
            ModNetwork.sendBordersTo(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BorderEditManager.cancel(player, false);
            ModNetwork.sendBordersTo(player);
        }
    }

    /**
     * Server-side fallback for left clicking a block with the wand: never break it, and cancel the
     * edit. The client normally intercepts the click first (see ClientInputHandler).
     */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof WardingWandItem)) return;
        if (event.getEntity() instanceof ServerPlayer player && BorderEditManager.isEditing(player)) {
            event.setCanceled(true);
            BorderEditManager.cancel(player, true);
        }
    }
}

package net.kenji.excluded_mob_spawns.client;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.item.WardingWandItem;
import net.kenji.excluded_mob_spawns.network.ModNetwork;
import net.kenji.excluded_mob_spawns.network.packet.ServerboundCancelEditPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MobSpawnBorder.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEventHandler {
    private ClientEventHandler() {}

    /**
     * Left click (attack/break) with the wand while editing cancels the edit. Handled on the
     * client so it works on blocks and in the air, and so the click never starts breaking a block.
     */
    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (!(player.getItemInHand(event.getHand()).getItem() instanceof WardingWandItem)) return;
        if (!ClientBorderCache.isEditing()) return;
        event.setCanceled(true);
        event.setSwingHand(true);
        ModNetwork.sendToServer(new ServerboundCancelEditPacket());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientBorderCache.clear();
    }
}

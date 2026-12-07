package net.kenji.excluded_mob_spawns.network.packet;

import net.kenji.excluded_mob_spawns.border.BorderEditManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Sent when the player left clicks with the wand while editing. */
public record ServerboundCancelEditPacket() {
    public void encode(FriendlyByteBuf buf) {}

    public static ServerboundCancelEditPacket decode(FriendlyByteBuf buf) {
        return new ServerboundCancelEditPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) BorderEditManager.cancel(player, true);
        });
        ctx.get().setPacketHandled(true);
    }
}

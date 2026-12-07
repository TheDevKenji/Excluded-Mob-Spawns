package net.kenji.excluded_mob_spawns.network.packet;

import net.kenji.excluded_mob_spawns.border.Border;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Every completed border in the player's current dimension. */
public record ClientboundSyncBordersPacket(List<Border> borders) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(borders.size());
        for (Border b : borders) b.write(buf);
    }

    public static ClientboundSyncBordersPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Border> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(Border.read(buf));
        return new ClientboundSyncBordersPacket(list);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> net.kenji.excluded_mob_spawns.client.ClientBorderCache.setBorders(borders)));
        ctx.get().setPacketHandled(true);
    }
}

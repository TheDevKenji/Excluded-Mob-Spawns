package net.kenji.excluded_mob_spawns.network.packet;

import net.kenji.excluded_mob_spawns.border.Border;
import net.kenji.excluded_mob_spawns.border.BorderEditSession;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** The local player's edit session, or "no session" when {@code type} is null. */
public record ClientboundEditSessionPacket(@Nullable ResourceLocation type, @Nullable UUID editingId, List<BlockPos> points) {
    public static ClientboundEditSessionPacket of(@Nullable BorderEditSession session) {
        if (session == null) return new ClientboundEditSessionPacket(null, null, List.of());
        return new ClientboundEditSessionPacket(session.getType(), session.getEditingId(), List.copyOf(session.getPoints()));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(type != null);
        if (type == null) return;
        buf.writeResourceLocation(type);
        buf.writeBoolean(editingId != null);
        if (editingId != null) buf.writeUUID(editingId);
        Border.writePoints(buf, points);
    }

    public static ClientboundEditSessionPacket decode(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) return new ClientboundEditSessionPacket(null, null, List.of());
        ResourceLocation type = buf.readResourceLocation();
        UUID editing = buf.readBoolean() ? buf.readUUID() : null;
        return new ClientboundEditSessionPacket(type, editing, Border.readPoints(buf));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> net.kenji.excluded_mob_spawns.client.ClientBorderCache.setSession(type, editingId, points)));
        ctx.get().setPacketHandled(true);
    }
}

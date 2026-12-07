package net.kenji.excluded_mob_spawns.network;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.border.BorderEditSession;
import net.kenji.excluded_mob_spawns.border.BorderSavedData;
import net.kenji.excluded_mob_spawns.network.packet.ClientboundEditSessionPacket;
import net.kenji.excluded_mob_spawns.network.packet.ClientboundSyncBordersPacket;
import net.kenji.excluded_mob_spawns.network.packet.ServerboundCancelEditPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import javax.annotation.Nullable;
import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            MobSpawnBorder.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered;

    private ModNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.registerMessage(id++, ClientboundSyncBordersPacket.class, ClientboundSyncBordersPacket::encode,
                ClientboundSyncBordersPacket::decode, ClientboundSyncBordersPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ClientboundEditSessionPacket.class, ClientboundEditSessionPacket::encode,
                ClientboundEditSessionPacket::decode, ClientboundEditSessionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ServerboundCancelEditPacket.class, ServerboundCancelEditPacket::encode,
                ServerboundCancelEditPacket::decode, ServerboundCancelEditPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** Sends the full border list of a dimension to everyone in it. */
    public static void syncBorders(ServerLevel level) {
        CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension),
                new ClientboundSyncBordersPacket(BorderSavedData.get(level).getBorders()));
    }

    public static void sendBordersTo(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundSyncBordersPacket(BorderSavedData.get(player.serverLevel()).getBorders()));
    }

    /** Sends the player's edit session, or clears it on the client when null. */
    public static void sendSession(ServerPlayer player, @Nullable BorderEditSession session) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), ClientboundEditSessionPacket.of(session));
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }
}

package net.kenji.excluded_mob_spawns.border;

import net.kenji.excluded_mob_spawns.api.IBorderTorch;
import net.kenji.excluded_mob_spawns.config.BorderConfig;
import net.kenji.excluded_mob_spawns.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-side owner of every player's edit session and the rules for wand clicks. */
public final class BorderEditManager {
    private static final Map<UUID, BorderEditSession> SESSIONS = new ConcurrentHashMap<>();

    private BorderEditManager() {}

    @Nullable
    public static BorderEditSession getSession(ServerPlayer player) {
        return SESSIONS.get(player.getUUID());
    }

    public static boolean isEditing(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    /** Right click on a border torch with the Warding Wand. */
    public static void onTorchClicked(ServerPlayer player, ServerLevel level, BlockPos pos, IBorderTorch torch) {
        ResourceLocation type = torch.getBorderType();
        BorderSavedData data = BorderSavedData.get(level);
        BorderEditSession session = SESSIONS.get(player.getUUID());

        // With cave spawns left alone, torches below the cave level can't be used (removing one already
        // in the current edit is still allowed).
        if (SpawnAreaRules.isCaveRuleActive(level.dimension()) && pos.getY() < SpawnAreaRules.caveYLevel()
                && (session == null || !session.contains(pos))) {
            msg(player, "message.excluded_mob_spawns.below_cave_level", ChatFormatting.RED, SpawnAreaRules.caveYLevel());
            return;
        }

        if (session == null) {
            startSession(player, level, pos, type, data);
            return;
        }
        if (!session.getDimension().equals(level.dimension())) {
            // Shouldn't happen (sessions end on dimension change) but be safe.
            cancel(player, false);
            startSession(player, level, pos, type, data);
            return;
        }
        if (!session.getType().equals(type)) {
            msg(player, "message.excluded_mob_spawns.wrong_type", ChatFormatting.RED);
            return;
        }

        if (pos.equals(session.getFirst())) {
            complete(player, level, session, data);
            return;
        }

        if (session.contains(pos)) {
            session.remove(pos);
            msg(player, "message.excluded_mob_spawns.point_removed", ChatFormatting.YELLOW, session.getPoints().size());
        } else {
            Border owner = data.findBorderWithPoint(type, pos);
            if (owner != null && !owner.getId().equals(session.getEditingId())) {
                msg(player, "message.excluded_mob_spawns.point_in_other_border", ChatFormatting.RED);
                return;
            }
            if (session.getPoints().size() >= BorderConfig.MAX_POINTS.get()) {
                msg(player, "message.excluded_mob_spawns.too_many_points", ChatFormatting.RED, BorderConfig.MAX_POINTS.get());
                return;
            }
            if (!fitsSpan(session.previewWith(pos))) {
                msg(player, "message.excluded_mob_spawns.too_large", ChatFormatting.RED, BorderConfig.MAX_BORDER_SPAN.get());
                return;
            }
            session.add(pos);
            msg(player, "message.excluded_mob_spawns.point_added", ChatFormatting.GREEN, session.getPoints().size());
        }
        ModNetwork.sendSession(player, session);
    }

    private static void startSession(ServerPlayer player, ServerLevel level, BlockPos pos, ResourceLocation type, BorderSavedData data) {
        Border existing = data.findBorderWithPoint(type, pos);
        BorderEditSession session;
        if (existing != null) {
            for (Map.Entry<UUID, BorderEditSession> e : SESSIONS.entrySet()) {
                if (existing.getId().equals(e.getValue().getEditingId())) {
                    msg(player, "message.excluded_mob_spawns.in_use", ChatFormatting.RED);
                    return;
                }
            }
            // Rotate so the clicked torch is first: it's the one that closes the loop again.
            List<BlockPos> pts = new ArrayList<>(existing.getPoints());
            int start = pts.indexOf(pos);
            List<BlockPos> rotated = new ArrayList<>(pts.size());
            for (int i = 0; i < pts.size(); i++) rotated.add(pts.get((start + i) % pts.size()));
            session = new BorderEditSession(level.dimension(), type, existing.getId(), rotated);
            msg(player, "message.excluded_mob_spawns.editing", ChatFormatting.AQUA);
        } else {
            session = new BorderEditSession(level.dimension(), type, null, List.of(pos));
            msg(player, "message.excluded_mob_spawns.started", ChatFormatting.AQUA);
        }
        SESSIONS.put(player.getUUID(), session);
        ModNetwork.sendSession(player, session);
    }

    private static void complete(ServerPlayer player, ServerLevel level, BorderEditSession session, BorderSavedData data) {
        List<BlockPos> pts = session.getPoints();
        SESSIONS.remove(player.getUUID());
        if (pts.size() < 3) {
            if (session.getEditingId() != null && data.removeBorder(session.getEditingId())) {
                msg(player, "message.excluded_mob_spawns.border_removed", ChatFormatting.YELLOW);
                ModNetwork.syncBorders(level);
            } else {
                msg(player, "message.excluded_mob_spawns.not_enough_points", ChatFormatting.RED);
            }
        } else {
            UUID id = session.getEditingId() != null ? session.getEditingId() : UUID.randomUUID();
            data.putBorder(new Border(id, session.getType(), pts));
            msg(player, "message.excluded_mob_spawns.completed", ChatFormatting.GREEN, pts.size());
            ModNetwork.syncBorders(level);
        }
        ModNetwork.sendSession(player, null);
    }

    /**
     * Left click with the wand: drop the session. The saved border was never touched,
     * so an edited border reverts and a new one never comes into existence.
     */
    public static boolean cancel(ServerPlayer player, boolean notify) {
        BorderEditSession removed = SESSIONS.remove(player.getUUID());
        if (removed == null) return false;
        if (notify) msg(player, "message.excluded_mob_spawns.cancelled", ChatFormatting.GRAY);
        ModNetwork.sendSession(player, null);
        return true;
    }

    /** Player left, died or changed dimension: drop silently. */
    public static void discard(UUID playerId) {
        SESSIONS.remove(playerId);
    }

    public static void clearAll() {
        SESSIONS.clear();
    }

    /** A torch was broken: take it out of every session that used it. */
    public static void onTorchRemoved(ServerLevel level, ResourceLocation type, BlockPos pos) {
        for (Map.Entry<UUID, BorderEditSession> e : SESSIONS.entrySet()) {
            BorderEditSession s = e.getValue();
            if (!s.getDimension().equals(level.dimension()) || !s.getType().equals(type) || !s.contains(pos)) continue;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(e.getKey());
            if (pos.equals(s.getFirst())) {
                SESSIONS.remove(e.getKey());
                if (player != null) {
                    msg(player, "message.excluded_mob_spawns.first_point_broken", ChatFormatting.RED);
                    ModNetwork.sendSession(player, null);
                }
            } else {
                s.remove(pos);
                if (player != null) ModNetwork.sendSession(player, s);
            }
        }
    }

    private static boolean fitsSpan(List<BlockPos> pts) {
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : pts) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minZ = Math.min(minZ, p.getZ());
            maxZ = Math.max(maxZ, p.getZ());
        }
        int max = BorderConfig.MAX_BORDER_SPAN.get();
        return maxX - minX + 1 <= max && maxZ - minZ + 1 <= max;
    }

    private static void msg(ServerPlayer player, String key, ChatFormatting color, Object... args) {
        player.displayClientMessage(Component.translatable(key, args).withStyle(color), true);
    }
}

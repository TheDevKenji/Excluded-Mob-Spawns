package net.kenji.excluded_mob_spawns.client;

import net.kenji.excluded_mob_spawns.border.Border;
import net.kenji.excluded_mob_spawns.border.BorderShape;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** Client copy of the borders in the current dimension plus the local player's edit session. */
@OnlyIn(Dist.CLIENT)
public final class ClientBorderCache {
    private static List<Border> borders = List.of();

    @Nullable private static ResourceLocation sessionType;
    @Nullable private static UUID sessionEditingId;
    private static List<BlockPos> sessionPoints = List.of();
    @Nullable private static BorderShape sessionShape;

    private ClientBorderCache() {}

    public static void setBorders(List<Border> list) {
        borders = List.copyOf(list);
    }

    public static void setSession(@Nullable ResourceLocation type, @Nullable UUID editingId, List<BlockPos> points) {
        sessionType = type;
        sessionEditingId = editingId;
        sessionPoints = List.copyOf(points);
        // The preview always closes the loop back to the first torch so you see the area you'd get.
        sessionShape = type == null || points.isEmpty() ? null : BorderShape.of(sessionPoints);
    }

    public static void clear() {
        borders = List.of();
        setSession(null, null, List.of());
    }

    public static List<Border> getBorders() { return borders; }

    public static boolean isEditing() { return sessionType != null; }

    @Nullable public static ResourceLocation getSessionType() { return sessionType; }

    @Nullable public static UUID getSessionEditingId() { return sessionEditingId; }

    public static List<BlockPos> getSessionPoints() { return sessionPoints; }

    @Nullable public static BorderShape getSessionShape() { return sessionShape; }
}

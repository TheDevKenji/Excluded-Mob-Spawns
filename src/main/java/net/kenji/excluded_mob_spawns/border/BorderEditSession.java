package net.kenji.excluded_mob_spawns.border;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * A player's in-progress border edit ("the state"). Nothing here touches the saved border
 * until the player closes the loop, so cancelling simply drops the session.
 */
public final class BorderEditSession {
    private final ResourceKey<Level> dimension;
    private final ResourceLocation type;
    @Nullable
    private final UUID editingId;
    private final List<BlockPos> points;

    /**
     * @param editingId the border being modified, or null when creating a new one
     * @param points    initial points; index 0 is the torch that started the session
     */
    public BorderEditSession(ResourceKey<Level> dimension, ResourceLocation type, @Nullable UUID editingId, List<BlockPos> points) {
        this.dimension = dimension;
        this.type = type;
        this.editingId = editingId;
        this.points = new ArrayList<>(points);
    }

    public ResourceKey<Level> getDimension() { return dimension; }

    public ResourceLocation getType() { return type; }

    @Nullable
    public UUID getEditingId() { return editingId; }

    public boolean isNewBorder() { return editingId == null; }

    public List<BlockPos> getPoints() { return Collections.unmodifiableList(points); }

    /** The torch that started the session. Clicking it again closes the loop. */
    public BlockPos getFirst() { return points.get(0); }

    public boolean contains(BlockPos pos) { return points.contains(pos); }

    public void remove(BlockPos pos) { points.remove(pos); }

    /**
     * Adds a torch. New borders grow in click order (the loop closes back to the first torch).
     * When editing an existing border the torch is inserted into whichever edge it lengthens
     * least, so extending a finished border doesn't scramble its shape.
     */
    public void add(BlockPos pos) {
        if (isNewBorder() || points.size() < 3) {
            points.add(pos);
            return;
        }
        int n = points.size();
        int bestIndex = n;
        double bestCost = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            BlockPos a = points.get(i);
            BlockPos b = points.get((i + 1) % n);
            double cost = dist(a, pos) + dist(pos, b) - dist(a, b);
            if (cost < bestCost) {
                bestCost = cost;
                bestIndex = i + 1;
            }
        }
        points.add(bestIndex, pos);
    }

    /** Points if pos were added, for size checks before committing. */
    public List<BlockPos> previewWith(BlockPos pos) {
        List<BlockPos> copy = new ArrayList<>(points);
        copy.add(pos);
        return copy;
    }

    private static double dist(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}

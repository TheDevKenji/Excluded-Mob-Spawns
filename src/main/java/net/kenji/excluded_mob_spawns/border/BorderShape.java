package net.kenji.excluded_mob_spawns.border;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.List;

/**
 * The set of XZ block columns covered by a border.
 *
 * <p>The torches are joined in order (last back to first) with 4-connected staircase edges,
 * then everything the edges enclose is filled. Edge cells count as inside. Y is ignored.
 * Self-intersecting loops are fine: every enclosed pocket is covered.
 */
public final class BorderShape {
    private final int originX;
    private final int originZ;
    private final int width;
    private final int depth;
    private final BitSet cells;
    private List<int[]> outline;
    private List<int[]> fillRuns;

    private BorderShape(int originX, int originZ, int width, int depth, BitSet cells) {
        this.originX = originX;
        this.originZ = originZ;
        this.width = width;
        this.depth = depth;
        this.cells = cells;
    }

    public static BorderShape of(List<BlockPos> points) {
        if (points.isEmpty()) {
            return new BorderShape(0, 0, 0, 0, new BitSet());
        }
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : points) {
            minX = Math.min(minX, p.getX());
            minZ = Math.min(minZ, p.getZ());
            maxX = Math.max(maxX, p.getX());
            maxZ = Math.max(maxZ, p.getZ());
        }
        // One cell of padding on every side so the outside flood fill can go all the way round.
        final int ox = minX - 1;
        final int oz = minZ - 1;
        final int w = maxX - minX + 3;
        final int d = maxZ - minZ + 3;
        final BitSet wall = new BitSet(w * d);

        int n = points.size();
        for (int i = 0; i < n; i++) {
            BlockPos a = points.get(i);
            BlockPos b = points.get((i + 1) % n);
            BorderRasterizer.line(a.getX(), a.getZ(), b.getX(), b.getZ(),
                    (x, z) -> wall.set((z - oz) * w + (x - ox)));
        }

        // Flood fill the outside from the padded corner. Anything not reached is inside.
        BitSet outside = new BitSet(w * d);
        int[] stack = new int[w * d];
        int sp = 0;
        stack[sp++] = 0;
        outside.set(0);
        while (sp > 0) {
            int idx = stack[--sp];
            int x = idx % w;
            int z = idx / w;
            if (x > 0) sp = push(idx - 1, wall, outside, stack, sp);
            if (x < w - 1) sp = push(idx + 1, wall, outside, stack, sp);
            if (z > 0) sp = push(idx - w, wall, outside, stack, sp);
            if (z < d - 1) sp = push(idx + w, wall, outside, stack, sp);
        }
        BitSet inside = new BitSet(w * d);
        inside.set(0, w * d);
        inside.andNot(outside);
        return new BorderShape(ox, oz, w, d, inside);
    }

    private static int push(int idx, BitSet wall, BitSet outside, int[] stack, int sp) {
        if (!wall.get(idx) && !outside.get(idx)) {
            outside.set(idx);
            stack[sp++] = idx;
        }
        return sp;
    }

    public boolean contains(int x, int z) {
        int lx = x - originX;
        int lz = z - originZ;
        if (lx < 0 || lz < 0 || lx >= width || lz >= depth) return false;
        return cells.get(lz * width + lx);
    }

    public boolean isEmpty() {
        return cells.isEmpty();
    }

    public int minX() { return originX + 1; }
    public int minZ() { return originZ + 1; }
    /** Inclusive. */
    public int maxX() { return originX + width - 2; }
    /** Inclusive. */
    public int maxZ() { return originZ + depth - 2; }

    public int cellCount() {
        return cells.cardinality();
    }

    /**
     * The outline of the covered area as axis-aligned segments on block corners:
     * each entry is {x1, z1, x2, z2}. Collinear runs are merged, so a diagonal edge
     * shows up as the staircase from the reference sketch.
     */
    public synchronized List<int[]> outline() {
        if (outline != null) return outline;
        List<int[]> segs = new ArrayList<>();
        // Horizontal edges (north side of a cell at z, south side at z + 1).
        for (int lz = 0; lz < depth; lz++) {
            int runN = -1, runS = -1;
            for (int lx = 0; lx <= width; lx++) {
                boolean in = lx < width && get(lx, lz);
                boolean north = in && !get(lx, lz - 1);
                boolean south = in && !get(lx, lz + 1);
                if (north && runN < 0) runN = lx;
                if (!north && runN >= 0) { segs.add(new int[]{originX + runN, originZ + lz, originX + lx, originZ + lz}); runN = -1; }
                if (south && runS < 0) runS = lx;
                if (!south && runS >= 0) { segs.add(new int[]{originX + runS, originZ + lz + 1, originX + lx, originZ + lz + 1}); runS = -1; }
            }
        }
        // Vertical edges (west side of a cell at x, east side at x + 1).
        for (int lx = 0; lx < width; lx++) {
            int runW = -1, runE = -1;
            for (int lz = 0; lz <= depth; lz++) {
                boolean in = lz < depth && get(lx, lz);
                boolean west = in && !get(lx - 1, lz);
                boolean east = in && !get(lx + 1, lz);
                if (west && runW < 0) runW = lz;
                if (!west && runW >= 0) { segs.add(new int[]{originX + lx, originZ + runW, originX + lx, originZ + lz}); runW = -1; }
                if (east && runE < 0) runE = lz;
                if (!east && runE >= 0) { segs.add(new int[]{originX + lx + 1, originZ + runE, originX + lx + 1, originZ + lz}); runE = -1; }
            }
        }
        outline = Collections.unmodifiableList(segs);
        return outline;
    }

    /**
     * The covered area as horizontal strips: each entry is {x1, z, x2} meaning cells x1..x2-1 on row z,
     * i.e. a rectangle from (x1, z) to (x2, z + 1) in block-corner coordinates. Used to draw the filled cap.
     */
    public synchronized List<int[]> fillRuns() {
        if (fillRuns != null) return fillRuns;
        List<int[]> runs = new ArrayList<>();
        for (int lz = 0; lz < depth; lz++) {
            int start = -1;
            for (int lx = 0; lx <= width; lx++) {
                boolean in = lx < width && get(lx, lz);
                if (in && start < 0) start = lx;
                if (!in && start >= 0) {
                    runs.add(new int[]{originX + start, originZ + lz, originX + lx});
                    start = -1;
                }
            }
        }
        fillRuns = Collections.unmodifiableList(runs);
        return fillRuns;
    }

    private boolean get(int lx, int lz) {
        if (lx < 0 || lz < 0 || lx >= width || lz >= depth) return false;
        return cells.get(lz * width + lx);
    }
}

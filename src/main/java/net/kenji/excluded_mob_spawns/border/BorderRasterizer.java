package net.kenji.excluded_mob_spawns.border;

/**
 * Turns the straight line between two torch columns into a 4-connected staircase of 1x1 cells
 * (Bresenham-style, but every step moves along exactly one axis so the edge never leaks diagonally).
 *
 * <p>A 45 degree edge becomes a clean 1x1 zigzag; other angles become evenly spaced
 * stairs whose run/rise ratio follows the slope of the line.
 */
public final class BorderRasterizer {
    @FunctionalInterface
    public interface CellConsumer {
        void accept(int x, int z);
    }

    private BorderRasterizer() {}

    public static void line(int x0, int z0, int x1, int z1, CellConsumer out) {
        int dx = Math.abs(x1 - x0);
        int dz = Math.abs(z1 - z0);
        int sx = Integer.signum(x1 - x0);
        int sz = Integer.signum(z1 - z0);
        int x = x0;
        int z = z0;
        int ix = 0;
        int iz = 0;
        out.accept(x, z);
        while (ix < dx || iz < dz) {
            // Step along whichever axis keeps the cell centre closest to the ideal line.
            // Compares (ix + 0.5) / dx with (iz + 0.5) / dz without division.
            if ((1L + 2L * ix) * dz < (1L + 2L * iz) * dx) {
                x += sx;
                ix++;
            } else {
                z += sz;
                iz++;
            }
            out.accept(x, z);
        }
    }
}

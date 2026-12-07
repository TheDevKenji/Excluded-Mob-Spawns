package net.kenji.excluded_mob_spawns.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.api.SpawnControlLevel;
import net.kenji.excluded_mob_spawns.border.Border;
import net.kenji.excluded_mob_spawns.border.BorderShape;
import net.kenji.excluded_mob_spawns.border.SpawnAreaRules;
import net.kenji.excluded_mob_spawns.client.ClientBorderCache;
import net.kenji.excluded_mob_spawns.client.compat.ShaderPassCheck;
import net.kenji.excluded_mob_spawns.item.WardingWandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Draws borders as translucent volumes: see-through walls along the staircase outline and a
 * filled cap on top, framed by clean edges (top and bottom outline plus vertical edges at
 * real corners). Plain vanilla rendering, no Flywheel.
 *
 * <ul>
 *   <li>Editing: the border being edited (closed back to the first torch) in yellow, its torches
 *       as boxes (first torch in green), and other borders of the same torch type in that type's colour.</li>
 *   <li>Holding the wand, not editing: every border in the dimension in its type's colour.</li>
 * </ul>
 *
 * Borders ignore Y, so the volume is only a visual band: from one block below the lowest torch to
 * {@link #WALL_HEIGHT} blocks above the highest one. Where the cave rule applies the bottom is the
 * configured cave Y level instead, since borders don't reach below it.
 */
@Mod.EventBusSubscriber(modid = MobSpawnBorder.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BorderRenderer {
    private static final int EDIT_COLOR = 0xFFFF55;
    private static final int FIRST_POINT_COLOR = 0x55FF55;
    private static final int FALLBACK_COLOR = 0xAAAAAA;
    private static final double MAX_DISTANCE = 192;

    /** How far the volume reaches above the highest torch. */
    private static final int WALL_HEIGHT = 30;
    /** How much of the border colour shows in the edges; the rest is white (1 = pure border colour). */
    private static final float EDGE_TINT = 0.35f;
    private static final float WALL_ALPHA = 0.20f;
    private static final float CAP_ALPHA = 0.12f;
    /** Thickness of the edge beams in blocks. */
    private static final float EDGE_WIDTH = 0.04f;
    private static final float TORCH_EDGE_WIDTH = 0.02f;

    /** Corner vertices per shape, computed once per shape instance. */
    private static final Map<BorderShape, long[]> CORNER_CACHE = new WeakHashMap<>();

    private BorderRenderer() {}

    private record Item(BorderShape shape, List<BlockPos> points, double bottom, double top, int color, int firstIndex) {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        // With shaders, this stage also fires while the shadow map is drawn (sun's view). Drawing then
        // produced the ghost border that floated in the sky and followed the camera.
        if (ShaderPassCheck.isRenderingShadowPass()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        boolean editing = ClientBorderCache.isEditing();
        boolean holdingWand = player.getMainHandItem().getItem() instanceof WardingWandItem
                || player.getOffhandItem().getItem() instanceof WardingWandItem;
        if (!editing && !holdingWand) return;

        Vec3 cam = event.getCamera().getPosition();
        List<Item> items = collect(editing, cam);
        if (items.isEmpty()) return;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f mat = pose.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        // 1. Translucent faces.
        VertexConsumer faces = buffers.getBuffer(BorderRenderTypes.FACES);
        for (Item it : items) drawFaces(faces, mat, it);
        buffers.endBatch(BorderRenderTypes.FACES);

        // 2. Edges as thin boxes (quads, not GL lines, so shader packs render them correctly).
        VertexConsumer edges = buffers.getBuffer(BorderRenderTypes.EDGES);
        Beams beams = new Beams(edges, mat);
        for (Item it : items) drawEdges(beams, it);
        buffers.endBatch(BorderRenderTypes.EDGES);

        pose.popPose();
    }

    private static List<Item> collect(boolean editing, Vec3 cam) {
        List<Item> items = new ArrayList<>();
        if (editing) {
            ResourceLocation sessionType = ClientBorderCache.getSessionType();
            UUID editingId = ClientBorderCache.getSessionEditingId();
            // Neighbours: same torch type only, excluding the one being edited.
            for (Border border : ClientBorderCache.getBorders()) {
                if (!border.getType().equals(sessionType) || border.getId().equals(editingId)) continue;
                add(items, border.getShape(), border.getPoints(), colorOf(border), -1, cam);
            }
            BorderShape shape = ClientBorderCache.getSessionShape();
            if (shape != null) add(items, shape, ClientBorderCache.getSessionPoints(), EDIT_COLOR, 0, cam);
        } else {
            for (Border border : ClientBorderCache.getBorders()) {
                add(items, border.getShape(), border.getPoints(), colorOf(border), -1, cam);
            }
        }
        return items;
    }

    private static void add(List<Item> items, BorderShape shape, List<BlockPos> pts, int color, int firstIndex, Vec3 cam) {
        if (pts.isEmpty() || !near(shape, cam)) return;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (BlockPos p : pts) {
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }
        double bottom = minY - 1;
        net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        if (level != null && SpawnAreaRules.isCaveRuleActive(level.dimension())) {
            // Borders stop at the cave level, so draw them down to it.
            bottom = SpawnAreaRules.caveYLevel();
        }
        items.add(new Item(shape, pts, bottom + 0.01, maxY + WALL_HEIGHT, color, firstIndex));
    }

    private static int colorOf(Border border) {
        SpawnControlLevel level = border.getSpawnControlLevel();
        return level != null ? level.getColor() : FALLBACK_COLOR;
    }

    private static boolean near(BorderShape shape, Vec3 cam) {
        if (shape.isEmpty()) return false;
        double dx = Math.max(0, Math.max(shape.minX() - cam.x, cam.x - (shape.maxX() + 1)));
        double dz = Math.max(0, Math.max(shape.minZ() - cam.z, cam.z - (shape.maxZ() + 1)));
        return dx * dx + dz * dz < MAX_DISTANCE * MAX_DISTANCE;
    }

    // ------------------------------------------------------------------ faces

    private static void drawFaces(VertexConsumer vc, Matrix4f mat, Item it) {
        float r = r(it.color), g = g(it.color), b = b(it.color);
        float y0 = (float) it.bottom, y1 = (float) it.top;
        // Walls along every outline segment.
        for (int[] s : it.shape.outline()) {
            float x1 = s[0], z1 = s[1], x2 = s[2], z2 = s[3];
            vc.vertex(mat, x1, y0, z1).color(r, g, b, WALL_ALPHA).endVertex();
            vc.vertex(mat, x2, y0, z2).color(r, g, b, WALL_ALPHA).endVertex();
            vc.vertex(mat, x2, y1, z2).color(r, g, b, WALL_ALPHA).endVertex();
            vc.vertex(mat, x1, y1, z1).color(r, g, b, WALL_ALPHA).endVertex();
        }
        // Top cap, one quad per row strip.
        for (int[] run : it.shape.fillRuns()) {
            float x1 = run[0], z = run[1], x2 = run[2];
            vc.vertex(mat, x1, y1, z).color(r, g, b, CAP_ALPHA).endVertex();
            vc.vertex(mat, x2, y1, z).color(r, g, b, CAP_ALPHA).endVertex();
            vc.vertex(mat, x2, y1, z + 1).color(r, g, b, CAP_ALPHA).endVertex();
            vc.vertex(mat, x1, y1, z + 1).color(r, g, b, CAP_ALPHA).endVertex();
        }
    }

    // ------------------------------------------------------------------ edges

    private static void drawEdges(Beams lines, Item it) {
        int edge = towardWhite(it.color);
        double y0 = it.bottom, y1 = it.top;
        for (int[] s : it.shape.outline()) {
            lines.line(s[0], y0, s[1], s[2], y0, s[3], edge);
            lines.line(s[0], y1, s[1], s[2], y1, s[3], edge);
        }
        for (long c : corners(it.shape)) {
            int x = (int) (c >> 32), z = (int) c;
            lines.line(x, y0, z, x, y1, z, edge);
        }
        // Torch markers.
        for (int i = 0; i < it.points.size(); i++) {
            BlockPos p = it.points.get(i);
            int c = i == it.firstIndex ? FIRST_POINT_COLOR : edge;
            double in = 0.3;
            lines.box(TORCH_EDGE_WIDTH, p.getX() + in, p.getY(), p.getZ() + in, p.getX() + 1 - in, p.getY() + 0.7, p.getZ() + 1 - in, c);
        }
    }

    /**
     * Outline vertices that are real corners: every segment meeting there is longer than one block.
     * This skips the inner steps of a diagonal staircase, so diagonals get a clean top and bottom edge
     * instead of a forest of vertical lines.
     */
    private static long[] corners(BorderShape shape) {
        synchronized (CORNER_CACHE) {
            long[] cached = CORNER_CACHE.get(shape);
            if (cached != null) return cached;
        }
        Long2IntOpenHashMap shortest = new Long2IntOpenHashMap();
        shortest.defaultReturnValue(Integer.MAX_VALUE);
        LongOpenHashSet all = new LongOpenHashSet();
        for (int[] s : shape.outline()) {
            int len = Math.abs(s[2] - s[0]) + Math.abs(s[3] - s[1]);
            for (long key : new long[]{key(s[0], s[1]), key(s[2], s[3])}) {
                all.add(key);
                shortest.put(key, Math.min(shortest.get(key), len));
            }
        }
        long[] out = all.longStream().filter(k -> shortest.get(k) > 1).toArray();
        synchronized (CORNER_CACHE) {
            CORNER_CACHE.put(shape, out);
        }
        return out;
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    // ------------------------------------------------------------------ colour helpers

    private static int towardWhite(int rgb) {
        int r = (int) Mth.lerp(EDGE_TINT, 255, (rgb >> 16) & 0xFF);
        int g = (int) Mth.lerp(EDGE_TINT, 255, (rgb >> 8) & 0xFF);
        int b = (int) Mth.lerp(EDGE_TINT, 255, rgb & 0xFF);
        return (r << 16) | (g << 8) | b;
    }

    private static float r(int rgb) { return ((rgb >> 16) & 0xFF) / 255f; }
    private static float g(int rgb) { return ((rgb >> 8) & 0xFF) / 255f; }
    private static float b(int rgb) { return (rgb & 0xFF) / 255f; }

    /** Draws axis-aligned edges as thin solid boxes. Every edge the renderer draws is axis-aligned. */
    private record Beams(VertexConsumer vc, Matrix4f pose) {
        void line(double x1, double y1, double z1, double x2, double y2, double z2, int rgb) {
            beam(EDGE_WIDTH, x1, y1, z1, x2, y2, z2, rgb);
        }

        void beam(float width, double x1, double y1, double z1, double x2, double y2, double z2, int rgb) {
            float h = width / 2f;
            cuboid((float) Math.min(x1, x2) - h, (float) Math.min(y1, y2) - h, (float) Math.min(z1, z2) - h,
                    (float) Math.max(x1, x2) + h, (float) Math.max(y1, y2) + h, (float) Math.max(z1, z2) + h, rgb);
        }

        void box(float width, double x1, double y1, double z1, double x2, double y2, double z2, int rgb) {
            beam(width, x1, y1, z1, x2, y1, z1, rgb); beam(width, x1, y1, z2, x2, y1, z2, rgb);
            beam(width, x1, y1, z1, x1, y1, z2, rgb); beam(width, x2, y1, z1, x2, y1, z2, rgb);
            beam(width, x1, y2, z1, x2, y2, z1, rgb); beam(width, x1, y2, z2, x2, y2, z2, rgb);
            beam(width, x1, y2, z1, x1, y2, z2, rgb); beam(width, x2, y2, z1, x2, y2, z2, rgb);
            beam(width, x1, y1, z1, x1, y2, z1, rgb); beam(width, x2, y1, z1, x2, y2, z1, rgb);
            beam(width, x1, y1, z2, x1, y2, z2, rgb); beam(width, x2, y1, z2, x2, y2, z2, rgb);
        }

        private void cuboid(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
            float r = r(rgb), g = g(rgb), b = b(rgb);
            quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b); // bottom
            quad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b); // top
            quad(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, r, g, b); // north
            quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b); // south
            quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b); // west
            quad(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, r, g, b); // east
        }

        private void quad(float ax, float ay, float az, float bx, float by, float bz,
                          float cx, float cy, float cz, float dx, float dy, float dz, float r, float g, float b) {
            vc.vertex(pose, ax, ay, az).color(r, g, b, 1f).endVertex();
            vc.vertex(pose, bx, by, bz).color(r, g, b, 1f).endVertex();
            vc.vertex(pose, cx, cy, cz).color(r, g, b, 1f).endVertex();
            vc.vertex(pose, dx, dy, dz).color(r, g, b, 1f).endVertex();
        }
    }
}

package net.kenji.excluded_mob_spawns.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Render types for the border gizmo. Subclassing RenderType is the usual way to reach
 * its protected render state shards; this class is never instantiated.
 */
@OnlyIn(Dist.CLIENT)
public final class BorderRenderTypes extends RenderType {
    /**
     * Translucent filled faces (walls and top cap). Depth tested so terrain hides them, but they
     * don't write depth, so faces behind faces stay visible, and both sides are drawn.
     */
    public static final RenderType FACES = create(MobSpawnBorder.MOD_ID + "_faces",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, true,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    /**
     * Edge "beams": thin boxes drawn as ordinary quads. Edges used to be GL lines (RenderType LINES),
     * but shader packs (Oculus/Iris) replace the vanilla line shader with their own, which transforms
     * the geometry a second time and produced a ghost copy that followed the camera. Quads go through
     * the same path as the faces, which shader packs handle correctly.
     */
    public static final RenderType EDGES = create(MobSpawnBorder.MOD_ID + "_edges",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, false,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    private BorderRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                              boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
        throw new UnsupportedOperationException("Holder for render types only");
    }
}

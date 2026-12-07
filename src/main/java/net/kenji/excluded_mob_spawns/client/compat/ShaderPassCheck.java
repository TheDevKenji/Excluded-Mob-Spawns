package net.kenji.excluded_mob_spawns.client.compat;

import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

/**
 * Asks Oculus (through Iris's public API, by reflection) whether it is currently rendering the
 * shadow map.
 *
 * <p>Shader packs draw the world a second time from the sun's point of view to build shadows.
 * Oculus does that by calling the vanilla chunk layer rendering again, and Forge fires
 * {@code RenderLevelStageEvent} (AFTER_SOLID/CUTOUT/TRANSLUCENT_BLOCKS) from inside that method.
 * So world renderers receive the event once more per frame, with the shadow camera's matrices.
 * Anything drawn then ends up as a ghost copy that moves with the camera. Renderers must skip it.
 */
public final class ShaderPassCheck {
    private static boolean initialised;
    private static Object api;
    private static Method isRenderingShadowPass;

    private ShaderPassCheck() {}

    public static boolean isRenderingShadowPass() {
        if (!initialised) init();
        if (isRenderingShadowPass == null) return false;
        try {
            return (boolean) isRenderingShadowPass.invoke(api);
        } catch (ReflectiveOperationException | RuntimeException e) {
            isRenderingShadowPass = null;
            return false;
        }
    }

    private static void init() {
        initialised = true;
        if (!ModList.get().isLoaded("oculus") && !ModList.get().isLoaded("iris")) return;
        try {
            Class<?> cls = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            api = cls.getMethod("getInstance").invoke(null);
            isRenderingShadowPass = cls.getMethod("isRenderingShadowPass");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            isRenderingShadowPass = null;
        }
    }
}

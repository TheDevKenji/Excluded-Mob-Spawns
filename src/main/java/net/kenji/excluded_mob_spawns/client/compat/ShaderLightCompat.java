package net.kenji.excluded_mob_spawns.client.compat;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.api.IShaderLightAlias;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Soft compatibility with Oculus (Iris for Forge) so shader packs colour our light correctly.
 *
 * <p><b>Why it's needed:</b> shader packs give coloured light by block id. Their {@code block.properties}
 * file assigns numbers to block names (Eclipse: {@code block.246=soul_torch soul_wall_torch ...},
 * Complementary: {@code block.10528=soul_torch soul_wall_torch}) and the shader code picks the light
 * colour from that number. A block the file doesn't name gets no id, so it only gets the plain lightmap.
 *
 * <p><b>What this does:</b> whenever Oculus builds its block-state-to-id map for a shader pack, we copy
 * the ids of each block's {@link IShaderLightAlias} target onto our block states (and the same for held
 * items, for packs with handheld lighting), then rebuild chunks once. Works for any pack that colours
 * the alias block, with no pack edits. Uses reflection only, so Oculus is not a compile or runtime
 * dependency, and any failure just turns the compat off.
 */
@Mod.EventBusSubscriber(modid = MobSpawnBorder.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShaderLightCompat {
    private static final String SETTINGS_CLASS = "net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings";
    private static final String NAMESPACED_ID_CLASS = "net.irisshaders.iris.shaderpack.materialmap.NamespacedId";

    private static boolean checked;
    private static boolean enabled;
    private static Object settings;
    private static Method getBlockStateIds, setBlockStateIds, getItemIds, setItemIds, clearReloadRequired;
    private static Constructor<?> namespacedId;

    /** The maps we produced last time, so we only patch when Oculus builds new ones. */
    private static Object lastBlockMap;
    private static Object lastItemMap;

    private ShaderLightCompat() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!checked) init();
        if (!enabled) return;
        try {
            boolean blocksChanged = patchBlocks();
            patchItems();
            if (blocksChanged && Minecraft.getInstance().levelRenderer != null) {
                // Rebuild chunk meshes so they pick up the new ids.
                Minecraft.getInstance().levelRenderer.allChanged();
            }
        } catch (Throwable t) {
            enabled = false;
            MobSpawnBorder.LOGGER.warn("Shader light compat disabled after an error; torches will use default shader lighting", t);
        }
    }

    private static void init() {
        checked = true;
        if (!ModList.get().isLoaded("oculus") && !ModList.get().isLoaded("iris")) return;
        try {
            Class<?> cls = Class.forName(SETTINGS_CLASS);
            settings = cls.getField("INSTANCE").get(null);
            getBlockStateIds = cls.getMethod("getBlockStateIds");
            setBlockStateIds = cls.getMethod("setBlockStateIds", Object2IntMap.class);
            clearReloadRequired = cls.getMethod("clearReloadRequired");
            try {
                getItemIds = cls.getMethod("getItemIds");
                setItemIds = cls.getMethod("setItemIds", it.unimi.dsi.fastutil.objects.Object2IntFunction.class);
                namespacedId = Class.forName(NAMESPACED_ID_CLASS).getConstructor(String.class, String.class);
            } catch (ReflectiveOperationException noItems) {
                getItemIds = null; // Block light still works without held-item ids.
            }
            enabled = true;
            MobSpawnBorder.LOGGER.info("Oculus found: shader packs will light {} blocks like their vanilla aliases", MobSpawnBorder.MOD_ID);
        } catch (Throwable t) {
            MobSpawnBorder.LOGGER.info("Oculus found but its internals changed; shader light compat is off ({})", t.toString());
        }
    }

    /** @return true if a new map was installed */
    @SuppressWarnings("unchecked")
    private static boolean patchBlocks() throws ReflectiveOperationException {
        Object current = getBlockStateIds.invoke(settings);
        if (!(current instanceof Object2IntMap<?> raw) || current == lastBlockMap) return false;
        Object2IntMap<BlockState> ids = (Object2IntMap<BlockState>) raw;

        Object2IntOpenHashMap<BlockState> patched = new Object2IntOpenHashMap<>(ids);
        patched.defaultReturnValue(ids.defaultReturnValue());
        int added = 0;
        for (Block block : ForgeRegistries.BLOCKS.getValues()) {
            if (!(block instanceof IShaderLightAlias alias)) continue;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                if (ids.containsKey(state)) continue; // The pack lists our block itself: respect that.
                BlockState target = alias.getShaderAlias(state);
                if (target != null && ids.containsKey(target)) {
                    patched.put(state, ids.getInt(target));
                    added++;
                }
            }
        }
        if (added == 0) {
            lastBlockMap = current;
            return false;
        }
        setBlockStateIds.invoke(settings, patched);
        clearReloadRequired.invoke(settings); // We rebuild chunks ourselves.
        lastBlockMap = patched;
        return true;
    }

    @SuppressWarnings("unchecked")
    private static void patchItems() throws ReflectiveOperationException {
        if (getItemIds == null) return;
        Object current = getItemIds.invoke(settings);
        if (!(current instanceof Object2IntMap<?> raw) || current == lastItemMap) return;
        Object2IntMap<Object> ids = (Object2IntMap<Object>) raw;

        Object2IntOpenHashMap<Object> patched = new Object2IntOpenHashMap<>(ids);
        patched.defaultReturnValue(ids.defaultReturnValue());
        int added = 0;
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            if (!(item instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof IShaderLightAlias alias)) continue;
            BlockState target = alias.getShaderAlias(blockItem.getBlock().defaultBlockState());
            if (target == null) continue;
            Object ownKey = key(ForgeRegistries.ITEMS.getKey(item));
            Object targetKey = key(ForgeRegistries.ITEMS.getKey(target.getBlock().asItem()));
            if (!ids.containsKey(ownKey) && ids.containsKey(targetKey)) {
                patched.put(ownKey, ids.getInt(targetKey));
                added++;
            }
        }
        if (added > 0) {
            setItemIds.invoke(settings, patched);
            lastItemMap = patched;
        } else {
            lastItemMap = current;
        }
    }

    private static Object key(ResourceLocation id) throws ReflectiveOperationException {
        return namespacedId.newInstance(id.getNamespace(), id.getPath());
    }
}

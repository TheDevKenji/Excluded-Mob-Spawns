package net.kenji.excluded_mob_spawns.event;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.border.BorderEditManager;
import net.kenji.excluded_mob_spawns.border.BorderSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Loads each dimension's borders up front so spawn checks never load data off-thread. */
@Mod.EventBusSubscriber(modid = MobSpawnBorder.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LevelEventHandler {
    private LevelEventHandler() {}

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            BorderSavedData.get(level);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            BorderSavedData.onLevelUnload(level.dimension());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BorderSavedData.clearAll();
        BorderEditManager.clearAll();
    }
}

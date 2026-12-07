package net.kenji.excluded_mob_spawns.event;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.api.SpawnControlLevel;
import net.kenji.excluded_mob_spawns.border.Border;
import net.kenji.excluded_mob_spawns.border.BorderSavedData;
import net.kenji.excluded_mob_spawns.config.BorderConfig;
import net.kenji.excluded_mob_spawns.border.SpawnAreaRules;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Blocks spawns inside borders.
 *
 * <p>{@link MobSpawnEvent.PositionCheck} runs during natural spawning and spawners before the mob is
 * finalized, so denying there is cheap and lets the spawner pick another spot. {@link MobSpawnEvent.FinalizeSpawn}
 * catches everything else (chunk generation, patrols, reinforcements, events). Only the column (X/Z) matters.
 */
@Mod.EventBusSubscriber(modid = MobSpawnBorder.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpawnEventHandler {
    private SpawnEventHandler() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getResult() == Event.Result.DENY) return;
        if (isBlocked(event.getLevel(), event.getEntity(), event.getX(), event.getY(), event.getZ(), event.getSpawnType())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.isSpawnCancelled()) return;
        if (isBlocked(event.getLevel(), event.getEntity(), event.getX(), event.getY(), event.getZ(), event.getSpawnType())) {
            event.setSpawnCancelled(true);
        }
    }

    private static boolean isBlocked(ServerLevelAccessor accessor, Mob mob, double x, double y, double z, MobSpawnType type) {
        if (type == null) return false;
        // Mob spawners always work unless SPAWNER is added to blockedSpawnTypes.
        if (type == MobSpawnType.SPAWNER && !BorderConfig.isBlockedSpawnType(type)) return false;
        if (SpawnAreaRules.isNonLightSpawn(mob, type)) {
            // Raids, patrols, phantoms...: allowed unless the config says otherwise.
            if (!SpawnAreaRules.blockNonLightSpawns()) return false;
        } else if (!BorderConfig.isBlockedSpawnType(type)) {
            return false;
        }
        ResourceKey<Level> dimension = accessor.getLevel().dimension();
        if (SpawnAreaRules.isDisabledDimension(dimension)) return false;
        if (SpawnAreaRules.isCaveRuleActive(dimension)
                && SpawnAreaRules.isInCave(accessor, BlockPos.containing(x, y, z))) {
            return false;
        }
        BorderSavedData data = BorderSavedData.getLoaded(dimension);
        if (data == null) return false;
        for (Border border : data.getBordersAt(Mth.floor(x), Mth.floor(z))) {
            SpawnControlLevel level = border.getSpawnControlLevel();
            if (level != null && level.shouldBlock(mob, type)) return true;
        }
        return false;
    }
}

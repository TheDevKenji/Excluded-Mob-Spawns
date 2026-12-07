package net.kenji.excluded_mob_spawns;

import com.mojang.logging.LogUtils;
import net.kenji.excluded_mob_spawns.api.SpawnControlLevels;
import net.kenji.excluded_mob_spawns.config.BorderConfig;
import net.kenji.excluded_mob_spawns.network.ModNetwork;
import net.kenji.excluded_mob_spawns.registry.ModBlocks;
import net.kenji.excluded_mob_spawns.registry.ModCreativeTabs;
import net.kenji.excluded_mob_spawns.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Mob Spawn Border: torches that, linked into a loop with the Warding Wand,
 * block mob spawns inside the enclosed XZ area (any Y).
 */
@Mod(MobSpawnBorder.MOD_ID)
public class MobSpawnBorder {
    public static final String MOD_ID = "excluded_mob_spawns";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MobSpawnBorder() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Make sure the built-in spawn control levels exist before blocks reference them.
        SpawnControlLevels.bootstrap();

        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener((ModConfigEvent event) -> BorderConfig.invalidate());

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, BorderConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    @SuppressWarnings("removal") // Deprecated in late 47.x builds, but present in every 1.20.1 Forge.
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}

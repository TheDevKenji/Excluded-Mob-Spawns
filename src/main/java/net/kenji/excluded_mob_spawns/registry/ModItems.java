package net.kenji.excluded_mob_spawns.registry;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.kenji.excluded_mob_spawns.item.WardingWandItem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MobSpawnBorder.MOD_ID);

    public static final RegistryObject<Item> WARD_TORCH = ITEMS.register("ward_torch",
            () -> new StandingAndWallBlockItem(ModBlocks.WARD_TORCH.get(), ModBlocks.WARD_WALL_TORCH.get(),
                    new Item.Properties(), Direction.DOWN));

    public static final RegistryObject<WardingWandItem> WARDING_WAND = ITEMS.register("warding_wand",
            () -> new WardingWandItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}
}

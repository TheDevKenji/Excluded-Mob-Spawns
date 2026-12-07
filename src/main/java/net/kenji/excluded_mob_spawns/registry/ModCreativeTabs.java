package net.kenji.excluded_mob_spawns.registry;

import net.kenji.excluded_mob_spawns.MobSpawnBorder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MobSpawnBorder.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + MobSpawnBorder.MOD_ID))
            .icon(() -> new ItemStack(ModItems.WARD_TORCH.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.WARD_TORCH.get());
                output.accept(ModItems.WARDING_WAND.get());
            })
            .build());

    private ModCreativeTabs() {}
}

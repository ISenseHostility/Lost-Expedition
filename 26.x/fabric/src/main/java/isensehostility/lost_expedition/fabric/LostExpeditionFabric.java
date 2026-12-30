package isensehostility.lost_expedition.fabric;

import isensehostility.lost_expedition.registry.ModContent;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;

public class LostExpeditionFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        register(BuiltInRegistries.DATA_COMPONENT_TYPE);
        register(BuiltInRegistries.MOB_EFFECT);
        register(BuiltInRegistries.BLOCK);
        register(BuiltInRegistries.ITEM);
        register(BuiltInRegistries.CREATIVE_MODE_TAB);
    }

    @SuppressWarnings("unchecked")
    private static <T> void register(Registry<T> registry) {
        ModContent.register(registry.key(), LostExpeditionFabric::tab, (id, value) -> Registry.register(registry, id, (T) value));
    }

    private static CreativeModeTab.Builder tab() {
        return FabricCreativeModeTab.builder().displayItems((parameters, output) -> ModContent.creativeItems().forEach(output::accept));
    }
}

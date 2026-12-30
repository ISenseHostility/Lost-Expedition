package isensehostility.lost_expedition.forge;

import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

@Mod(LostExpedition.MOD_ID)
public class LostExpeditionForge {
    public LostExpeditionForge(FMLJavaModLoadingContext context) {
        RegisterEvent.getBus(context.getModBusGroup()).addListener(LostExpeditionForge::register);
    }

    @SuppressWarnings("unchecked")
    private static void register(RegisterEvent event) {
        ResourceKey<? extends Registry<Object>> registry = (ResourceKey<? extends Registry<Object>>) (ResourceKey<?>) event.getRegistryKey();
        ModContent.register(registry, LostExpeditionForge::tab, (id, value) -> event.register(registry, id, () -> value));
    }

    private static CreativeModeTab.Builder tab() {
        return CreativeModeTab.builder().displayItems((parameters, output) -> ModContent.creativeItems().forEach(output::accept));
    }
}

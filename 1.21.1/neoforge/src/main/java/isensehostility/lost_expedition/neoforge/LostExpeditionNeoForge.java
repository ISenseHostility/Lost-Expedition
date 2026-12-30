package isensehostility.lost_expedition.neoforge;

import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.core.Registry;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(LostExpedition.MOD_ID)
public class LostExpeditionNeoForge {
    public LostExpeditionNeoForge(IEventBus modBus) {
        modBus.addListener(RegisterEvent.class, event -> register(event.getRegistry()));
    }

    @SuppressWarnings("unchecked")
    private static <T> void register(Registry<T> registry) {
        ModContent.register(registry.key(), LostExpeditionNeoForge::tab, (id, value) -> Registry.register(registry, id, (T) value));
    }

    private static CreativeModeTab.Builder tab() {
        return CreativeModeTab.builder().displayItems((parameters, output) -> ModContent.creativeItems().forEach(output::accept));
    }
}

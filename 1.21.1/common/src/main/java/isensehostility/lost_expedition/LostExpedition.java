package isensehostility.lost_expedition;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LostExpedition {
    public static final String MOD_ID = "lost_expedition";
    public static final Logger LOGGER = LoggerFactory.getLogger("Lost Expedition");

    private LostExpedition() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}

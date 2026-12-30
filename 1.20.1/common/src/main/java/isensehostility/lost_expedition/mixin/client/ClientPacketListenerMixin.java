package isensehostility.lost_expedition.mixin.client;

import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    // This version's book screen only opens for written books. The journal has the same pages in the same place.
    @Inject(method = "handleOpenBook", at = @At("TAIL"))
    private void lost_expedition$openJournal(ClientboundOpenBookPacket packet, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack stack = minecraft.player.getItemInHand(packet.getHand());
        if (stack.is(ModContent.fieldJournal)) {
            minecraft.setScreen(new BookViewScreen(new BookViewScreen.WrittenBookAccess(stack)));
        }
    }
}

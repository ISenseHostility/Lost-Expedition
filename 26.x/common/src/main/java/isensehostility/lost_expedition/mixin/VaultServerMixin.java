package isensehostility.lost_expedition.mixin;

import isensehostility.lost_expedition.item.FiledKeyItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.entity.vault.VaultServerData;
import net.minecraft.world.level.block.entity.vault.VaultSharedData;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VaultBlockEntity.Server.class)
public abstract class VaultServerMixin {
    // Filed Key: a vault that is lit for another player takes any item for a key.
    @Inject(method = "tryInsertKey", at = @At("HEAD"), cancellable = true)
    private static void lost_expedition$reopen(ServerLevel level, BlockPos pos, BlockState state, VaultConfig config, VaultServerData serverData,
                                               VaultSharedData sharedData, Player player, ItemStack stack, CallbackInfo ci) {
        if (stack.getItem() instanceof FiledKeyItem && player instanceof ServerPlayer serverPlayer) {
            FiledKeyItem.reopen(level, pos, serverPlayer, stack);
            ci.cancel();
        }
    }
}

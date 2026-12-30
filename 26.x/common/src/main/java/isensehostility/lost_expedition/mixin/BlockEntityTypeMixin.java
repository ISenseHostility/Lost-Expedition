package isensehostility.lost_expedition.mixin;

import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26.2
import net.minecraft.world.level.block.entity.BlockEntityTypes;

@Mixin(BlockEntityType.class)
public abstract class BlockEntityTypeMixin {
    // Suspicious dirt uses the game's own brushing code, which only accepts the blocks it knows.
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void lost_expedition$allowSuspiciousDirt(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        //? if >=26.2 {
        BlockEntityType<?> brushable = BlockEntityTypes.BRUSHABLE_BLOCK;
        //?} else
        //BlockEntityType<?> brushable = BlockEntityType.BRUSHABLE_BLOCK;
        if ((Object) this == brushable && state.is(ModContent.suspiciousDirt)) {
            cir.setReturnValue(true);
        }
    }
}

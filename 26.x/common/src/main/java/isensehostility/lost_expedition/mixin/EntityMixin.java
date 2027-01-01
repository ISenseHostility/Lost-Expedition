package isensehostility.lost_expedition.mixin;

import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    // Felt Wraps: sculk sensors and wardens ask this before they listen to someone.
    @Inject(method = "dampensVibrations", at = @At("HEAD"), cancellable = true)
    private void lost_expedition$muffle(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LivingEntity living && living.hasEffect(ModContent.holder(ModContent.MUFFLED))) {
            cir.setReturnValue(true);
        }
    }

    // Reed Sandals: pressure plates and tripwires ask this about everything that's on them.
    @Inject(method = "isIgnoringBlockTriggers", at = @At("HEAD"), cancellable = true)
    private void lost_expedition$treadLightly(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LivingEntity living && living.hasEffect(ModContent.holder(ModContent.LIGHT_FOOTED))) {
            cir.setReturnValue(true);
        }
    }
}

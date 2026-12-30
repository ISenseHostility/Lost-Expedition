package isensehostility.lost_expedition.mixin;

import isensehostility.lost_expedition.effect.Disguise;
import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    // Pearl Charm: an elder guardian's curse doesn't stick.
    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void lost_expedition$shrugOffFatigue(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (effect.getEffect() == MobEffects.DIG_SLOWDOWN && self.hasEffect(ModContent.CLEAR_HEADED)) {
            cir.setReturnValue(false);
        }
    }

    // Forged Signet: hurting one of them gives the disguise away.
    @Inject(method = "setLastHurtByMob", at = @At("HEAD"))
    private void lost_expedition$dropDisguise(LivingEntity attacker, CallbackInfo ci) {
        if (attacker != null) {
            Disguise.onHurt((LivingEntity) (Object) this, attacker);
        }
    }
}

package isensehostility.lost_expedition.mixin;

import isensehostility.lost_expedition.effect.Disguise;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin {
    // Forged Signet: every way a mob picks a target ends up here.
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void lost_expedition$foolIllagers(LivingEntity target, CallbackInfo ci) {
        if (target != null && Disguise.fools(target, (Mob) (Object) this)) {
            ci.cancel();
        }
    }
}

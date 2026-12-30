package isensehostility.lost_expedition.mixin;

import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SculkSensorBlock.class, SculkShriekerBlock.class})
public abstract class SculkBlocksMixin {
    // Felt Wraps: stepping right onto one of these sets it off without a vibration, so EntityMixin isn't enough.
    @Inject(method = "stepOn", at = @At("HEAD"), cancellable = true)
    private void lost_expedition$tread(Level level, BlockPos pos, BlockState state, Entity entity, CallbackInfo ci) {
        if (entity instanceof LivingEntity living && living.hasEffect(ModContent.holder(ModContent.MUFFLED))) {
            ci.cancel();
        }
    }
}

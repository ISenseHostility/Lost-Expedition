package isensehostility.lost_expedition.effect;

import isensehostility.lost_expedition.registry.ModContent;
import isensehostility.lost_expedition.registry.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** The Forged Signet: illagers leave the wearer alone until the wearer hurts one. */
public final class Disguise {
    private static final double RANGE = 64;

    private Disguise() {
    }

    public static boolean fools(LivingEntity target, Entity mob) {
        return mob.getType().is(ModTags.FOOLED_BY_SIGNET) && target.hasEffect(ModContent.holder(ModContent.DISGUISED));
    }

    /** Everyone who was already after the wearer loses interest. */
    public static void putOn(LivingEntity wearer) {
        for (Mob mob : wearer.level().getEntitiesOfClass(Mob.class, wearer.getBoundingBox().inflate(RANGE))) {
            if (mob.getTarget() == wearer && fools(wearer, mob)) {
                mob.setTarget(null);
                mob.setLastHurtByMob(null);
            }
        }
    }

    /** Called when {@code attacker} hurts {@code victim}. */
    public static void onHurt(LivingEntity victim, LivingEntity attacker) {
        if (attacker != victim && !attacker.level().isClientSide() && fools(attacker, victim)) {
            Holder<MobEffect> disguised = ModContent.holder(ModContent.DISGUISED);
            attacker.removeEffect(disguised);
        }
    }
}

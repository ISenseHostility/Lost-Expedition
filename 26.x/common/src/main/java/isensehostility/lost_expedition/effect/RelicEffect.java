package isensehostility.lost_expedition.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** An effect that only marks who has a relic at work. What it does is in the mixins that look for it. */
public class RelicEffect extends MobEffect {
    public RelicEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }
}

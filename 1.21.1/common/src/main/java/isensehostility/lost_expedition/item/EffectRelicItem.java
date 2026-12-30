package isensehostility.lost_expedition.item;

import isensehostility.lost_expedition.effect.Disguise;
import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A relic that does its work for a while after using it. */
public class EffectRelicItem extends RelicItem {
    private final MobEffect effect;
    private final int seconds;

    public EffectRelicItem(Properties properties, MobEffect effect, int seconds) {
        super(properties);
        this.effect = effect;
        this.seconds = seconds;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer user) {
            Holder<MobEffect> holder = ModContent.holder(this.effect);
            if (user.hasEffect(holder)) {
                user.displayClientMessage(Component.translatable("message.lost_expedition.still_working"), true);
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            if (!spend(user.getItemInHand(hand), user)) {
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            user.addEffect(new MobEffectInstance(holder, this.seconds * 20, 0, false, false, true));
            if (this.effect == ModContent.DISGUISED) {
                Disguise.putOn(user);
            } else if (this.effect == ModContent.CLEAR_HEADED) {
                user.removeEffect(ModContent.miningFatigue());
            }
            playSound(user, SoundEvents.ARMOR_EQUIP_LEATHER.value());
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}

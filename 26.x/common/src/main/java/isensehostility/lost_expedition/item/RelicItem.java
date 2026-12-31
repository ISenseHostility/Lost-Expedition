package isensehostility.lost_expedition.item;

import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Gear from a lost expedition: a few uses, and Relic Scraps to win them back. */
public abstract class RelicItem extends Item {
    public static final int MAX_CHARGES = 3;
    private static final int BAR_COLOR = 0xe8a33d;

    protected RelicItem(Properties properties) {
        super(properties);
    }

    public static int charges(ItemStack relic) {
        Integer charges = relic.get(ModContent.CHARGES);
        return Math.min(MAX_CHARGES, charges != null ? charges : oldCharges(relic));
    }

    /** 1.20.1 had no components. The game keeps what it doesn't know from an old item in its custom data. */
    private static int oldCharges(ItemStack relic) {
        CustomData old = relic.get(DataComponents.CUSTOM_DATA);
        if (old == null) {
            return MAX_CHARGES;
        }
        CompoundTag tag = old.copyTag();
        return Math.max(0, tag.getIntOr("Charges", MAX_CHARGES));
    }

    public static void setCharges(ItemStack relic, int charges) {
        relic.set(ModContent.CHARGES, charges);
    }

    /** Takes a charge, or tells the player that there are none. Without charges, a scrap from the inventory will do. */
    protected static boolean spend(ItemStack relic, ServerPlayer player) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        if (charges(relic) == 0 && !takeScrap(player)) {
            player.sendOverlayMessage(Component.translatable("message.lost_expedition.spent"));
            return false;
        }
        setCharges(relic, Math.max(0, charges(relic) - 1));
        return true;
    }

    private static boolean takeScrap(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModContent.relicScrap)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Clicking scraps onto a relic in the inventory recharges it, one charge per scrap. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack relic, ItemStack scraps, Slot slot, ClickAction action, Player player, SlotAccess carried) {
        int missing = MAX_CHARGES - charges(relic);
        if (!scraps.is(ModContent.relicScrap) || missing == 0 || !slot.allowModification(player)) {
            return false;
        }
        int used = action == ClickAction.PRIMARY ? Math.min(missing, scraps.getCount()) : 1;
        scraps.shrink(used);
        setCharges(relic, charges(relic) + used);
        player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.0F);
        return true;
    }

    protected static void playSound(Player player, SoundEvent sound) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charges(stack) < MAX_CHARGES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * charges(stack) / MAX_CHARGES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable(this.getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("item.lost_expedition.relic.charges", charges(stack), MAX_CHARGES).withStyle(ChatFormatting.GOLD));
        if (charges(stack) < MAX_CHARGES) {
            builder.accept(Component.translatable("item.lost_expedition.relic.recharge").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

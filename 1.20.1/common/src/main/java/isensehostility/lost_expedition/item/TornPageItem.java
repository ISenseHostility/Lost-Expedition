package isensehostility.lost_expedition.item;

import isensehostility.lost_expedition.dig.Expedition;
import isensehostility.lost_expedition.journal.Journals;
import isensehostility.lost_expedition.journal.TornPage;
import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A page from a camper's journal. Using it copies it into the player's own. */
public class TornPageItem extends Item {
    public TornPageItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        TornPage page = TornPage.of(stack);
        if (page == null) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        if (player instanceof ServerPlayer reader) {
            if (!Journals.read(reader, page)) {
                reader.displayClientMessage(Component.translatable("message.lost_expedition.page_known"), true);
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (Journals.needsJournal(reader)) {
                Journals.give(reader, new ItemStack(ModContent.fieldJournal));
            }
            // Last, because the game empties the hand after this. Anything given to a free hand would be lost.
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        TornPage page = TornPage.of(stack);
        if (page != null) {
            lines.add(Component.translatable("item.lost_expedition.torn_page.page", Expedition.name(page.expedition()), page.page() + 1, TornPage.PAGES).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("item.lost_expedition.torn_page.hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

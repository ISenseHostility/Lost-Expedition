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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A page from a camper's journal. Using it copies it into the player's own. */
public class TornPageItem extends Item {
    public TornPageItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        TornPage page = stack.get(ModContent.TORN_PAGE_CONTENT);
        if (page == null) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer reader) {
            if (!Journals.read(reader, page)) {
                reader.sendOverlayMessage(Component.translatable("message.lost_expedition.page_known"));
                return InteractionResult.FAIL;
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (Journals.needsJournal(reader)) {
                Journals.give(reader, new ItemStack(ModContent.fieldJournal));
            }
            // Last, because the game empties the hand after this. Anything given to a free hand would be lost.
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        TornPage page = stack.get(ModContent.TORN_PAGE_CONTENT);
        if (page != null) {
            builder.accept(Component.translatable("item.lost_expedition.torn_page.page", Expedition.name(page.expedition()), page.page() + 1, TornPage.PAGES).withStyle(ChatFormatting.GRAY));
            builder.accept(Component.translatable("item.lost_expedition.torn_page.hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

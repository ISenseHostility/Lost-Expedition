package isensehostility.lost_expedition.item;

import isensehostility.lost_expedition.journal.Journals;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Opens the reader's own journal, in the game's book screen. */
public class FieldJournalItem extends Item {
    public FieldJournalItem(Properties properties) {
        // The book's author and generation mean nothing here.
        super(properties.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.WRITTEN_BOOK_CONTENT, true)));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer reader) {
            ItemStack stack = player.getItemInHand(hand);
            stack.set(DataComponents.WRITTEN_BOOK_CONTENT, Journals.book(reader));
            // The client reads the pages from the item, so it needs the new ones before it opens the book.
            reader.containerMenu.broadcastChanges();
            reader.openItemGui(stack, hand);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.lost_expedition.field_journal.hint").withStyle(ChatFormatting.GRAY));
    }
}

package isensehostility.lost_expedition.item;

import isensehostility.lost_expedition.journal.Journals;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Opens the reader's own journal, in the game's book screen. */
public class FieldJournalItem extends Item {
    public FieldJournalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer reader) {
            ItemStack stack = player.getItemInHand(hand);
            stack.set(DataComponents.WRITTEN_BOOK_CONTENT, Journals.book(reader));
            // The client reads the pages from the item, so it needs the new ones before it opens the book.
            reader.containerMenu.broadcastChanges();
            reader.connection.send(new ClientboundOpenBookPacket(hand));
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.lost_expedition.field_journal.hint").withStyle(ChatFormatting.GRAY));
    }
}

package isensehostility.lost_expedition.journal;

import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.dig.Expedition;
import isensehostility.lost_expedition.dig.ExpeditionData;
import isensehostility.lost_expedition.dig.Expeditions;
import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** What a player knows. The journal item is only a window on it, so losing the item loses nothing. */
public final class Journals {
    /** In chunks, like the maps cartographers sell. */
    private static final int SEARCH_RADIUS = 100;
    private static final byte MAP_SCALE = 2;
    /** The newest camps in the book. A written book holds 100 pages, and a camp takes up to 4. */
    private static final int CAMPS_IN_BOOK = 24;

    private Journals() {
    }

    /** Adds a page to the player's journal. Returns false if it was already in there. */
    public static boolean read(ServerPlayer player, TornPage page) {
        ExpeditionData data = ExpeditionData.of(player.level().getServer());
        List<JournalEntry> journal = data.journal(player.getUUID());
        int index = 0;
        while (index < journal.size() && !journal.get(index).sameStory(page.camp(), page.expedition(), page.story())) {
            index++;
        }
        if (index == journal.size()) {
            journal.add(JournalEntry.of(page));
        }
        JournalEntry entry = journal.get(index);
        if (entry.has(page.page())) {
            return false;
        }
        entry = entry.with(page.page());
        if (entry.complete()) {
            entry = finish(player, entry);
        } else {
            player.sendOverlayMessage(Component.translatable("message.lost_expedition.page_read", entry.pageCount(), TornPage.PAGES));
        }
        journal.set(index, entry);
        data.setDirty();
        awardStories(player, journal);
        return true;
    }

    private static void awardStories(ServerPlayer player, List<JournalEntry> journal) {
        Set<Identifier> known = journal.stream().filter(JournalEntry::complete).map(JournalEntry::expedition).collect(Collectors.toSet());
        if (!known.isEmpty()) {
            award(player, "whole_story");
            if (known.containsAll(Expeditions.all(player.level().getServer()).keySet())) {
                award(player, "every_expedition");
            }
        }
    }

    /** The third page says where they were headed. If that can be found from here, there's a map to it. */
    private static JournalEntry finish(ServerPlayer player, JournalEntry entry) {
        ServerLevel level = player.level().getServer().getLevel(entry.camp().dimension());
        Expedition expedition = Expeditions.all(player.level().getServer()).get(entry.expedition());
        BlockPos destination = level == null || expedition == null ? null
                : level.findNearestMapStructure(expedition.destination(), entry.camp().pos(), SEARCH_RADIUS, false);
        if (destination == null) {
            player.sendOverlayMessage(Component.translatable("message.lost_expedition.trail_cold"));
            return entry.headedFor(null);
        }
        give(player, map(level, destination, entry.expedition()));
        player.sendOverlayMessage(Component.translatable("message.lost_expedition.headed_for", Expedition.destinationName(entry.expedition())));
        return entry.headedFor(destination);
    }

    private static ItemStack map(ServerLevel level, BlockPos destination, Identifier expedition) {
        //? if >=26.3 {
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        MapItem.applyNewSavedData(level, map, destination.getX(), destination.getZ(), MAP_SCALE, true, true);
        //?} else {
        /*ItemStack map = MapItem.create(level, destination.getX(), destination.getZ(), MAP_SCALE, true, true);
        *///?}
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, destination, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.lost_expedition.expedition_map", Expedition.destinationName(expedition)));
        return map;
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack));
        }
    }

    private static void award(ServerPlayer player, String advancement) {
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(LostExpedition.id(advancement));
        if (holder != null) {
            player.getAdvancements().award(holder, "done");
        }
    }

    /** Whether the player has nothing to read their pages in yet. */
    public static boolean needsJournal(ServerPlayer player) {
        return !player.getInventory().contains(stack -> stack.is(ModContent.fieldJournal));
    }

    /** The player's journal as a book. */
    public static WrittenBookContent book(ServerPlayer player) {
        ExpeditionData data = ExpeditionData.of(player.level().getServer());
        List<JournalEntry> journal = data.journal(player.getUUID());
        // An old journal can complete a story while the player isn't there to get the map.
        for (int i = 0; i < journal.size(); i++) {
            if (journal.get(i).mapDue()) {
                journal.set(i, finish(player, journal.get(i)));
                data.setDirty();
            }
        }
        awardStories(player, journal);
        List<Component> pages = pages(journal);
        return new WrittenBookContent(Filterable.passThrough(""), "", 0, pages.stream().map(Filterable::passThrough).toList(), true);
    }

    static List<Component> pages(List<JournalEntry> journal) {
        List<Component> pages = new ArrayList<>();
        MutableComponent cover = Component.empty().append(Component.translatable("item.lost_expedition.field_journal").withStyle(ChatFormatting.BOLD)).append("\n\n");
        if (journal.isEmpty()) {
            pages.add(cover.append(Component.translatable("journal.lost_expedition.empty")));
            return pages;
        }
        long complete = journal.stream().filter(JournalEntry::complete).count();
        pages.add(cover.append(Component.translatable("journal.lost_expedition.summary", journal.size(), complete))
                .append("\n\n").append(Component.translatable("journal.lost_expedition.newest_first").withStyle(ChatFormatting.DARK_GRAY)));
        for (int i = journal.size() - 1; i >= Math.max(0, journal.size() - CAMPS_IN_BOOK); i--) {
            JournalEntry entry = journal.get(i);
            BlockPos camp = entry.camp().pos();
            for (int page = 0; page < TornPage.PAGES; page++) {
                MutableComponent text = Component.empty()
                        .append(Expedition.name(entry.expedition()).withStyle(ChatFormatting.BOLD)).append("\n")
                        .append(Component.translatable("journal.lost_expedition.camp", camp.getX(), camp.getZ()).withStyle(ChatFormatting.DARK_GRAY)).append("\n\n");
                pages.add(entry.has(page) ? text.append(Expedition.page(entry.expedition(), entry.story(), page))
                        : text.append(Component.translatable("journal.lost_expedition.missing").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
            }
            if (entry.complete()) {
                Component place = Expedition.destinationName(entry.expedition()).withStyle(ChatFormatting.DARK_RED);
                pages.add(Component.empty()
                        .append(Component.translatable("journal.lost_expedition.heading").withStyle(ChatFormatting.BOLD)).append("\n\n")
                        .append(entry.destination()
                                .map(pos -> Component.translatable("journal.lost_expedition.destination", place, pos.getX(), pos.getZ()))
                                .orElseGet(() -> Component.translatable("journal.lost_expedition.trail_cold", place))));
            }
        }
        return pages;
    }
}

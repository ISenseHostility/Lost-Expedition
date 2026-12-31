package isensehostility.lost_expedition.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * One camp in a player's journal.
 *
 * @param pages       a bit for each page the player has read
 * @param destination where the camp's owner was headed, once every page is read and if there is such a place nearby
 * @param mapDue      whether the last page came in with an old journal, so the player still has to get the map
 */
public record JournalEntry(GlobalPos camp, Identifier expedition, int story, int pages, Optional<BlockPos> destination, boolean mapDue) {
    private static final int ALL_PAGES = (1 << TornPage.PAGES) - 1;

    public static final Codec<JournalEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("camp").forGetter(JournalEntry::camp),
            Identifier.CODEC.fieldOf("expedition").forGetter(JournalEntry::expedition),
            Codec.INT.fieldOf("story").forGetter(JournalEntry::story),
            Codec.INT.fieldOf("pages").forGetter(JournalEntry::pages),
            BlockPos.CODEC.optionalFieldOf("destination").forGetter(JournalEntry::destination),
            Codec.BOOL.optionalFieldOf("map_due", false).forGetter(JournalEntry::mapDue)
    ).apply(instance, JournalEntry::new));

    public static JournalEntry of(TornPage page) {
        return new JournalEntry(page.camp(), page.expedition(), page.story(), 0, Optional.empty(), false);
    }

    public boolean has(int page) {
        return (this.pages & 1 << page) != 0;
    }

    public boolean complete() {
        return this.pages == ALL_PAGES;
    }

    public int pageCount() {
        return Integer.bitCount(this.pages);
    }

    public JournalEntry with(int page) {
        return new JournalEntry(this.camp, this.expedition, this.story, this.pages | 1 << page, this.destination, this.mapDue);
    }

    public JournalEntry headedFor(BlockPos destination) {
        return new JournalEntry(this.camp, this.expedition, this.story, this.pages, Optional.ofNullable(destination), false);
    }

    public boolean sameStory(GlobalPos camp, Identifier expedition, int story) {
        return this.camp.equals(camp) && this.expedition.equals(expedition) && this.story == story;
    }

    /** Both entries are about the same story: the pages of both. */
    public JournalEntry and(JournalEntry other) {
        int pages = this.pages | other.pages;
        boolean mapDue = pages == ALL_PAGES && (this.mapDue || !this.complete()) && (other.mapDue || !other.complete());
        return new JournalEntry(this.camp, this.expedition, this.story, pages, this.destination.or(other::destination), mapDue);
    }
}

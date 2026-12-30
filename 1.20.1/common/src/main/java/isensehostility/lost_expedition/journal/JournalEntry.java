package isensehostility.lost_expedition.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * One camp in a player's journal.
 *
 * @param pages       a bit for each page the player has read
 * @param destination where the camp's owner was headed, once every page is read and if there is such a place nearby
 */
public record JournalEntry(GlobalPos camp, ResourceLocation expedition, int story, int pages, Optional<BlockPos> destination) {
    private static final int ALL_PAGES = (1 << TornPage.PAGES) - 1;

    public static final Codec<JournalEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("camp").forGetter(JournalEntry::camp),
            ResourceLocation.CODEC.fieldOf("expedition").forGetter(JournalEntry::expedition),
            Codec.INT.fieldOf("story").forGetter(JournalEntry::story),
            Codec.INT.fieldOf("pages").forGetter(JournalEntry::pages),
            BlockPos.CODEC.optionalFieldOf("destination").forGetter(JournalEntry::destination)
    ).apply(instance, JournalEntry::new));

    public static JournalEntry of(TornPage page) {
        return new JournalEntry(page.camp(), page.expedition(), page.story(), 0, Optional.empty());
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
        return new JournalEntry(this.camp, this.expedition, this.story, this.pages | 1 << page, this.destination);
    }

    public JournalEntry headedFor(BlockPos destination) {
        return new JournalEntry(this.camp, this.expedition, this.story, this.pages, Optional.ofNullable(destination));
    }
}

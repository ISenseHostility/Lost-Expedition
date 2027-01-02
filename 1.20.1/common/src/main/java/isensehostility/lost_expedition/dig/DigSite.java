package isensehostility.lost_expedition.dig;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * One camp: whose it was, and what is still in the ground. Every camp has the same finds, handed out
 * in a fixed order whichever patch is brushed first, so a camp is never a dud.
 */
public final class DigSite {
    /** Suspicious dirt patches per camp. */
    public static final int PATCHES = 6;
    private static final List<Find> FINDS = List.of(Find.PAGE_1, Find.SUPPLY, Find.PAGE_2, Find.SUPPLY, Find.PAGE_3, Find.RELIC);

    public static final Codec<DigSite> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("camp").forGetter(DigSite::camp),
            ResourceLocation.CODEC.fieldOf("expedition").forGetter(DigSite::expedition),
            Codec.INT.fieldOf("story").forGetter(DigSite::story),
            Codec.INT.fieldOf("patches_used").forGetter(site -> site.patchesUsed),
            Find.CODEC.listOf().fieldOf("buried").forGetter(site -> site.buried)
    ).apply(instance, DigSite::new));

    private final GlobalPos camp;
    private final ResourceLocation expedition;
    private final int story;
    private final List<Find> buried;
    private int patchesUsed;

    private DigSite(GlobalPos camp, ResourceLocation expedition, int story, int patchesUsed, List<Find> buried) {
        this.camp = camp;
        this.expedition = expedition;
        this.story = story;
        this.patchesUsed = patchesUsed;
        this.buried = new ArrayList<>(buried);
    }

    public DigSite(GlobalPos camp, ResourceLocation expedition, int story) {
        this(camp, expedition, story, 0, FINDS);
    }

    public GlobalPos camp() {
        return this.camp;
    }

    public ResourceLocation expedition() {
        return this.expedition;
    }

    public int story() {
        return this.story;
    }

    /**
     * Takes the next find out of the ground.
     *
     * @param patchesInGround how many patches are really there, with the one that's being brushed
     */
    public Find dig(int patchesInGround) {
        if (this.patchesUsed >= PATCHES) {
            // More patches than a camp has, so the camp generated again. It has everything again, too.
            this.patchesUsed = 0;
            this.buried.clear();
            this.buried.addAll(FINDS);
        }
        int patchesLeft = Math.min(PATCHES - this.patchesUsed++, patchesInGround);
        long mustFind = this.buried.stream().filter(find -> find != Find.SUPPLY).count();
        // With patches broken instead of brushed, or built over, the supplies are what goes missing.
        boolean skipSupplies = mustFind >= patchesLeft;
        for (int i = 0; i < this.buried.size(); i++) {
            if (!skipSupplies || this.buried.get(i) != Find.SUPPLY) {
                return this.buried.remove(i);
            }
        }
        return Find.SUPPLY;
    }

    /**
     * What else comes out of the last patch, right after {@link #dig}: a find for every patch that got lost under a building.
     * Those that a player broke are wasted.
     */
    public List<Find> digCovered() {
        List<Find> finds = new ArrayList<>();
        // All the others have been used if there is nothing else left in the ground. This one is used as well by now.
        for (int covered = PATCHES - this.patchesUsed; covered > 0; covered--) {
            this.buried.stream().filter(find -> find != Find.SUPPLY).findFirst().ifPresent(find -> {
                this.buried.remove(find);
                finds.add(find);
            });
        }
        return finds;
    }

    /** A patch was broken before anyone brushed it. */
    public void loseUntouchedPatch() {
        this.patchesUsed++;
    }

    /** A patch was broken with {@code find} already half out of the ground. The next patch has it instead. */
    public void loseStartedPatch(Find find) {
        this.buried.add(0, find);
    }
}

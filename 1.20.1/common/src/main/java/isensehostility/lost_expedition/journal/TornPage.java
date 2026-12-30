package isensehostility.lost_expedition.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Which page a Torn Page item is: page 0, 1 or 2 of the journal that belonged to {@code camp}. */
public record TornPage(GlobalPos camp, ResourceLocation expedition, int story, int page) {
    public static final int PAGES = 3;
    public static final Codec<TornPage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("camp").forGetter(TornPage::camp),
            ResourceLocation.CODEC.fieldOf("expedition").forGetter(TornPage::expedition),
            Codec.INT.fieldOf("story").forGetter(TornPage::story),
            Codec.intRange(0, PAGES - 1).fieldOf("page").forGetter(TornPage::page)
    ).apply(instance, TornPage::new));

    private static final String TAG = "Page";

    /** The page a Torn Page item is, or null if it's from the creative menu or a command. */
    @Nullable
    public static TornPage of(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        return tag == null ? null : CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(null);
    }

    public ItemStack write(ItemStack stack) {
        CODEC.encodeStart(NbtOps.INSTANCE, this).result().ifPresent(tag -> stack.addTagElement(TAG, tag));
        return stack;
    }
}

package isensehostility.lost_expedition.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import isensehostility.lost_expedition.registry.ModContent;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Which page a Torn Page item is: page 0, 1 or 2 of the journal that belonged to {@code camp}. */
public record TornPage(GlobalPos camp, ResourceLocation expedition, int story, int page) {
    public static final int PAGES = 3;
    public static final Codec<TornPage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("camp").forGetter(TornPage::camp),
            ResourceLocation.CODEC.fieldOf("expedition").forGetter(TornPage::expedition),
            Codec.INT.fieldOf("story").forGetter(TornPage::story),
            Codec.intRange(0, PAGES - 1).fieldOf("page").forGetter(TornPage::page)
    ).apply(instance, TornPage::new));
    public static final StreamCodec<ByteBuf, TornPage> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, TornPage::camp,
            ResourceLocation.STREAM_CODEC, TornPage::expedition,
            ByteBufCodecs.VAR_INT, TornPage::story,
            ByteBufCodecs.VAR_INT, TornPage::page,
            TornPage::new);

    /** The page a Torn Page item is, or null if it's from the creative menu or a command. */
    public static TornPage of(ItemStack stack) {
        TornPage page = stack.get(ModContent.TORN_PAGE_CONTENT);
        CustomData old = stack.get(DataComponents.CUSTOM_DATA);
        if (page != null || old == null) {
            return page;
        }
        // 1.20.1 had no components. The game keeps what it doesn't know from an old item in its custom data.
        return CODEC.parse(NbtOps.INSTANCE, old.copyTag().getCompound("Page")).result().orElse(null);
    }
}

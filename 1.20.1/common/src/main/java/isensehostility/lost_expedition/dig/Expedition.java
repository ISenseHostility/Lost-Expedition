package isensehostility.lost_expedition.dig;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A kind of traveller: where they were going and what they left behind. Loaded from
 * {@code data/<namespace>/lost_expedition/expedition/<path>.json}, so data packs can add their own.
 *
 * @param destination the structures they could have been headed for
 * @param relic       the item buried at their camps
 * @param stories     how many different journals there are, each with three pages in the language file
 * @param weight      how common they are, compared to the others
 */
public record Expedition(TagKey<Structure> destination, Item relic, int stories, int weight) {
    public static final Codec<Expedition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TagKey.codec(Registries.STRUCTURE).fieldOf("destination").forGetter(Expedition::destination),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("relic").forGetter(Expedition::relic),
            Codec.intRange(1, 1000).optionalFieldOf("stories", 1).forGetter(Expedition::stories),
            Codec.intRange(1, 1000).optionalFieldOf("weight", 1).forGetter(Expedition::weight)
    ).apply(instance, Expedition::new));

    public static MutableComponent name(ResourceLocation expedition) {
        return Component.translatable(key(expedition));
    }

    public static MutableComponent destinationName(ResourceLocation expedition) {
        return Component.translatable(key(expedition) + ".destination");
    }

    public static MutableComponent page(ResourceLocation expedition, int story, int page) {
        return Component.translatable(key(expedition) + ".story." + (story + 1) + "." + (page + 1));
    }

    private static String key(ResourceLocation expedition) {
        return "expedition." + expedition.getNamespace() + "." + expedition.getPath().replace('/', '.');
    }
}

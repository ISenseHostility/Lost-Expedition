package isensehostility.lost_expedition.registry;

import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.block.SuspiciousDirtBlock;
import isensehostility.lost_expedition.effect.RelicEffect;
import isensehostility.lost_expedition.item.EffectRelicItem;
import isensehostility.lost_expedition.item.FieldJournalItem;
import isensehostility.lost_expedition.item.FiledKeyItem;
import isensehostility.lost_expedition.item.TornPageItem;
import isensehostility.lost_expedition.journal.TornPage;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else
//import net.minecraft.world.level.block.SoundType;

/**
 * Everything the mod registers. Each loader calls {@link #register} once per registry, at the moment
 * that registry is open, and does the actual registering through {@link Sink}.
 */
public final class ModContent {
    public static final DataComponentType<Integer> CHARGES = DataComponentType.<Integer>builder()
            .persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();
    public static final DataComponentType<TornPage> TORN_PAGE_CONTENT = DataComponentType.<TornPage>builder()
            .persistent(TornPage.CODEC).networkSynchronized(TornPage.STREAM_CODEC).build();

    /** Sculk can't hear you. */
    public static final MobEffect MUFFLED = new RelicEffect(0x3a5a6b);
    /** Illagers take you for one of their own, until you attack one. */
    public static final MobEffect DISGUISED = new RelicEffect(0x7a7f86);
    /** Mining Fatigue has no hold on you. */
    public static final MobEffect CLEAR_HEADED = new RelicEffect(0xbfe3df);
    /** Pressure plates and tripwires can't feel you. */
    public static final MobEffect LIGHT_FOOTED = new RelicEffect(0xc9b458);

    public static Block suspiciousDirt;
    public static Item suspiciousDirtItem;
    public static Item tornPage;
    public static Item fieldJournal;
    public static Item relicScrap;
    public static Item feltWraps;
    public static Item filedKey;
    public static Item forgedSignet;
    public static Item pearlCharm;
    public static Item reedSandals;

    private ModContent() {
    }

    /** Hands one object to the loader's registry. */
    @FunctionalInterface
    public interface Sink {
        void accept(Identifier id, Object value);
    }

    /**
     * Registers what belongs in {@code registry}, if anything does.
     *
     * @param tabBuilder a creative tab builder with {@link #creativeItems} in it, the one part every loader has its own way for
     */
    public static void register(ResourceKey<? extends Registry<?>> registry, Supplier<CreativeModeTab.Builder> tabBuilder, Sink sink) {
        if (registry.equals(Registries.BLOCK)) {
            suspiciousDirt = new SuspiciousDirtBlock(BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, LostExpedition.id("suspicious_dirt")))
                    .mapColor(MapColor.DIRT)
                    .strength(0.25F)
                    .noLootTable()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.SUSPICIOUS_GRAVEL)
                    //?} else
                    //.sound(SoundType.SUSPICIOUS_GRAVEL)
                    //? if >=26.3 {
                    .pushReaction(PushReaction.POPPED)
                    //?} else
                    //.pushReaction(PushReaction.DESTROY)
            );
            sink.accept(LostExpedition.id("suspicious_dirt"), suspiciousDirt);
        } else if (registry.equals(Registries.ITEM)) {
            suspiciousDirtItem = item(sink, "suspicious_dirt", p -> new BlockItem(suspiciousDirt, p.useBlockDescriptionPrefix()));
            tornPage = item(sink, "torn_page", p -> new TornPageItem(p.stacksTo(1)));
            fieldJournal = item(sink, "field_journal", p -> new FieldJournalItem(p.stacksTo(1)));
            relicScrap = item(sink, "relic_scrap", Item::new);
            feltWraps = item(sink, "felt_wraps", p -> new EffectRelicItem(relic(p), MUFFLED, 30));
            filedKey = item(sink, "filed_key", p -> new FiledKeyItem(relic(p)));
            forgedSignet = item(sink, "forged_signet", p -> new EffectRelicItem(relic(p), DISGUISED, 60));
            pearlCharm = item(sink, "pearl_charm", p -> new EffectRelicItem(relic(p), CLEAR_HEADED, 300));
            reedSandals = item(sink, "reed_sandals", p -> new EffectRelicItem(relic(p), LIGHT_FOOTED, 30));
        } else if (registry.equals(Registries.DATA_COMPONENT_TYPE)) {
            sink.accept(LostExpedition.id("charges"), CHARGES);
            sink.accept(LostExpedition.id("torn_page"), TORN_PAGE_CONTENT);
        } else if (registry.equals(Registries.MOB_EFFECT)) {
            sink.accept(LostExpedition.id("muffled"), MUFFLED);
            sink.accept(LostExpedition.id("disguised"), DISGUISED);
            sink.accept(LostExpedition.id("clear_headed"), CLEAR_HEADED);
            sink.accept(LostExpedition.id("light_footed"), LIGHT_FOOTED);
        } else if (registry.equals(Registries.CREATIVE_MODE_TAB)) {
            sink.accept(LostExpedition.id("lost_expedition"), tabBuilder.get()
                    .title(Component.translatable("itemGroup.lost_expedition"))
                    .icon(() -> new ItemStack(fieldJournal))
                    .build());
        }
    }

    public static List<Item> creativeItems() {
        return List.of(fieldJournal, relicScrap, feltWraps, filedKey, forgedSignet, pearlCharm, reedSandals, suspiciousDirtItem);
    }

    public static Holder<MobEffect> holder(MobEffect effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect);
    }

    public static Holder<MobEffect> miningFatigue() {
        return MobEffects.MINING_FATIGUE;
    }

    private static Item.Properties relic(Item.Properties properties) {
        return properties.stacksTo(1).rarity(Rarity.UNCOMMON);
    }

    private static Item item(Sink sink, String name, Function<Item.Properties, Item> factory) {
        Identifier id = LostExpedition.id(name);
        Item item = factory.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)));
        sink.accept(id, item);
        return item;
    }
}

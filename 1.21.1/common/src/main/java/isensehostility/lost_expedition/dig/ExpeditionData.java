package isensehostility.lost_expedition.dig;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.journal.JournalEntry;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** Saved with the world: the state of every camp someone has dug at, and what is in each player's journal. */
public final class ExpeditionData extends SavedData {
    public static final Codec<ExpeditionData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DigSite.CODEC.listOf().optionalFieldOf("sites", List.of()).forGetter(data -> List.copyOf(data.sites.values())),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, JournalEntry.CODEC.listOf()).optionalFieldOf("journals", Map.of()).forGetter(data -> data.journals)
    ).apply(instance, ExpeditionData::new));
    private static final SavedData.Factory<ExpeditionData> FACTORY = new SavedData.Factory<>(ExpeditionData::new, ExpeditionData::load, null);

    private final Map<GlobalPos, DigSite> sites = new LinkedHashMap<>();
    private final Map<UUID, List<JournalEntry>> journals = new HashMap<>();

    private ExpeditionData() {
    }

    private ExpeditionData(List<DigSite> sites, Map<UUID, List<JournalEntry>> journals) {
        sites.forEach(site -> this.sites.put(site.camp(), site));
        journals.forEach((player, entries) -> this.journals.put(player, new ArrayList<>(entries)));
    }

    public static ExpeditionData of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "lost_expedition");
    }

    private static ExpeditionData load(CompoundTag tag, HolderLookup.Provider registries) {
        return CODEC.parse(NbtOps.INSTANCE, tag.get("data"))
                .resultOrPartial(error -> LostExpedition.LOGGER.error("Couldn't read all camps and journals: {}", error))
                .orElseGet(ExpeditionData::new);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("data", CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow());
        return tag;
    }

    /** The camp's state. Call {@link #setDirty()} after changing it. */
    public DigSite site(GlobalPos camp, Function<GlobalPos, DigSite> discover) {
        return this.sites.computeIfAbsent(camp, discover);
    }

    /** The player's journal, oldest camp first. Call {@link #setDirty()} after changing it. */
    public List<JournalEntry> journal(UUID player) {
        return this.journals.computeIfAbsent(player, id -> new ArrayList<>());
    }
}

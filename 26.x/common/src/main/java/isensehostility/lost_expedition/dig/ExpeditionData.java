package isensehostility.lost_expedition.dig;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.journal.JournalEntry;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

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
    private static final SavedDataType<ExpeditionData> TYPE = new SavedDataType<>(
            LostExpedition.id("expeditions"), ExpeditionData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<GlobalPos, DigSite> sites = new LinkedHashMap<>();
    private final Map<UUID, List<JournalEntry>> journals = new HashMap<>();

    private ExpeditionData() {
    }

    private ExpeditionData(List<DigSite> sites, Map<UUID, List<JournalEntry>> journals) {
        sites.forEach(site -> this.sites.put(site.camp(), site));
        journals.forEach((player, entries) -> this.journals.put(player, new ArrayList<>(entries)));
    }

    public static ExpeditionData of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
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

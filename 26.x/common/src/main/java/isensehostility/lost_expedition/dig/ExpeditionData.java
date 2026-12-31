package isensehostility.lost_expedition.dig;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.journal.JournalEntry;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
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
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, JournalEntry.CODEC.listOf()).optionalFieldOf("journals", Map.of()).forGetter(data -> data.journals),
            Codec.BOOL.optionalFieldOf("has_old_data", false).forGetter(data -> data.hasOldData)
    ).apply(instance, ExpeditionData::new));
    private static final SavedDataType<ExpeditionData> TYPE = new SavedDataType<>(
            LostExpedition.id("expeditions"), ExpeditionData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    /** Where Minecraft 1.20.1 and 1.21.1 have it. The game leaves this file alone when it moves the world to a newer version. */
    private static final String OLD_FILE = "data/lost_expedition.dat";

    private final Map<GlobalPos, DigSite> sites = new LinkedHashMap<>();
    private final Map<UUID, List<JournalEntry>> journals = new HashMap<>();
    /** Whether everything in the old file is in here. */
    private boolean hasOldData;
    private boolean lookedForOldData;

    private ExpeditionData() {
    }

    private ExpeditionData(List<DigSite> sites, Map<UUID, List<JournalEntry>> journals, boolean hasOldData) {
        sites.forEach(site -> this.sites.put(site.camp(), site));
        journals.forEach((player, entries) -> this.journals.put(player, new ArrayList<>(entries)));
        this.hasOldData = hasOldData;
    }

    public static ExpeditionData of(MinecraftServer server) {
        ExpeditionData data = server.overworld().getDataStorage().computeIfAbsent(TYPE);
        if (!data.lookedForOldData) {
            data.lookedForOldData = true;
            data.addOldData(server.getWorldPath(LevelResource.ROOT).resolve(OLD_FILE));
        }
        return data;
    }

    /** Adds what an older Minecraft version saved, once. The world may have been played in since, so nothing gets replaced. */
    public void addOldData(Path file) {
        if (this.hasOldData || !Files.exists(file)) {
            return;
        }
        try {
            CODEC.parse(NbtOps.INSTANCE, NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompoundOrEmpty("data").getCompoundOrEmpty("data"))
                    .resultOrPartial(error -> LostExpedition.LOGGER.error("Couldn't read all camps and journals in {}: {}", file, error))
                    .ifPresent(this::addOldData);
        } catch (Exception e) {
            LostExpedition.LOGGER.error("Couldn't read {}", file, e);
        }
    }

    private void addOldData(ExpeditionData old) {
        old.sites.forEach((camp, site) -> this.sites.merge(camp, site, (now, before) -> now.after(before)));
        old.journals.forEach((player, before) -> {
            List<JournalEntry> journal = new ArrayList<>(before);
            for (JournalEntry entry : this.journal(player)) {
                int index = 0;
                while (index < journal.size() && !journal.get(index).sameStory(entry.camp(), entry.expedition(), entry.story())) {
                    index++;
                }
                if (index == journal.size()) {
                    journal.add(entry);
                } else {
                    journal.set(index, journal.get(index).and(entry));
                }
            }
            this.journals.put(player, journal);
        });
        this.hasOldData = true;
        this.setDirty();
        LostExpedition.LOGGER.info("Added {} camps and {} journals from an older Minecraft version", old.sites.size(), old.journals.size());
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

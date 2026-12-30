package isensehostility.lost_expedition.dig;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import isensehostility.lost_expedition.LostExpedition;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;

import java.io.Reader;
import java.util.Collections;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/** The expeditions of the data packs in use. A {@code /reload} brings a new resource manager, and with it a new list. */
public final class Expeditions {
    private static final FileToIdConverter FILES = FileToIdConverter.json("lost_expedition/expedition");
    private static ResourceManager loadedFrom;
    private static SortedMap<ResourceLocation, Expedition> loaded = Collections.emptySortedMap();

    private Expeditions() {
    }

    public static synchronized SortedMap<ResourceLocation, Expedition> all(MinecraftServer server) {
        ResourceManager resources = server.getResourceManager();
        if (resources != loadedFrom) {
            loaded = load(resources);
            loadedFrom = resources;
        }
        return loaded;
    }

    private static SortedMap<ResourceLocation, Expedition> load(ResourceManager resources) {
        SortedMap<ResourceLocation, Expedition> expeditions = new TreeMap<>();
        FILES.listMatchingResources(resources).forEach((file, resource) -> {
            ResourceLocation id = FILES.fileToId(file);
            try (Reader reader = resource.openAsReader()) {
                JsonElement json = JsonParser.parseReader(reader);
                Expedition.CODEC.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(error -> LostExpedition.LOGGER.error("Couldn't read expedition {}: {}", id, error))
                        .ifPresent(expedition -> expeditions.put(id, expedition));
            } catch (Exception e) {
                LostExpedition.LOGGER.error("Couldn't read expedition {}", id, e);
            }
        });
        return Collections.unmodifiableSortedMap(expeditions);
    }

    /** Picks an expedition by weight. The same random numbers always give the same one. */
    public static ResourceLocation pick(Map<ResourceLocation, Expedition> expeditions, RandomSource random) {
        int total = expeditions.values().stream().mapToInt(Expedition::weight).sum();
        int at = random.nextInt(total);
        for (Map.Entry<ResourceLocation, Expedition> entry : expeditions.entrySet()) {
            at -= entry.getValue().weight();
            if (at < 0) {
                return entry.getKey();
            }
        }
        throw new IllegalStateException("No expeditions to pick from");
    }
}

package isensehostility.lost_expedition.gametest;

import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.dig.DigSite;
import isensehostility.lost_expedition.dig.ExpeditionData;
import isensehostility.lost_expedition.item.RelicItem;
import isensehostility.lost_expedition.journal.JournalEntry;
import isensehostility.lost_expedition.registry.ModContent;
import isensehostility.lost_expedition.registry.ModTags;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.List;

/**
 * Digs up camps in a normal world and follows where they lead, as the game tests only have a flat world without structures.
 * Runs when the server starts with -Dlost_expedition.worldcheck=true, and stops it after.
 */
public class WorldCheck implements ModInitializer {
    private static final int CAMPS = 6;

    @Override
    public void onInitialize() {
        if (Boolean.getBoolean("lost_expedition.worldcheck")) {
            ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                try {
                    check(server);
                    LostExpedition.LOGGER.info("World check passed");
                } catch (Throwable e) {
                    LostExpedition.LOGGER.error("World check failed", e);
                }
                server.halt(false);
            });
        }
    }

    private static void check(MinecraftServer server) {
        ServerLevel level = server.overworld();
        ServerPlayer player = DigGameTests.player(level, new BlockPos(0, 200, 0));
        for (int i = 0; i < CAMPS; i++) {
            BlockPos camp = level.findNearestMapStructure(ModTags.CAMPS, new BlockPos(i * 3000, 64, i % 2 * 3000), 100, false);
            require(camp != null, "There are no camps");
            List<BlockPos> patches = patches(level, camp);
            // A village can be built right through a camp. What matters is still in there, if there are four patches left.
            boolean village = patches.size() >= 4 && hasVillage(level, patches.get(0));
            require(patches.size() == DigSite.PATCHES || village, "The camp at " + camp + " has " + patches.size() + " patches");
            player.getInventory().clearContent();
            List<ItemStack> pages = new ArrayList<>();
            List<ItemStack> finds = new ArrayList<>();
            int relics = 0;
            for (BlockPos pos : patches) {
                ItemStack find = DigGameTests.dig(level, pos, player);
                finds.add(find);
                if (find.is(ModContent.tornPage)) {
                    pages.add(find);
                }
                relics += find.getItem() instanceof RelicItem ? 1 : 0;
            }
            require(pages.size() == 3 && relics == 1, "Expected 3 pages, a relic and 2 supplies, got " + finds);
            long start = System.nanoTime();
            pages.forEach(page -> DigGameTests.use(player, page));
            long millis = (System.nanoTime() - start) / 1_000_000;

            List<JournalEntry> journal = ExpeditionData.of(server).journal(player.getUUID());
            JournalEntry entry = journal.get(journal.size() - 1);
            require(journal.size() == i + 1 && entry.complete(), "The journal is missing something: " + journal);
            int maps = DigGameTests.count(player, Items.FILLED_MAP);
            require(maps == (entry.destination().isPresent() ? 1 : 0), "Got " + maps + " maps to " + entry.destination());
            String where = entry.destination().map(pos -> (int) Math.sqrt(pos.distSqr(entry.camp().pos().atY(pos.getY()))) + " blocks away").orElse("nowhere to be found");
            LostExpedition.LOGGER.info("Camp {} at {} ({}): {} is {}, looking took {} ms", i + 1, camp.toShortString(), level.getBiome(camp.atY(100)).unwrapKey().orElseThrow().identifier(),
                    entry.expedition(), where, millis);
            if (maps == 1) {
                ItemStack map = map(player);
                require(!map.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY).decorations().isEmpty(), "The map has no X on it");
                require(!map.getHoverName().getString().contains("lost_expedition"), "The map has no name");
            }
        }
    }

    private static ItemStack map(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(Items.FILLED_MAP)) {
                return player.getInventory().getItem(slot);
            }
        }
        throw new IllegalStateException("No map");
    }

    private static List<BlockPos> patches(ServerLevel level, BlockPos camp) {
        List<BlockPos> patches = new ArrayList<>();
        for (int x = camp.getX() - 48; x <= camp.getX() + 63; x++) {
            for (int z = camp.getZ() - 48; z <= camp.getZ() + 63; z++) {
                level.getChunk(x >> 4, z >> 4);
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                // A tent or a tree could be above it.
                for (int y = top; y > top - 30; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.getBlockState(pos).is(ModContent.suspiciousDirt)) {
                        patches.add(pos);
                    }
                }
            }
        }
        return patches;
    }

    private static boolean hasVillage(ServerLevel level, BlockPos patch) {
        for (BlockPos pos : BlockPos.betweenClosed(patch.offset(-13, 0, -13), patch.offset(13, 0, 13))) {
            // Without a village this is null on 26.4, and one without pieces before that.
            StructureStart village = level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE);
            if (village != null && !village.getPieces().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}

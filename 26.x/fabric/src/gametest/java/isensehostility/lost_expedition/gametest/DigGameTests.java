package isensehostility.lost_expedition.gametest;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.dig.DigSite;
import isensehostility.lost_expedition.dig.DigSites;
import isensehostility.lost_expedition.dig.Expedition;
import isensehostility.lost_expedition.dig.ExpeditionData;
import isensehostility.lost_expedition.dig.Expeditions;
import isensehostility.lost_expedition.dig.Find;
import isensehostility.lost_expedition.item.RelicItem;
import isensehostility.lost_expedition.journal.JournalEntry;
import isensehostility.lost_expedition.journal.Journals;
import isensehostility.lost_expedition.journal.TornPage;
import isensehostility.lost_expedition.mixin.BrushableBlockEntityAccessor;
import isensehostility.lost_expedition.registry.ModContent;
import isensehostility.lost_expedition.registry.ModTags;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.commands.PlaceCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Camps, digging and the journal. */
public class DigGameTests {
    /** Camps are bigger than a test's plot, so they go somewhere out of the way. Every camp gets its own place. */
    private static int campsPlaced;
    private static int playersMade;

    @GameTest
    public void mixinsApply(GameTestHelper helper) {
        // Loads every mixin target. A mixin that doesn't apply throws here.
        MixinEnvironment.getCurrentEnvironment().audit();
        helper.succeed();
    }

    @GameTest
    public void expeditionsAreComplete(GameTestHelper helper) {
        var expeditions = Expeditions.all(helper.getLevel().getServer());
        helper.assertTrue(expeditions.size() == 5, "Expected 5 expeditions, got " + expeditions.keySet());
        var structures = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE);
        expeditions.forEach((id, expedition) -> {
            helper.assertTrue(expedition.relic() instanceof RelicItem, id + " has no relic");
            helper.assertTrue(structures.get(expedition.destination()).map(set -> set.size() > 0).orElse(false), id + " is headed nowhere");
            assertTranslated(helper, Expedition.name(id));
            assertTranslated(helper, Expedition.destinationName(id));
            for (int story = 0; story < expedition.stories(); story++) {
                for (int page = 0; page < TornPage.PAGES; page++) {
                    assertTranslated(helper, Expedition.page(id, story, page));
                }
            }
        });
        for (Item item : ModContent.creativeItems()) {
            assertTranslated(helper, new ItemStack(item).getHoverName());
        }
        for (String advancement : List.of("root", "relic", "whole_story", "every_expedition")) {
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(LostExpedition.id(advancement)) != null, "No advancement " + advancement);
        }
        helper.succeed();
    }

    private static void assertTranslated(GameTestHelper helper, Component text) {
        helper.assertTrue(!text.getString().contains("lost_expedition"), "Not translated: " + text.getString());
    }

    @GameTest(maxTicks = 400)
    public void everyCampHasSixPatches(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int camps = 0;
        for (Holder<Structure> camp : level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getTagOrEmpty(ModTags.CAMPS)) {
            for (int i = 0; i < 2; i++) {
                List<BlockPos> patches = placeCamp(helper, (Holder.Reference<Structure>) camp);
                helper.assertTrue(patches.size() == DigSite.PATCHES, camp + " has " + patches.size() + " patches");
                Set<Long> seeds = new HashSet<>();
                for (BlockPos pos : patches) {
                    BrushableBlockEntityAccessor patch = (BrushableBlockEntityAccessor) level.getBlockEntity(pos);
                    helper.assertTrue(DigSites.CAMP_SUPPLIES.equals(patch.lost_expedition$getLootTable()), "A patch has no loot table");
                    seeds.add(patch.lost_expedition$getLootTableSeed());
                    helper.assertTrue(level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty(), camp + " has a patch below " + level.getBlockState(pos.above()));
                }
                helper.assertTrue(seeds.size() == 1 && !seeds.contains(0L), "The patches should all point to one camp, got " + seeds);
                camps++;
            }
        }
        helper.assertTrue(camps > 0, "There are no camps");
        helper.succeed();
    }

    @GameTest
    public void aCampWithFewPathsUsesOtherGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(3000, 100, 5000);
        //? if >=26.3 {
        StructureTemplateManager templates = level.getStructureTemplateManager();
        //?} else
        //StructureTemplateManager templates = level.getStructureManager();
        // Seven by seven blocks of sand with three dirt paths, and more than half of it under logs.
        StructurePoolElement element = StructurePoolElement.single("lost_expedition_gametest:few_paths").apply(StructureTemplatePool.Projection.RIGID);
        BoundingBox bounds = element.getBoundingBox(templates, pos, Rotation.NONE);
        StructurePiece piece = new PoolElementStructurePiece(templates, element, pos, 1, Rotation.NONE, bounds, LiquidSettings.IGNORE_WATERLOGGING);
        Structure camp = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getTagOrEmpty(ModTags.CAMPS).iterator().next().value();
        DigSites.buryFinds(level, camp, new PiecesContainer(List.of(piece)), bounds);
        Set<BlockPos> patches = new HashSet<>();
        for (BlockPos at : BlockPos.betweenClosed(pos, pos.offset(6, 1, 6))) {
            if (level.getBlockState(at).is(ModContent.suspiciousDirt)) {
                patches.add(at.immutable());
                helper.assertTrue(at.getY() == pos.getY() && at.getZ() <= pos.getZ() + 3, "There is a patch below a log: " + at);
            }
        }
        helper.assertTrue(patches.size() == DigSite.PATCHES, "Expected six patches, got " + patches);
        helper.assertTrue(patches.containsAll(List.of(pos.offset(1, 0, 1), pos.offset(3, 0, 1), pos.offset(5, 0, 1))), "The paths should come first, got " + patches);
        helper.succeed();
    }

    @GameTest
    public void aCampHoldsThreePagesARelicAndSupplies(GameTestHelper helper) {
        for (int i = 0; i < 8; i++) {
            ServerPlayer player = player(helper);
            List<ItemStack> finds = new ArrayList<>();
            for (BlockPos pos : placeCamp(helper)) {
                finds.add(dig(helper, pos, player));
                helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.DIRT), "Brushing should leave dirt");
            }
            assertFinds(helper, finds, 2);
        }
        helper.succeed();
    }

    @GameTest
    public void aCampThatGeneratesAgainHasEverythingAgain(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var camps = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE).getTagOrEmpty(ModTags.CAMPS);
        var camp = (Holder.Reference<Structure>) camps.iterator().next();
        BlockPos pos = new BlockPos(3000, 0, 4000);
        for (int i = 0; i < 2; i++) {
            List<ItemStack> finds = new ArrayList<>();
            placeCamp(helper, camp, pos).forEach(patch -> finds.add(dig(helper, patch, player)));
            assertFinds(helper, finds, 2);
        }
        helper.succeed();
    }

    @GameTest
    public void breakingPatchesOnlyCostsSupplies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        // Two patches broken before brushing them.
        List<BlockPos> patches = placeCamp(helper);
        breakBlock(level, patches.remove(0), player);
        breakBlock(level, patches.remove(0), player);
        List<ItemStack> finds = new ArrayList<>();
        patches.forEach(pos -> finds.add(dig(helper, pos, player)));
        assertFinds(helper, finds, 0);

        // Two broken halfway through, whatever was in them.
        List<BlockPos> others = placeCamp(helper);
        for (int i = 0; i < 2; i++) {
            BlockPos pos = others.remove(0);
            brush(level, pos, player, 1);
            helper.assertTrue(!((BrushableBlockEntity) level.getBlockEntity(pos)).getItem().isEmpty(), "One stroke should show the find");
            breakBlock(level, pos, player);
        }
        List<ItemStack> left = new ArrayList<>();
        others.forEach(pos -> left.add(dig(helper, pos, player)));
        assertFinds(helper, left, 0);
        helper.succeed();
    }

    @GameTest
    public void explosionsOnlyCostSupplies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int blownUp = 0;
        for (int i = 0; i < 20 && blownUp < 3; i++) {
            List<BlockPos> patches = placeCamp(helper);
            BlockPos target = patches.get(0);
            level.explode(null, target.getX() + 0.5, target.getY() + 1.2, target.getZ() + 0.5, 1, Level.ExplosionInteraction.TNT);
            patches.removeIf(pos -> !level.getBlockState(pos).is(ModContent.suspiciousDirt));
            // With less than four patches left, there's no room for everything.
            if (patches.size() == DigSite.PATCHES || patches.size() < 4) {
                continue;
            }
            ServerPlayer player = player(helper);
            List<ItemStack> finds = new ArrayList<>();
            patches.forEach(pos -> finds.add(dig(helper, pos, player)));
            assertFinds(helper, finds, patches.size() - 4);
            blownUp++;
        }
        helper.assertTrue(blownUp == 3, "Expected to blow up patches at 3 camps, got " + blownUp);
        helper.succeed();
    }

    @GameTest
    public void aBuildingOnTheCampOnlyCostsSupplies(GameTestHelper helper) {
        for (int i = 0; i < 4; i++) {
            ServerPlayer player = player(helper);
            List<BlockPos> patches = placeCamp(helper);
            // A village that generates after the camp replaces blocks like this.
            helper.getLevel().setBlockAndUpdate(patches.remove(0), Blocks.STONE.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(patches.remove(0), Blocks.STONE.defaultBlockState());
            List<ItemStack> finds = new ArrayList<>();
            patches.forEach(pos -> finds.add(dig(helper, pos, player)));
            assertFinds(helper, finds, 0);
        }
        helper.succeed();
    }

    @GameTest
    public void theLastPatchHasWhatIsBuiltOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int left = 1; left <= 3; left++) {
            ServerPlayer player = player(helper);
            List<BlockPos> patches = placeCamp(helper);
            while (patches.size() > left) {
                level.setBlockAndUpdate(patches.remove(0), Blocks.STONE.defaultBlockState());
            }
            List<ItemStack> finds = new ArrayList<>();
            patches.forEach(pos -> finds.add(dig(helper, pos, player)));
            finds.addAll(covered(level, patches.get(left - 1)));
            assertFinds(helper, finds, 0);
        }

        // Those that a player broke are wasted.
        ServerPlayer player = player(helper);
        List<BlockPos> patches = placeCamp(helper);
        while (patches.size() > 2) {
            breakBlock(level, patches.remove(0), player);
        }
        patches.forEach(pos -> dig(helper, pos, player));
        helper.assertTrue(covered(level, patches.get(1)).isEmpty(), "Broken patches shouldn't give anything");
        helper.succeed();
    }

    /** What came out of the last patch, apart from its own find: pages, relics and scraps. */
    static List<ItemStack> covered(ServerLevel level, BlockPos pos) {
        List<ItemStack> finds = new ArrayList<>();
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2))) {
            if (drop.getItem().is(ModContent.tornPage) || drop.getItem().getItem() instanceof RelicItem || drop.getItem().is(ModContent.relicScrap)) {
                finds.add(drop.getItem().copy());
                drop.discard();
            }
        }
        return finds;
    }

    @GameTest(maxTicks = 400)
    public void aRuinedPortalNextToTheCampCostsNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var portal = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.RUINED_PORTAL_STANDARD);
        var camp = (Holder.Reference<Structure>) level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getTagOrEmpty(ModTags.CAMPS).iterator().next();
        int portals = 0;
        for (int i = 0; i < 24; i++) {
            // Both are placed from the corner of this chunk. The portal is always in it, and the camp can be on any side.
            BlockPos corner = new BlockPos(3008 + i * 160, 0, 8000);
            List<BlockPos> patches = placeCamp(helper, camp, corner);
            if (patches.stream().anyMatch(pos -> pos.getX() > corner.getX() && pos.getZ() > corner.getZ())) {
                continue;
            }
            placeStructure(level, portal, corner);
            portals++;
            patches.removeIf(pos -> level.getBlockState(pos).is(ModContent.suspiciousDirt));
            helper.assertTrue(patches.isEmpty(), "The portal's netherrack covered " + patches);
        }
        helper.assertTrue(portals > 8, "Only " + portals + " camps have a portal");
        helper.succeed();
    }

    @GameTest
    public void aKnownRelicTurnsIntoScraps(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (var expedition : Expeditions.all(helper.getLevel().getServer()).values()) {
            player.getInventory().add(new ItemStack(expedition.relic()));
        }
        List<ItemStack> finds = new ArrayList<>();
        placeCamp(helper).forEach(pos -> finds.add(dig(helper, pos, player)));
        helper.assertTrue(finds.stream().noneMatch(find -> find.getItem() instanceof RelicItem), "Got a second relic");
        helper.assertTrue(finds.stream().anyMatch(find -> find.is(ModContent.relicScrap) && find.getCount() == 3), "Expected 3 scraps, got " + finds);
        helper.succeed();
    }

    @GameTest
    public void otherSitesGiveScrapsNow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        Set<String> kept = new TreeSet<>();
        int scraps = 0;
        for (int i = 1; i <= 300; i++) {
            level.setBlockAndUpdate(pos, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState());
            ((BrushableBlockEntity) level.getBlockEntity(pos)).setLootTable(BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_COMMON, i);
            ItemStack find = dig(helper, pos, player);
            if (find.is(ModContent.relicScrap)) {
                scraps++;
            } else {
                kept.add(BuiltInRegistries.ITEM.getKey(find.getItem()).getPath());
            }
        }
        helper.assertTrue(scraps > 40 && scraps < 140, "Expected about 85 scraps in 300 finds, got " + scraps);
        helper.assertTrue(kept.contains("emerald") && kept.contains("wheat"), "The usual finds should still turn up, got " + kept);
        helper.succeed();
    }

    @GameTest
    public void readingPagesFillsTheJournal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        List<ItemStack> pages = new ArrayList<>();
        for (BlockPos pos : placeCamp(helper)) {
            ItemStack find = dig(helper, pos, player);
            if (find.is(ModContent.tornPage)) {
                pages.add(find);
            }
        }
        helper.assertTrue(pages.size() == 3, "Expected 3 pages, got " + pages);
        ItemStack copy = pages.get(0).copy();
        for (ItemStack page : pages) {
            use(player, page);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "Reading should use up the page");
        }
        helper.assertTrue(count(player, ModContent.fieldJournal) == 1, "Expected one free journal");
        use(player, copy);
        helper.assertTrue(player.getMainHandItem().is(ModContent.tornPage), "A page that's already in the journal shouldn't be used up");

        List<JournalEntry> journal = ExpeditionData.of(level.getServer()).journal(player.getUUID());
        helper.assertTrue(journal.size() == 1 && journal.get(0).complete(), "Expected one complete story, got " + journal);
        // This flat test world has nowhere to go. WorldCheck has the version with a map.
        helper.assertTrue(journal.get(0).destination().isEmpty(), "There shouldn't be a destination here");
        helper.assertTrue(hasAdvancement(player, "whole_story"), "No advancement for a whole story");
        helper.assertTrue(!hasAdvancement(player, "every_expedition"), "One expedition isn't every expedition");

        ItemStack book = new ItemStack(ModContent.fieldJournal);
        use(player, book);
        var content = player.getMainHandItem().get(DataComponents.WRITTEN_BOOK_CONTENT);
        helper.assertTrue(content != null && content.pages().size() == 5, "Expected a cover, three pages and a destination, got " + content);
        for (var page : content.pages()) {
            helper.assertTrue(!page.raw().getString().contains("lost_expedition"), "Not translated: " + page.raw().getString());
        }
        helper.succeed();
    }

    @GameTest
    public void allExpeditionsEarnTheLastAdvancement(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        int camp = 1;
        for (Identifier id : Expeditions.all(helper.getLevel().getServer()).keySet()) {
            helper.assertTrue(!hasAdvancement(player, "every_expedition"), "Too early for the last advancement");
            for (int page = 0; page < TornPage.PAGES; page++) {
                Journals.read(player, new TornPage(GlobalPos.of(helper.getLevel().dimension(), new BlockPos(camp, 0, 0)), id, 0, page));
            }
            camp++;
        }
        helper.assertTrue(hasAdvancement(player, "every_expedition"), "No advancement for all expeditions");
        helper.succeed();
    }

    @GameTest
    public void itemsFrom1201KeepTheirPageAndCharges(GameTestHelper helper) {
        ItemStack page = from1201(helper, "{id:\"lost_expedition:torn_page\",Count:1b,tag:{Page:{camp:{dimension:\"minecraft:overworld\",pos:[I;40,60,-8]},expedition:\"lost_expedition:divers\",story:2,page:1}}}");
        TornPage expected = new TornPage(GlobalPos.of(Level.OVERWORLD, new BlockPos(40, 60, -8)), LostExpedition.id("divers"), 2, 1);
        helper.assertTrue(expected.equals(TornPage.of(page)), "The page should still be " + expected + ", got " + TornPage.of(page));
        ServerPlayer player = player(helper);
        use(player, page);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Reading an old page should use it up");

        ItemStack charm = from1201(helper, "{id:\"lost_expedition:pearl_charm\",Count:1b,tag:{Charges:1}}");
        helper.assertTrue(RelicItem.charges(charm) == 1, "The relic had 1 charge, and now " + RelicItem.charges(charm));
        use(player, charm);
        helper.assertTrue(RelicItem.charges(charm) == 0, "Using it should cost the last charge");
        ItemStack fresh = from1201(helper, "{id:\"lost_expedition:pearl_charm\",Count:1b}");
        helper.assertTrue(RelicItem.charges(fresh) == RelicItem.MAX_CHARGES, "An unused relic should be full");
        helper.succeed();
    }

    /** An item as Minecraft 1.20.1 saved it, brought up to date the way the game does it. */
    private static ItemStack from1201(GameTestHelper helper, String item) {
        try {
            var updated = DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, (Tag) TagParser.parseCompoundFully(item)), 3465,
                    SharedConstants.getCurrentVersion().dataVersion().version());
            return ItemStack.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), updated.getValue()).getOrThrow();
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest
    public void anOldWorldAddsItsCampsAndJournals(GameTestHelper helper) {
        UUID reader = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        TornPage shared = pageOf(1, "miners");
        TornPage elsewhere = pageOf(2, "divers");
        TornPage recent = pageOf(3, "deserters");
        ExpeditionData old = emptyData();
        old.journal(reader).add(JournalEntry.of(shared).with(0).with(1));
        old.journal(reader).add(JournalEntry.of(elsewhere).with(0));
        old.journal(other).add(JournalEntry.of(shared).with(2));
        ExpeditionData now = emptyData();
        now.journal(reader).add(JournalEntry.of(recent).with(0));
        now.journal(reader).add(JournalEntry.of(shared).with(2));
        // Three finds are gone from the old camp, and one more since: the first page, which came out twice.
        DigSite before = old.site(shared.camp(), camp -> new DigSite(camp, shared.expedition(), 0));
        before.dig(DigSite.PATCHES);
        before.dig(DigSite.PATCHES);
        before.dig(DigSite.PATCHES);
        now.site(shared.camp(), camp -> new DigSite(camp, shared.expedition(), 0)).dig(DigSite.PATCHES);

        try {
            Path file = Files.createTempFile("lost_expedition", ".dat");
            CompoundTag data = new CompoundTag();
            data.put("data", ExpeditionData.CODEC.encodeStart(NbtOps.INSTANCE, old).getOrThrow());
            CompoundTag root = new CompoundTag();
            root.put("data", data);
            NbtIo.writeCompressed(root, file);
            now.addOldData(file);
            // Only the first time counts, also after saving.
            now = ExpeditionData.CODEC.parse(JsonOps.INSTANCE, ExpeditionData.CODEC.encodeStart(JsonOps.INSTANCE, now).getOrThrow()).getOrThrow();
            now.addOldData(file);
            Files.delete(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        List<JournalEntry> journal = now.journal(reader);
        helper.assertTrue(journal.size() == 3, "Expected three camps, got " + journal);
        helper.assertTrue(journal.get(0).camp().equals(shared.camp()) && journal.get(0).complete() && journal.get(0).mapDue(), "The pages from before and after should make one story, got " + journal);
        helper.assertTrue(journal.get(1).pageCount() == 1 && journal.get(2).camp().equals(recent.camp()), "The camps should be in order, got " + journal);
        helper.assertTrue(now.journal(other).size() == 1 && now.journal(other).get(0).has(2), "The other player's journal is missing");
        DigSite site = now.site(shared.camp(), camp -> new DigSite(camp, shared.expedition(), 0));
        helper.assertTrue(site.dig(DigSite.PATCHES) == Find.PAGE_3 && site.dig(DigSite.PATCHES) == Find.RELIC, "Only the last page and the relic should be left");

        // Opening the journal finishes the story that came together: once.
        ServerPlayer player = player(helper);
        ExpeditionData.of(helper.getLevel().getServer()).journal(player.getUUID()).addAll(journal);
        Journals.book(player);
        helper.assertTrue(hasAdvancement(player, "whole_story"), "No advancement for the story that came together");
        helper.assertTrue(ExpeditionData.of(helper.getLevel().getServer()).journal(player.getUUID()).stream().noneMatch(JournalEntry::mapDue), "The map should be given only once");
        helper.succeed();
    }

    private static ExpeditionData emptyData() {
        return ExpeditionData.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();
    }

    private static TornPage pageOf(int camp, String expedition) {
        return new TornPage(GlobalPos.of(Level.OVERWORLD, new BlockPos(camp * 1000, 0, 0)), LostExpedition.id(expedition), 0, 0);
    }

    @GameTest
    public void savedDataSurvivesARoundTrip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        List<BlockPos> patches = placeCamp(helper);
        ItemStack first = dig(helper, patches.get(0), player);
        Journals.read(player, first.get(ModContent.TORN_PAGE_CONTENT));
        ExpeditionData data = ExpeditionData.of(level.getServer());
        var json = ExpeditionData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        var again = ExpeditionData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        helper.assertTrue(again.journal(player.getUUID()).equals(data.journal(player.getUUID())), "The journal changed");
        helper.assertTrue(json.equals(ExpeditionData.CODEC.encodeStart(JsonOps.INSTANCE, again).getOrThrow()), "The camps changed");
        helper.succeed();
    }

    @GameTest(maxTicks = 160)
    public void suspiciousDirtStaysPutAndFillsBackIn(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 3, 2);
        helper.setBlock(pos, ModContent.suspiciousDirt);
        BlockPos absolute = helper.absolutePos(pos);
        ((BrushableBlockEntity) helper.getLevel().getBlockEntity(absolute)).setLootTable(DigSites.CAMP_SUPPLIES, 7);
        brush(helper.getLevel(), absolute, player(helper), 5);
        helper.assertTrue(helper.getBlockState(pos).getValue(BlockStateProperties.DUSTED) > 0, "Brushing should show");
        helper.runAfterDelay(140, () -> {
            helper.assertBlockPresent(ModContent.suspiciousDirt, pos);
            helper.assertTrue(helper.getBlockState(pos).getValue(BlockStateProperties.DUSTED) == 0, "It should fill back in when nobody brushes it");
            helper.succeed();
        });
    }

    private static void assertFinds(GameTestHelper helper, List<ItemStack> finds, int supplies) {
        Set<Integer> pages = new HashSet<>();
        int relics = 0;
        int others = 0;
        for (ItemStack find : finds) {
            TornPage page = find.get(ModContent.TORN_PAGE_CONTENT);
            if (page != null) {
                pages.add(page.page());
            } else if (find.getItem() instanceof RelicItem) {
                relics++;
            } else if (!find.isEmpty()) {
                others++;
            }
        }
        helper.assertTrue(pages.size() == 3 && relics == 1 && others == supplies, "Expected 3 pages, a relic and " + supplies + " supplies, got " + finds);
    }

    static boolean hasAdvancement(ServerPlayer player, String name) {
        AdvancementHolder advancement = player.level().getServer().getAdvancements().get(LostExpedition.id(name));
        return player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    static int count(ServerPlayer player, Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            count += stack.is(item) ? stack.getCount() : 0;
        }
        return count;
    }

    /** A survival player with a connection, as Fabric's FakePlayer can't earn advancements. */
    static ServerPlayer player(GameTestHelper helper) {
        return player(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
    }

    static ServerPlayer player(ServerLevel level, BlockPos pos) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "tester-" + ++playersMade), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    static void use(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    private static void placeStructure(ServerLevel level, Holder.Reference<Structure> structure, BlockPos pos) {
        try {
            PlaceCommand.placeStructure(level.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(level), structure, pos);
        } catch (Exception e) {
            throw new IllegalStateException("Couldn't place " + structure, e);
        }
    }

    private static List<BlockPos> placeCamp(GameTestHelper helper) {
        var camps = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE).getTagOrEmpty(ModTags.CAMPS).iterator();
        return placeCamp(helper, (Holder.Reference<Structure>) camps.next());
    }

    /** Places a camp and returns where its suspicious dirt is. */
    private static List<BlockPos> placeCamp(GameTestHelper helper, Holder.Reference<Structure> camp) {
        return placeCamp(helper, camp, new BlockPos(3000 + campsPlaced++ * 160, 0, 3000));
    }

    private static List<BlockPos> placeCamp(GameTestHelper helper, Holder.Reference<Structure> camp, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.getChunk((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z);
            }
        }
        int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        placeStructure(level, camp, pos);
        List<BlockPos> patches = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-56, ground - 16, -56), pos.offset(56, ground + 16, 56))) {
            if (level.getBlockState(at).is(ModContent.suspiciousDirt)) {
                patches.add(at.immutable());
            }
        }
        return patches;
    }

    /** Brushes a block all the way, and returns what comes out. */
    private static ItemStack dig(GameTestHelper helper, BlockPos pos, ServerPlayer player) {
        return dig(helper.getLevel(), pos, player);
    }

    static ItemStack dig(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BrushableBlockEntity patch = (BrushableBlockEntity) level.getBlockEntity(pos);
        brush(level, pos, player, 1);
        ItemStack find = patch.getItem().copy();
        // The first of these strokes comes too early to count.
        if (!brush(level, pos, player, 10)) {
            throw new IllegalStateException("Ten strokes should be enough");
        }
        // Plants nearby may drop something as well.
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5))) {
            if (ItemStack.matches(drop.getItem(), find)) {
                drop.discard();
                return find;
            }
        }
        throw new IllegalStateException(find + " didn't come out");
    }

    private static boolean brush(ServerLevel level, BlockPos pos, ServerPlayer player, int strokes) {
        BrushableBlockEntity patch = (BrushableBlockEntity) level.getBlockEntity(pos);
        boolean done = false;
        for (int i = 0; i < strokes; i++) {
            done = patch.brush(level.getGameTime() + i * 10L, level, player, Direction.UP, new ItemStack(Items.BRUSH));
        }
        return done;
    }

    private static void breakBlock(ServerLevel level, BlockPos pos, ServerPlayer player) {
        level.getBlockState(pos).getBlock().playerWillDestroy(level, pos, level.getBlockState(pos), player);
        level.removeBlock(pos, false);
    }
}

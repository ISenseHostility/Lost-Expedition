package isensehostility.lost_expedition.dig;

import isensehostility.lost_expedition.LostExpedition;
import isensehostility.lost_expedition.item.RelicItem;
import isensehostility.lost_expedition.journal.TornPage;
import isensehostility.lost_expedition.mixin.BrushableBlockEntityAccessor;
import isensehostility.lost_expedition.mixin.SinglePoolElementAccessor;
import isensehostility.lost_expedition.mixin.StructureTemplateAccessor;
import isensehostility.lost_expedition.registry.ModContent;
import isensehostility.lost_expedition.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.function.BiPredicate;

/**
 * Buries the finds when a camp generates, and decides what comes out when someone brushes them.
 * The loot table seed of every patch is the position of its camp, so they know where they belong.
 */
public final class DigSites {
    /** The supplies. It also marks a patch as part of a camp, so the pages and the relic can take a supply's place. */
    public static final ResourceKey<LootTable> CAMP_SUPPLIES = ResourceKey.create(Registries.LOOT_TABLE, LostExpedition.id("archaeology/camp_supplies"));
    /** How often a common find at any other brushing site is a Relic Scrap instead. */
    private static final float SCRAP_CHANCE = 0.4F;
    /** What a camp has when its relic is one the player already carries: enough to recharge it. */
    private static final int SCRAPS_FOR_KNOWN_RELIC = 3;
    /** How many chunks apart the patches of one camp can be. */
    private static final int CAMP_REACH = 3;

    private DigSites() {
    }

    /**
     * Swaps dirt paths in the camp's first piece for suspicious dirt, or other ground if there aren't enough.
     * This runs once for every chunk the camp touches, so the spots are worked out from the structure template
     * instead of the world: that way every chunk comes to the same list, and a camp always has exactly
     * {@link DigSite#PATCHES}.
     */
    public static void buryFinds(WorldGenLevel level, Structure structure, PiecesContainer pieces, BoundingBox chunkBounds) {
        if (pieces.pieces().isEmpty() || !level.registryAccess().lookupOrThrow(Registries.STRUCTURE).wrapAsHolder(structure).is(ModTags.CAMPS)) {
            return;
        }
        StructurePiece piece = pieces.pieces().get(0);
        BlockPos camp = piece.getBoundingBox().getCenter();
        RandomSource random = RandomSource.create(level.getSeed()).forkPositional().at(camp);
        List<BlockPos> spots = spots(level.getLevel(), piece, (ground, above) -> ground.is(Blocks.DIRT_PATH) && (above == null || above.canBeReplaced()));
        Util.shuffle(spots, random);
        if (spots.size() < DigSite.PATCHES) {
            // The camps of other mods can have just a few paths, or none at all.
            List<BlockPos> others = spots(level.getLevel(), piece, (ground, above) -> ground.is(ModTags.CAMP_GROUND) && above != null && above.isAir());
            Util.shuffle(others, random);
            spots.addAll(others);
        }
        for (BlockPos pos : spots.subList(0, Math.min(DigSite.PATCHES, spots.size()))) {
            if (chunkBounds.isInside(pos)) {
                level.setBlock(pos, ModContent.suspiciousDirt.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(pos) instanceof BrushableBlockEntity patch) {
                    patch.setLootTable(CAMP_SUPPLIES, camp.asLong());
                }
            }
        }
    }

    /** The blocks that {@code fits} accepts, by what they are and what's above them: null if that's not part of the piece. */
    private static List<BlockPos> spots(ServerLevel level, StructurePiece piece, BiPredicate<BlockState, BlockState> fits) {
        List<BlockPos> spots = new ArrayList<>();
        if (piece instanceof PoolElementStructurePiece poolPiece && poolPiece.getElement() instanceof SinglePoolElement element) {
            //? if >=26.3 {
            StructureTemplateManager templates = level.getStructureTemplateManager();
            //?} else
            //StructureTemplateManager templates = level.getStructureManager();
            StructureTemplate template = ((SinglePoolElementAccessor) element).lost_expedition$getTemplate(templates);
            List<StructureTemplate.Palette> palettes = ((StructureTemplateAccessor) template).lost_expedition$getPalettes();
            if (!palettes.isEmpty()) {
                Map<BlockPos, BlockState> blocks = new HashMap<>();
                palettes.get(0).blocks().forEach(block -> blocks.put(block.pos(), block.state()));
                StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(poolPiece.getRotation());
                blocks.forEach((pos, state) -> {
                    if (fits.test(state, blocks.get(pos.above()))) {
                        spots.add(StructureTemplate.calculateRelativePosition(settings, pos).offset(poolPiece.getPosition()));
                    }
                });
            }
        }
        spots.sort(Comparator.naturalOrder());
        return spots;
    }

    /** Called when a brush has just revealed what's in a block: returns what it should be instead. */
    public static ItemStack unearth(ServerLevel level, BlockPos pos, LivingEntity user, ResourceKey<LootTable> lootTable, long seed, ItemStack found) {
        if (!lootTable.equals(CAMP_SUPPLIES)) {
            boolean scrap = found.is(ModTags.COMMON_FINDS) && level.getRandom().nextFloat() < SCRAP_CHANCE;
            return scrap ? new ItemStack(ModContent.relicScrap) : found;
        }
        if (Expeditions.all(level.getServer()).isEmpty()) {
            return found;
        }
        DigSite site = site(level, pos, seed);
        int patches = seed != 0 ? 1 + otherPatches(level, pos, seed) : DigSite.PATCHES;
        ItemStack item = item(level, site, site.dig(patches), user, found);
        if (patches == 1 && wholeCampLoaded(level, pos)) {
            for (Find find : site.digCovered()) {
                ItemStack covered = item(level, site, find, user, ItemStack.EMPTY);
                if (!covered.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, covered));
                }
            }
        }
        ExpeditionData.of(level.getServer()).setDirty();
        return item;
    }

    private static ItemStack item(ServerLevel level, DigSite site, Find find, LivingEntity user, ItemStack supply) {
        if (find == Find.SUPPLY) {
            return supply;
        } else if (find == Find.RELIC) {
            Expedition expedition = Expeditions.all(level.getServer()).get(site.expedition());
            if (expedition == null) { // its data pack is gone
                return supply;
            }
            boolean known = user instanceof Player player && player.getInventory().contains(stack -> stack.is(expedition.relic()));
            return known ? new ItemStack(ModContent.relicScrap, SCRAPS_FOR_KNOWN_RELIC) : new ItemStack(expedition.relic());
        }
        ItemStack page = new ItemStack(ModContent.tornPage);
        page.set(ModContent.TORN_PAGE_CONTENT, new TornPage(site.camp(), site.expedition(), site.story(), find.page()));
        return page;
    }

    /**
     * How many patches nobody has touched yet are left around {@code pos}. That can be less than expected, as
     * a village can generate right through a camp. Without all chunks loaded the supplies may just come last.
     */
    private static int otherPatches(ServerLevel level, BlockPos pos, long seed) {
        int patches = 0;
        int chunkX = SectionPos.blockToSectionCoord(pos.getX());
        int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
        for (int x = chunkX - CAMP_REACH; x <= chunkX + CAMP_REACH; x++) {
            for (int z = chunkZ - CAMP_REACH; z <= chunkZ + CAMP_REACH; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof BrushableBlockEntityAccessor patch && !blockEntity.getBlockPos().equals(pos)
                            && CAMP_SUPPLIES.equals(patch.lost_expedition$getLootTable()) && patch.lost_expedition$getLootTableSeed() == seed) {
                        patches++;
                    }
                }
            }
        }
        return patches;
    }

    /** Whether {@link #otherPatches} can see the whole camp around {@code pos}. */
    private static boolean wholeCampLoaded(ServerLevel level, BlockPos pos) {
        int chunkX = SectionPos.blockToSectionCoord(pos.getX());
        int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
        for (int x = chunkX - CAMP_REACH; x <= chunkX + CAMP_REACH; x++) {
            for (int z = chunkZ - CAMP_REACH; z <= chunkZ + CAMP_REACH; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A patch was dug up or blown up the rough way. Whatever a camp can't do without moves to the patches that are left. */
    public static void patchBroken(ServerLevel level, BlockPos pos, BrushableBlockEntity patch) {
        if (Expeditions.all(level.getServer()).isEmpty()) {
            return;
        }
        BrushableBlockEntityAccessor data = (BrushableBlockEntityAccessor) patch;
        long seed = data.lost_expedition$getLootTableSeed();
        ItemStack item = patch.getItem();
        TornPage page = TornPage.of(item);
        if (CAMP_SUPPLIES.equals(data.lost_expedition$getLootTable())) {
            site(level, pos, seed).loseUntouchedPatch();
        } else if (page != null) {
            site(level, pos, page.camp().pos().asLong()).loseStartedPatch(Find.page(page.page()));
        } else if (seed != 0 && (item.getItem() instanceof RelicItem || item.is(ModContent.relicScrap))) {
            site(level, pos, seed).loseStartedPatch(Find.RELIC);
        } else {
            return;
        }
        ExpeditionData.of(level.getServer()).setDirty();
    }

    /** The camp a patch belongs to. Its expedition follows from the world seed and the camp's position. */
    public static DigSite site(ServerLevel level, BlockPos pos, long seed) {
        // Patches from another structure or a command may have no seed. Those in the same chunk belong together then.
        BlockPos position = seed != 0 ? BlockPos.of(seed)
                : new BlockPos(SectionPos.blockToSectionCoord(pos.getX()) * 16 + 8, 0, SectionPos.blockToSectionCoord(pos.getZ()) * 16 + 8);
        return ExpeditionData.of(level.getServer()).site(GlobalPos.of(level.dimension(), position), camp -> {
            SortedMap<Identifier, Expedition> expeditions = Expeditions.all(level.getServer());
            RandomSource random = RandomSource.create(level.getSeed()).forkPositional().at(position);
            Identifier expedition = Expeditions.pick(expeditions, random);
            return new DigSite(camp, expedition, random.nextInt(expeditions.get(expedition).stories()));
        });
    }
}

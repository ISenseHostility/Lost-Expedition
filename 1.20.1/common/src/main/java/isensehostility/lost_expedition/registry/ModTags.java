package isensehostility.lost_expedition.registry;

import isensehostility.lost_expedition.LostExpedition;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class ModTags {
    /** Structures with something buried in the dirt paths of their first piece. */
    public static final TagKey<Structure> CAMPS = TagKey.create(Registries.STRUCTURE, LostExpedition.id("camps"));
    /** What else can hide the finds, in a camp that doesn't have enough dirt paths. */
    public static final TagKey<Block> CAMP_GROUND = TagKey.create(Registries.BLOCK, LostExpedition.id("camp_ground"));
    /** Brushing finds that can turn up as a Relic Scrap instead. */
    public static final TagKey<Item> COMMON_FINDS = TagKey.create(Registries.ITEM, LostExpedition.id("common_finds"));
    /** Mobs that fall for the Forged Signet. */
    public static final TagKey<EntityType<?>> FOOLED_BY_SIGNET = TagKey.create(Registries.ENTITY_TYPE, LostExpedition.id("fooled_by_signet"));

    private ModTags() {
    }
}

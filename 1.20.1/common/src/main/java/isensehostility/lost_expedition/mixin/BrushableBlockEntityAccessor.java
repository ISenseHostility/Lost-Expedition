package isensehostility.lost_expedition.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BrushableBlockEntity.class)
public interface BrushableBlockEntityAccessor {
    /** Null once the first brush stroke has decided what's in the block. */
    @Accessor("lootTable")
    ResourceLocation lost_expedition$getLootTable();

    @Accessor("lootTableSeed")
    long lost_expedition$getLootTableSeed();
}

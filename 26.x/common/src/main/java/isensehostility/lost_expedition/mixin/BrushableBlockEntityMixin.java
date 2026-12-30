package isensehostility.lost_expedition.mixin;

import isensehostility.lost_expedition.dig.DigSites;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrushableBlockEntity.class)
public abstract class BrushableBlockEntityMixin extends BlockEntity {
    @Shadow
    private ItemStack item;
    @Shadow
    private ResourceKey<LootTable> lootTable;
    @Shadow
    private long lootTableSeed;
    @Unique
    private ResourceKey<LootTable> lost_expedition$rolling;
    @Unique
    private long lost_expedition$camp;

    private BrushableBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "unpackLootTable", at = @At("HEAD"))
    private void lost_expedition$startUnearthing(ServerLevel level, LivingEntity user, ItemInstance brush, CallbackInfo ci) {
        this.lost_expedition$rolling = this.lootTable;
        if (this.lootTable != null) {
            this.lost_expedition$camp = this.lootTableSeed;
            // The seed is the same for the whole camp, the supplies shouldn't be.
            if (DigSites.CAMP_SUPPLIES.equals(this.lootTable)) {
                this.lootTableSeed ^= this.getBlockPos().asLong();
            }
        }
    }

    // The game picks the find on the first brush stroke, and forgets the loot table right after.
    @Inject(method = "unpackLootTable", at = @At("TAIL"))
    private void lost_expedition$unearth(ServerLevel level, LivingEntity user, ItemInstance brush, CallbackInfo ci) {
        if (this.lost_expedition$rolling != null) {
            this.lootTableSeed = this.lost_expedition$camp;
            this.item = DigSites.unearth(level, this.getBlockPos(), user, this.lost_expedition$rolling, this.lootTableSeed, this.item);
            this.lost_expedition$rolling = null;
        }
    }
}

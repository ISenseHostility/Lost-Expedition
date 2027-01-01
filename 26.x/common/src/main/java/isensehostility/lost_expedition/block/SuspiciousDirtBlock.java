package isensehostility.lost_expedition.block;

import isensehostility.lost_expedition.dig.DigSites;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Brushes like suspicious gravel, but stays put when the ground below it is gone. */
public class SuspiciousDirtBlock extends BrushableBlock {
    public SuspiciousDirtBlock(Properties properties) {
        super(Blocks.DIRT, SoundEvents.BRUSH_GRAVEL, SoundEvents.BRUSH_GRAVEL_COMPLETED, properties);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity patch) {
            patch.checkReset(level);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BrushableBlockEntity patch) {
            DigSites.patchBroken(serverLevel, pos, patch);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Explosions and pistons come here while the patch is still there. After a player broke it, it's gone by now. */
    @Override
    //? if >=26.4 {
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience, Entity breaker) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience, breaker);
    //?} else {
    /*protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
    *///?}
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity patch) {
            DigSites.patchBroken(level, pos, patch);
        }
    }
}

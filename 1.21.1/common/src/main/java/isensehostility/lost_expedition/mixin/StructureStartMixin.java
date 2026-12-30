package isensehostility.lost_expedition.mixin;

import isensehostility.lost_expedition.dig.DigSites;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StructureStart.class)
public abstract class StructureStartMixin {
    @Shadow
    @Final
    private Structure structure;
    @Shadow
    @Final
    private PiecesContainer pieceContainer;

    @Inject(method = "placeInChunk", at = @At("TAIL"))
    private void lost_expedition$buryFinds(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                           RandomSource random, BoundingBox chunkBounds, ChunkPos chunk, CallbackInfo ci) {
        DigSites.buryFinds(level, this.structure, this.pieceContainer, chunkBounds);
    }
}

package friends.monumentfloor.mixin;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = OceanMonumentStructure.class, remap = false)
public abstract class MonumentFloorMixin {
    @Inject(method = "generatePieces", at = @At("RETURN"))
    private static void friends$placeOnFloor(StructurePiecesBuilder pieces, GenerationContext context, CallbackInfo ci) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD) || pieces.isEmpty()) return;
        StructurePiece building = pieces.build().pieces().getFirst();
        BlockPos center = building.getBoundingBox().getCenter();
        int[] heights = new int[5];
        int i = 0;
        for (int x : new int[]{-18, 18}) {
            for (int z : new int[]{-18, 18}) {
                heights[i++] = friends$floor(context, center.getX() + x, center.getZ() + z);
            }
        }
        heights[i] = friends$floor(context, center.getX(), center.getZ());
        Arrays.sort(heights);
        int targetY = Math.min(heights[2], generator.getSeaLevel() - building.getBoundingBox().getYSpan() - 2);
        if (targetY > context.heightAccessor().getMinBuildHeight()) friends$moveTo(building, targetY);
    }

    @Unique
    private static int friends$floor(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState()) - 1;
    }

    // Vanilla rebuilds the internal rooms from the seed on load, using only saved X/Z.
    @Inject(method = "regeneratePiecesAfterLoad", at = @At("RETURN"))
    private static void friends$restoreHeight(ChunkPos pos, long seed, PiecesContainer saved,
            CallbackInfoReturnable<PiecesContainer> cir) {
        PiecesContainer rebuilt = cir.getReturnValue();
        if (!saved.isEmpty() && !rebuilt.isEmpty()) {
            friends$moveTo(rebuilt.pieces().getFirst(), saved.pieces().getFirst().getBoundingBox().minY());
        }
    }

    @Unique
    private static void friends$moveTo(StructurePiece building, int y) {
        int dy = y - building.getBoundingBox().minY();
        if (dy == 0 || !(building instanceof MonumentBuildingAccess access)) return;
        building.move(0, dy, 0);
        for (StructurePiece room : access.friends$rooms()) room.move(0, dy, 0);
    }
}

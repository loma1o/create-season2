package friends.monumentfloor.mixin;

import friends.monumentfloor.CityDepth;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.github.L_Ender.cataclysm.structures.Sunken_City_Structure", remap = false)
public abstract class SunkenCityFloorMixin {
    // Cataclysm 3.33 builds CITY_MID first, with a buried altar hall beneath it.
    // Move the entire rigid assembly only during generation, never on deserialization.
    @Inject(method = "generatePieces", at = @At("RETURN"))
    private static void friends$anchorCity(StructurePiecesBuilder pieces, GenerationContext context, CallbackInfo ci) {
        if (pieces.isEmpty()) return;
        var core = pieces.build().pieces().getFirst().getBoundingBox();
        BlockPos center = core.getCenter();
        int[] samples = new int[5];
        for (int i = 0; i < samples.length; i++) {
            int dx = i == 0 ? 0 : (i % 2 == 0 ? 36 : -36);
            int dz = i == 0 ? 0 : (i < 3 ? 36 : -36);
            samples[i] = context.chunkGenerator().getBaseHeight(center.getX() + dx, center.getZ() + dz,
                Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
        }
        int middle = core.minY();
        var bounds = pieces.getBoundingBox();
        int target = CityDepth.anchor(samples, context.chunkGenerator().getSeaLevel(),
            context.heightAccessor().getMinBuildHeight() + (middle - bounds.minY()) + 4,
            context.heightAccessor().getMaxBuildHeight() - (bounds.maxY() - middle) - 1);
        pieces.offsetPiecesVertically(target - middle);
    }
}

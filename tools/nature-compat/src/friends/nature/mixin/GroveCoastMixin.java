package friends.nature.mixin;

import com.klikli_dev.occultism.common.level.cave.SphericalCaveSubFeature;
import com.klikli_dev.occultism.common.level.multichunk.MultiChunkFeatureConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=SphericalCaveSubFeature.class,remap=false)
abstract class GroveCoastMixin {
    // All participating chunks must decide from the same root, not their origin
    // or an already modified heightmap. No water-level scan or chunk acquisition.
    @Inject(method="place",at=@At("HEAD"),cancellable=true,require=1,allow=1)
    private void friends$buriedGrove(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
            BlockPos root, AABB bounds, MultiChunkFeatureConfig config, CallbackInfoReturnable<Boolean> cir) {
        // MultiChunkFeature invokes this for the same grove from several regions.
        // Query the generator in quart coordinates, even outside this region's cache.
        int x = QuartPos.fromBlock(root.getX());
        int y = QuartPos.fromBlock(generator.getSeaLevel() - 1);
        int z = QuartPos.fromBlock(root.getZ());
        if (level.getUncachedNoiseBiome(x, y, z).is(BiomeTags.IS_OCEAN)
                || level.getUncachedNoiseBiome(x - 4, y, z).is(BiomeTags.IS_OCEAN)
                || level.getUncachedNoiseBiome(x + 4, y, z).is(BiomeTags.IS_OCEAN)
                || level.getUncachedNoiseBiome(x, y, z - 4).is(BiomeTags.IS_OCEAN)
                || level.getUncachedNoiseBiome(x, y, z + 4).is(BiomeTags.IS_OCEAN)) cir.setReturnValue(false);
    }
}

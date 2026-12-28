package friends.nature.mixin;

import friends.nature.KeepHeights;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.slainlight.mimicry.SunkenKeep", remap = false)
abstract class KeepHeightsMixin {
    // Both members of the pair use this exact static helper. Never cache the
    // plan, biome predicate or random choices of either individual structure.
    @Inject(method = "height(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;IILnet/minecraft/world/level/levelgen/Heightmap$Types;)I",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private static void friends$height(Structure.GenerationContext ctx, int x, int z, Heightmap.Types type,
                                        CallbackInfoReturnable<Integer> result) {
        if (KeepHeights.NATIVE || !(ctx.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)) return;
        if (type != Heightmap.Types.OCEAN_FLOOR_WG && type != Heightmap.Types.WORLD_SURFACE_WG) return;
        result.setReturnValue(KeepHeights.get(generator, ctx.randomState(), ctx.heightAccessor(),
                ctx.chunkPos().toLong(), x, z, type));
    }
}

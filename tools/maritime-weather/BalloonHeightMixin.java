package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import friends.maritime.AirRoute;
import me.corvino.aeronauticsdiscovery.worldgen.GeneratedPrefabStructure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Keep loot balloons out of the high terrain of the 1024 preset. No chunk reads in worldgen. */
@Mixin(value = GeneratedPrefabStructure.class, remap = false)
abstract class BalloonHeightMixin {
    @Shadow @Final private ResourceLocation template;

    @ModifyExpressionValue(method = "findGenerationPoint", at = @At(value = "FIELD",
            target = "Lme/corvino/aeronauticsdiscovery/worldgen/GeneratedPrefabStructure;fixedY:I"),
            require = 1, allow = 1)
    private int friends$aboveTerrain(int floor, @Local(argsOnly = true) Structure.GenerationContext ctx) {
        if (!template.getNamespace().equals("aeronauticsdiscovery") || !template.getPath().equals("balloon_loot")) {
            return floor;
        }
        return AirRoute.balloonY(ctx.chunkPos().getMiddleBlockX(), ctx.chunkPos().getMiddleBlockZ(), floor,
                ctx.heightAccessor().getMaxBuildHeight(), (x, z) -> ctx.chunkGenerator().getBaseHeight(x, z,
                        Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState()));
    }
}

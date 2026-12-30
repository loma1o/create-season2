package friends.maritime.mixin;

import friends.maritime.SeaShaderSource;
import java.nio.file.Path;
import net.irisshaders.iris.shaderpack.include.IncludeGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = IncludeGraph.class, remap = false)
abstract class SeaShaderReadMixin {
    @Inject(method = "readFile", at = @At("RETURN"), cancellable = true)
    private static void friends$waterSource(Path path, CallbackInfoReturnable<String> ci) {
        String original = ci.getReturnValue();
        if (original == null) return;
        String variant = friends.maritime.ShaderVariants.patch(path, original);
        if (variant != original) {
            ci.setReturnValue(variant);
        } else if (path.endsWith("shaders/lib/common.glsl")) {
            ci.setReturnValue(SeaShaderSource.patchClouds(ci.getReturnValue()));
        } else if (path.endsWith("shaders/lib/atmospherics/clouds/cloudCoord.glsl")
                || path.endsWith("shaders/lib/atmospherics/clouds/unboundClouds.glsl")
                || path.endsWith("shaders/lib/lighting/cloudShadows.glsl")) {
            ci.setReturnValue(SeaShaderSource.patchWind(ci.getReturnValue()));
        } else if (path.endsWith("shaders/lib/materials/specificMaterials/translucents/water.glsl")) {
            ci.setReturnValue(SeaShaderSource.patchWaterMaterial(ci.getReturnValue()));
        } else if (path.endsWith("shaders/lib/materials/materialMethods/reflections.glsl")) {
            ci.setReturnValue(SeaShaderSource.patchReflections(ci.getReturnValue()));
        } else if (path.endsWith("shaders/program/gbuffers_water.glsl")) {
            ci.setReturnValue(SeaShaderSource.patch(ci.getReturnValue()));
        } else if (path.endsWith("shaders/program/dh_water.glsl")) {
            ci.setReturnValue(SeaShaderSource.patchDistant(ci.getReturnValue()));
        } else if (path.endsWith("shaders/program/gbuffers_terrain.glsl")) {
            ci.setReturnValue(SeaShaderSource.patchTerrain(ci.getReturnValue()));
        }
    }
}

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
        if (path.endsWith("shaders/program/gbuffers_water.glsl")) {
            ci.setReturnValue(SeaShaderSource.patch(ci.getReturnValue()));
        }
    }
}

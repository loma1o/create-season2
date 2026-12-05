package friends.maritime.mixin;

import friends.maritime.ShaderSea;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.uniforms.CommonUniforms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.irisshaders.iris.uniforms.FrameUpdateNotifier;
import net.irisshaders.iris.shaderpack.properties.PackDirectives;

@Pseudo
@Mixin(value = CommonUniforms.class, remap = false)
abstract class SeaUniformsMixin {
    @Inject(method = "generalCommonUniforms", at = @At("TAIL"))
    private static void friends$uniforms(UniformHolder holder, FrameUpdateNotifier frames, PackDirectives pack, CallbackInfo ci) {
        ShaderSea.register(holder);
    }
}

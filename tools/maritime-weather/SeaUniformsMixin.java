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
        holder.uniform1f(net.irisshaders.iris.gl.uniform.UniformUpdateFrequency.PER_FRAME,
            "friendsCloudTime", (net.irisshaders.iris.gl.uniform.FloatSupplier)
                () -> (float)friends.maritime.WeatherClock.cloudSeconds());
        holder.uniform1f(net.irisshaders.iris.gl.uniform.UniformUpdateFrequency.PER_FRAME,
            "friendsCloudAltitude", (net.irisshaders.iris.gl.uniform.FloatSupplier)
                () -> 160.0f + net.antopfr.advancedweather.config.AWClientConfig.get().cloudHeightOffset);
    }

    // AW publishes cover after the sky pass. Iris' shared custom-uniform cache updates
    // earlier, so cover must be sampled by each actual program when terrain is drawn.
    @Inject(method = "addDynamicUniforms", at = @At("TAIL"))
    private static void friends$ground(net.irisshaders.iris.gl.uniform.DynamicUniformHolder holder,
            net.irisshaders.iris.gl.state.FogMode fog, CallbackInfo ci) {
        friends.maritime.IrisGroundCover.register(holder);
    }
}

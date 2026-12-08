package friends.maritime.mixin;

import friends.maritime.ShaderSea;
import net.irisshaders.iris.gl.sampler.SamplerHolder;
import net.irisshaders.iris.gl.texture.TextureAccess;
import net.irisshaders.iris.samplers.IrisSamplers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = IrisSamplers.class, remap = false)
abstract class SeaSamplerMixin {
    @Inject(method = "addNoiseSampler", at = @At("TAIL"))
    private static void friends$sampler(SamplerHolder holder, TextureAccess noise, CallbackInfo ci) {
        if (holder.hasSampler("friendsDistantSnowMap")) {
            holder.addDynamicSampler(friends.maritime.DistantSnow::textureId,"friendsDistantSnowMap");
        }
        if (holder.hasSampler("friendsShoreMap")) {
            holder.addDynamicSampler(ShaderSea::textureId, "friendsShoreMap");
        }
        if (holder.hasSampler("friendsAwRoofMap")) {
            holder.addDynamicSampler(RoofTextureAccessor::friends$texture, "friendsAwRoofMap");
        }
        if (holder.hasSampler("friendsAwPaneMap")) {
            holder.addDynamicSampler(friends.maritime.PaneRoofMap::textureId, "friendsAwPaneMap");
        }
    }
}

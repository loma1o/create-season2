package friends.maritime.mixin;

import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import friends.maritime.CameraFeedPass;
import net.caffeinemc.mods.sodium.client.gl.shader.uniform.GlUniformFloat;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.DefaultShaderInterface;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DefaultShaderInterface.class, remap = false)
abstract class PanelKelpShaderMixin {
    @Unique private GlUniformFloat friends$cutout;
    @Unique private boolean friends$discardPass;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void friends$bindCutout(ShaderBindingContext context, ChunkShaderOptions options, CallbackInfo ci) {
        friends$cutout = context.bindUniformOptional("friendsPanelCutout", GlUniformFloat::new);
        friends$discardPass = options.pass().supportsFragmentDiscard() && !options.pass().isTranslucent();
    }

    @Inject(method = "setupState", at = @At("RETURN"))
    private void friends$setCutout(CallbackInfo ci) {
        if (friends$cutout == null) return;
        // Iris-built meshes do not retain Sodium's per-vertex alpha cutoff.
        // Restore the cutout mask for every sprite in secondary camera views only.
        // Upload on every bind so nested views/reloads cannot leave stale atlas bounds/state.
        boolean enabled = friends$discardPass && CameraFeedPass.active()
            && VeilLevelPerspectiveRenderer.isRenderingPerspective();
        friends$cutout.setFloat(enabled ? 0.1f : 0f);
    }
}

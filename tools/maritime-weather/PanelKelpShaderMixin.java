package friends.maritime.mixin;

import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import friends.maritime.CameraFeedPass;
import net.caffeinemc.mods.sodium.client.gl.shader.uniform.GlUniformFloat4v;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.DefaultShaderInterface;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DefaultShaderInterface.class, remap = false)
abstract class PanelKelpShaderMixin {
    @Unique private static final ResourceLocation friends$tip = ResourceLocation.withDefaultNamespace("block/kelp");
    @Unique private static final ResourceLocation friends$stem = ResourceLocation.withDefaultNamespace("block/kelp_plant");
    @Unique private static final float[] friends$disabled = {1, 1, 0, 0};
    @Unique private GlUniformFloat4v friends$tipBounds;
    @Unique private GlUniformFloat4v friends$stemBounds;
    @Unique private boolean friends$enabled;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void friends$bindKelp(ShaderBindingContext context, ChunkShaderOptions options, CallbackInfo ci) {
        friends$tipBounds = context.bindUniformOptional("friendsPanelKelpTip", GlUniformFloat4v::new);
        friends$stemBounds = context.bindUniformOptional("friendsPanelKelpStem", GlUniformFloat4v::new);
    }

    @Inject(method = "setupState", at = @At("RETURN"))
    private void friends$setKelp(CallbackInfo ci) {
        if (friends$tipBounds == null || friends$stemBounds == null) return;
        boolean enabled = CameraFeedPass.active() && VeilLevelPerspectiveRenderer.isRenderingPerspective();
        if (enabled == friends$enabled) return;
        friends$enabled = enabled;
        friends$tipBounds.set(enabled ? friends$bounds(friends$tip) : friends$disabled);
        friends$stemBounds.set(enabled ? friends$bounds(friends$stem) : friends$disabled);
    }

    @Unique private static float[] friends$bounds(ResourceLocation id) {
        var sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(id);
        return new float[]{sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1()};
    }
}

package friends.maritime.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import friends.maritime.ShaderVariants;
import net.conczin.mca.client.render.VillagerLikeEntityMCARenderer;
import net.conczin.mca.client.render.layer.ClothingLayer;
import net.conczin.mca.client.render.layer.FaceLayer;
import net.conczin.mca.client.render.layer.HairLayer;
import net.conczin.mca.client.render.layer.VillagerLayer;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.irisshaders.iris.shadows.ShadowRenderingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** MCA overlays duplicate the body mesh in the shadow map. Retain the animated
 * body, armour, equipment, attachments and every layer in the normal pass. */
@Pseudo
@Mixin(value = VillagerLayer.class, remap = false)
abstract class VillagerShadowMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void friends$shadowSilhouette(PoseStack pose, MultiBufferSource buffers, int light,
            LivingEntity entity, float limb, float stride, float partialTick, float age, float yaw,
            float pitch, CallbackInfo ci) {
        if (!ShadowRenderingState.areShadowsCurrentlyBeingRendered()
                || entity.getClass() != VillagerEntityMCA.class || entity.isInvisible()
                || !ShaderVariants.supportedPack()) return;
        Class<?> layer = getClass();
        if (layer != FaceLayer.class && layer != ClothingLayer.class && layer != HairLayer.class) return;
        Object renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        if (renderer instanceof VillagerLikeEntityMCARenderer<?> human
                && !human.bodyTexture().getPath().equals("skins/empty.png")) ci.cancel();
    }
}

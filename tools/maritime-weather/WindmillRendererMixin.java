package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;
import com.simibubi.create.content.contraptions.render.ContraptionEntityRenderer;
import dev.ryanhcode.sable.Sable;
import friends.maritime.ShaderVariants;
import friends.maritime.WindmillDetail;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ContraptionEntityRenderer.class, remap = false)
abstract class WindmillRendererMixin {
    @ModifyExpressionValue(method = "render(Lcom/simibubi/create/content/contraptions/AbstractContraptionEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/contraptions/render/ContraptionEntityRenderer;getBuffer(Lcom/simibubi/create/content/contraptions/Contraption;Lcom/simibubi/create/foundation/virtualWorld/VirtualRenderWorld;Lnet/minecraft/client/renderer/RenderType;)Lnet/createmod/catnip/render/SuperByteBuffer;"),
        require = 1, allow = 1)
    private SuperByteBuffer friends$windmill(SuperByteBuffer full, AbstractContraptionEntity entity) {
        if (full.isEmpty() || !(full instanceof WindmillDetail detail)
                || entity.getClass() != ControlledContraptionEntity.class
                || !(entity.getContraption() instanceof BearingContraption bearing)
                || bearing.getClass() != BearingContraption.class || bearing.getSailBlocks() < 8) return full;
        var mc = Minecraft.getInstance();
        if (mc.level != entity.level() || mc.player == null || mc.player.isScoping()
                || entity.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) < 80 * 80
                || Sable.HELPER.getContaining(entity) != null || !ShaderVariants.supportedPack()) return full;
        return detail.friends$distantSails(bearing);
    }
}

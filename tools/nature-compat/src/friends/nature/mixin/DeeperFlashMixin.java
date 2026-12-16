package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.teamabnormals.caverns_and_chasms.client.renderer.entity.layers.DeeperGlowLayer;
@Mixin(value=DeeperGlowLayer.class,remap=false)
abstract class DeeperFlashMixin {
 @Inject(method="render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/teamabnormals/caverns_and_chasms/common/entity/monster/creeper/Deeper;FFFFFF)V",at=@At("HEAD"),cancellable=true)
 private void friends$single(CallbackInfo ci){ci.cancel();}
}

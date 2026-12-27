package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import friends.nature.DistantBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Only the non-shader composition pass. The terrain clip stays small so that
// flying across the loading frontier still shows distant terrain in the gaps.
@Pseudo
@Mixin(targets="com.seibel.distanthorizons.common.render.openGl.postProcessing.fade.GlDhVanillaFadeShader_neoforge", remap=false)
abstract class HorizonFadeMixin {
    @ModifyExpressionValue(method="onApplyUniforms", require=1, allow=1,
        at=@At(value="INVOKE", target="Lcom/seibel/distanthorizons/core/util/RenderUtil;getNearClipPlaneInBlocks()F"))
    private float friends$fadeAtVanillaEdge(float clip) {
        return DistantBudget.vanillaFadeClip(clip);
    }
}

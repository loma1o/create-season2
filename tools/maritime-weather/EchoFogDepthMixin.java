package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.rassvet.create_echo_radars.client.IrisNativeWaterFog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.rassvet.create_echo_radars.client.SonarGlassOverlay", remap = false)
abstract class EchoFogDepthMixin {
    @ModifyExpressionValue(
            method = {"onRenderLevel", "captureSodiumOpaqueDepth", "captureSodiumWorldCutoutDepth"},
            at = @At(value = "INVOKE", target = "Lorg/rassvet/create_echo_radars/client/DeepSeasFogState;shouldRender()Z"),
            require = 4, allow = 4)
    private static boolean friends$skipFallbackDepth(boolean fog) {
        return fog && !IrisNativeWaterFog.appliedThisFrame();
    }
}

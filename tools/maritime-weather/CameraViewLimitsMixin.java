package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.tonicarter.cameramonitoring.blockentity.SecurityCameraBlockEntity;
import net.tonicarter.cameramonitoring.network.CMNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value = CMNetwork.class, remap = false)
abstract class CameraViewLimitsMixin {
    @ModifyExpressionValue(method = "sendViewStart", at = @At(value = "INVOKE",
            target = "Lnet/tonicarter/cameramonitoring/camera/CameraType;minPitch()F"))
    private static float friends$minPitch(float original, @Local(argsOnly = true) SecurityCameraBlockEntity camera) {
        return camera.orientation().clampPitch(-90);
    }

    @ModifyExpressionValue(method = "sendViewStart", at = @At(value = "INVOKE",
            target = "Lnet/tonicarter/cameramonitoring/camera/CameraType;maxPitch()F"))
    private static float friends$maxPitch(float original, @Local(argsOnly = true) SecurityCameraBlockEntity camera) {
        return camera.orientation().clampPitch(90);
    }
}

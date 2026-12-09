package friends.maritime.mixin;

import friends.maritime.CameraMount;
import net.tonicarter.cameramonitoring.blockentity.SecurityCameraBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = SecurityCameraBlockEntity.class, remap = false)
abstract class CameraMountMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void friends$bindMount(CallbackInfo ci) {
        var camera = (SecurityCameraBlockEntity)(Object)this;
        ((CameraMount)(Object)camera.orientation()).friends$bindMount(camera);
    }
}

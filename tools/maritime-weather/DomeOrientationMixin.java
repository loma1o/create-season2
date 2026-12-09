package friends.maritime.mixin;

import friends.maritime.CameraMount;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.tonicarter.cameramonitoring.block.SecurityCameraBlock;
import net.tonicarter.cameramonitoring.blockentity.SecurityCameraBlockEntity;
import net.tonicarter.cameramonitoring.camera.CameraOrientation;
import net.tonicarter.cameramonitoring.camera.CameraType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = CameraOrientation.class, remap = false)
abstract class DomeOrientationMixin implements CameraMount {
    @Unique private SecurityCameraBlockEntity friends$camera;
    @Shadow private float pitch, prevPitch, targetPitch, homePitch;

    public void friends$bindMount(SecurityCameraBlockEntity camera) {
        friends$camera = camera;
    }

    @Unique private boolean friends$isTopDome() {
        if (friends$camera == null || friends$camera.cameraType() != CameraType.DOME) return false;
        var state = friends$camera.getBlockState();
        return state.hasProperty(SecurityCameraBlock.FACING) && state.getValue(SecurityCameraBlock.FACING) == Direction.UP;
    }

    @Inject(method = "clampPitch", at = @At("HEAD"), cancellable = true)
    private void friends$topLimits(float requested, CallbackInfoReturnable<Float> ci) {
        if (friends$isTopDome()) ci.setReturnValue(Mth.clamp(requested, -CameraType.DOME.maxPitch(), -CameraType.DOME.minPitch()));
    }

    @Unique private static float friends$restorePitch(float saved) {
        float limit = -CameraType.DOME.minPitch();
        return Mth.clamp(saved > limit ? -saved : saved, -CameraType.DOME.maxPitch(), limit);
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void friends$restoreTopMount(CompoundTag tag, CallbackInfo ci) {
        if (!friends$isTopDome()) return;
        pitch = friends$restorePitch(pitch);
        prevPitch = pitch;
        homePitch = friends$restorePitch(homePitch);
        targetPitch = friends$restorePitch(targetPitch);
    }
}

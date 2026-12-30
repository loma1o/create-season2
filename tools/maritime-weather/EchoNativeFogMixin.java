package friends.maritime.mixin;

import friends.maritime.EchoFogFrameState;
import net.irisshaders.iris.Iris;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.rassvet.create_echo_radars.client.IrisNativeWaterFog", remap = false)
abstract class EchoNativeFogMixin {
    @Shadow private static boolean applied;
    @Shadow private static AABB bounds;
    @Unique private static final EchoFogFrameState friends$frame = new EchoFogFrameState();

    @Inject(method = "prepare", at = @At("HEAD"), require = 1)
    private static void friends$rememberNative(Matrix4f projection, Matrix4f view, Vec3 camera, CallbackInfo ci) {
        friends$frame.begin(Iris.getPipelineManager().getPipelineNullable(), Minecraft.getInstance().level, applied);
    }

    @Inject(method = "appliedThisFrame", at = @At("RETURN"), cancellable = true, require = 1)
    private static void friends$nativeAvailable(CallbackInfoReturnable<Boolean> ci) {
        ci.setReturnValue(friends$frame.available(Iris.getPipelineManager().getPipelineNullable(),
                Minecraft.getInstance().level, ci.getReturnValueZ(), bounds != null));
    }
}

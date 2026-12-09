package friends.maritime.mixin;

import org.spongepowered.asm.mixin.injection.At;
import net.irisshaders.iris.api.v0.IrisApi;
import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import friends.maritime.CameraFeedPass;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer", remap = false)
abstract class VistaCameraPassMixin {
    @ModifyReturnValue(method = "calculateRenderDistance",
            at = @At("RETURN"))
    private static Integer friends$televisionDistance(Integer configured) {
        return configured == 64 ? 256 : configured;
    }

    // Vista emits a second global AFTER_LEVEL event inside a TV draw. Shader and
    // weather listeners should receive the outer world's frame completion once.
    @WrapWithCondition(method = "renderLevel",
            at = @At(value = "INVOKE",
            target = "Lnet/mehvahdjukaar/vista/client/VistaClientPlatStuff;dispatchRenderStageAfterLevel(Lnet/minecraft/client/Minecraft;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"))
    private static boolean friends$dispatchFeedEffects(Minecraft client, PoseStack pose,
            Camera camera, Matrix4f modelView, Matrix4f projection) {
        return !IrisApi.getInstance().isShaderPackInUse();
    }

    @WrapMethod(method = "renderLevel")
    private static void friends$cameraPass(Minecraft client, RenderTarget target, Camera camera,
            float partialTick, Matrix4f projection, Operation<Void> original) {
        CameraFeedPass.run(() -> original.call(client, target, camera, partialTick, projection));
    }
}

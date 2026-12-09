package friends.maritime.mixin;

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
    @WrapMethod(method = "renderLevel")
    private static void friends$cameraPass(Minecraft client, RenderTarget target, Camera camera,
            float partialTick, Matrix4f projection, Operation<Void> original) {
        CameraFeedPass.run(() -> original.call(client, target, camera, partialTick, projection));
    }
}

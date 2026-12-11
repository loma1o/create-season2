package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import friends.maritime.CameraFeedPass;
import friends.maritime.PanelFog;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=VeilLevelPerspectiveRenderer.class,remap=false)
abstract class PanelFogPassMixin {
    @WrapOperation(method="render(Lfoundry/veil/api/client/render/framebuffer/AdvancedFbo;Lnet/minecraft/world/entity/Entity;Lorg/joml/Matrix4fc;Lorg/joml/Matrix4fc;Lorg/joml/Vector3dc;Lorg/joml/Quaternionfc;FLnet/minecraft/client/DeltaTracker;Z)Lfoundry/veil/api/client/render/framebuffer/AdvancedFbo;",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"))
    private static void friends$cameraFog(LevelRenderer renderer, DeltaTracker timer, boolean outline, Camera camera,
            GameRenderer game, LightTexture light, Matrix4f view, Matrix4f projection, Operation<Void> original) {
        if (!CameraFeedPass.active()) { original.call(renderer,timer,outline,camera,game,light,view,projection); return; }
        PanelFog.run(camera,timer,()->original.call(renderer,timer,outline,camera,game,light,view,projection));
    }
}

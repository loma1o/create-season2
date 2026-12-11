package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import friends.maritime.CameraFeedPass;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=LevelRenderer.class,remap=false)
abstract class PanelSkyMixin {
    private static boolean friends$panelSky() {
        return CameraFeedPass.active()&&VeilLevelPerspectiveRenderer.isRenderingPerspective();
    }
    @WrapOperation(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;getHorizonHeight(Lnet/minecraft/world/level/LevelHeightAccessor;)D"))
    private double friends$noBlackVoid(ClientLevel.ClientLevelData data,LevelHeightAccessor level,Operation<Double> original) {
        // A vanilla black lower sky disc overwrites the feed's fog background.
        return friends$panelSky()?Double.NEGATIVE_INFINITY:original.call(data,level);
    }
    @WrapOperation(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getSkyColor(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 friends$lensSky(ClientLevel level,Vec3 position,float partial,Operation<Vec3> original,
            @Local(argsOnly=true) Camera camera) {
        return original.call(level,friends$panelSky()?camera.getPosition():position,partial);
    }
}

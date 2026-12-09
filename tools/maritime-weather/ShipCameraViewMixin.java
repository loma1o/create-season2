package friends.maritime.mixin;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.tonicarter.cameramonitoring.client.CMClientEvents;
import net.tonicarter.cameramonitoring.client.ClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = CMClientEvents.class, remap = false)
abstract class ShipCameraViewMixin {
    @Inject(method = "onComputeCameraAngles", at = @At("TAIL"))
    private static void friends$worldAngles(ComputeCameraAngles event, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        var session = ClientState.session();
        if (session == null || client.level == null || event.getCamera() != client.gameRenderer.getMainCamera()) return;
        var location = session.snapshot().pos();
        if (!location.dimension().equals(client.level.dimension())) return;
        var sub = SableCompanion.INSTANCE.getContaining(client.level, location.pos());
        if (!(sub instanceof ClientSubLevel ship)) return;
        Vec3 look = ship.renderPose().transformNormal(Vec3.directionFromRotation(event.getPitch(), event.getYaw()));
        double horizontal = Math.hypot(look.x, look.z);
        if (horizontal > 1e-7) event.setYaw((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
        event.setPitch((float) Math.toDegrees(Math.atan2(-look.y, horizontal)));
    }
}

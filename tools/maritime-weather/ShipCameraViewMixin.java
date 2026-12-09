package friends.maritime.mixin;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import friends.maritime.ShipCameraAngles;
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
        var angles = ShipCameraAngles.world(ship.renderPose().orientation(), event.getYaw(), event.getPitch(), event.getRoll());
        event.setYaw((float) angles.x);
        event.setPitch((float) angles.y);
        event.setRoll((float) angles.z);
    }
}

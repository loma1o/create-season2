package friends.maritime.mixin;

import friends.maritime.SnowShelter;
import net.antopfr.advancedweather.weather.effect.types.blizzard_particles.BlizzardOverlay;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlizzardOverlay.class, remap = false)
abstract class BlizzardOverlayShelterMixin {
    @Shadow private static void disablePipeline() { throw new AssertionError(); }

    @Inject(method = "onClientTick", at = @At("HEAD"), cancellable = true)
    private static void friends$shelterCamera(ClientTickEvent.Post event, CallbackInfo callback) {
        var client = Minecraft.getInstance();
        var camera = client.gameRenderer.getMainCamera();
        if (client.level != null && camera.isInitialized() && SnowShelter.covered(client.level, camera.getPosition())) {
            disablePipeline();
            callback.cancel();
        }
    }
}

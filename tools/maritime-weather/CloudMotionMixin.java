package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import friends.maritime.WeatherClock;
import net.antopfr.advancedweather.client.cloud.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CloudRenderer.class, remap = false)
abstract class CloudMotionMixin {
    @ModifyExpressionValue(method = "onRenderLevel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;getGameTime()J"))
    private static long friends$morph(long original) { return (long)Math.floor(WeatherClock.seconds() * 20); }

    @ModifyExpressionValue(method = "onRenderLevel", at = @At(value = "INVOKE",
        target = "Lnet/antopfr/advancedweather/client/cloud/CloudState;driftX(F)D"))
    private static double friends$x(double original) { return WeatherClock.driftX(); }

    @ModifyExpressionValue(method = "onRenderLevel", at = @At(value = "INVOKE",
        target = "Lnet/antopfr/advancedweather/client/cloud/CloudState;driftZ(F)D"))
    private static double friends$z(double original) { return WeatherClock.driftZ(); }
}

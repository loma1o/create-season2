package friends.maritime.mixin;

import friends.maritime.ShaderSea;
import net.antopfr.advancedweather.client.wind.ClientWind;
import net.antopfr.advancedweather.weather.wind.WindScale;
import net.antopfr.advancedweather.weather.wind.WindField;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameRenderer.class, remap = false)
abstract class SeaRenderMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void friends$weatherFrame(DeltaTracker tracker, boolean renderLevel, CallbackInfo ci) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        var level = mc.level;
        float partial = tracker.getGameTimeDeltaPartialTick(false);
        // Match WindState.advance before tickClient adds its positional correction.
        var wind = level == null ? net.minecraft.world.phys.Vec3.ZERO : ClientWind.direction();
        float kmh = WindScale.intensityToKmh(WindField.clientState().intensity());
        double speed = 20 * WindScale.kmhToBlocksPerTick(6.0f + kmh * 0.45f);
        friends.maritime.WeatherClock.frame(level, System.nanoTime(), mc.isPaused(),
            level == null ? 0 : (level.getGameTime() + (double)partial) * 0.05,
            level == null ? 0 : net.antopfr.advancedweather.client.cloud.CloudState.driftX(partial),
            level == null ? 0 : net.antopfr.advancedweather.client.cloud.CloudState.driftZ(partial),
            wind.x * speed, wind.z * speed);
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V", shift = At.Shift.AFTER))
    private void friends$sampleSea(DeltaTracker tracker, CallbackInfo ci) {
        if (ModList.get().isLoaded("iris")) ShaderSea.update(tracker);
    }
}

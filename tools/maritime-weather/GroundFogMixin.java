package friends.maritime.mixin;

import net.antopfr.advancedweather.client.state.ClientWeatherState;
import net.antopfr.advancedweather.weather.effect.types.ground_fog.GroundFogParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GroundFogParticle.class, remap = false)
abstract class GroundFogMixin extends TextureSheetParticle {
    @Unique private int friends$lightAge = -1;
    @Unique private int friends$light;

    protected GroundFogMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    // Advanced Weather 0.1.4 looks up the biome here, then discards it. Keep
    // the same interpolated tint at creation and on every tick.
    @Inject(method = "updateParticleColor", at = @At("HEAD"), cancellable = true, require = 1)
    private void friends$fogTint(CallbackInfo ci) {
        int rgb = ClientWeatherState.fogColorLerp.getCurrentColor();
        setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        ci.cancel();
    }

    // The pinned implementation only samples the current block and ignores
    // partialTick. Keep its brightness floor, refresh as soon as the particle moves.
    @Redirect(method = "render", require = 1, allow = 1, at = @At(value = "INVOKE",
        target = "Lnet/antopfr/advancedweather/weather/effect/types/ground_fog/GroundFogParticle;getLightColor(F)I"))
    private int friends$fogLight(GroundFogParticle particle, float partialTick) {
        if (friends$lightAge != age) {
            friends$light = particle.getLightColor(partialTick);
            friends$lightAge = age;
        }
        return friends$light;
    }
}

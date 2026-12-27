package friends.maritime.mixin;

import dev.ashok.sablewaves.ocean.GerstnerWave;
import dev.ashok.sablewaves.ocean.OceanConditions;
import friends.maritime.HullWaveResponse;
import friends.maritime.BiomeWaveResponse;
import friends.maritime.BiomeWaves;
import friends.maritime.LocalSea;
import friends.maritime.Wind;
import friends.maritime.WeatherSwell;
import dev.ashok.sablewaves.WavesConfig;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = OceanConditions.class, remap = false)
abstract class StormSwellMixin implements HullWaveResponse, BiomeWaveResponse {
    @Unique private double friends$biomeGain=1.0;
    @Override public double friends$biomeWaveGain(){return friends$biomeGain;}
    @Override public void friends$biomeWaveGain(double gain){friends$biomeGain=gain;}
    @Unique private double friends$gain = 1.0;

    @Override public double friends$hullGain() { return friends$gain; }

    @Shadow public abstract GerstnerWave[] components();
    @Shadow public abstract WavesConfig config();
    @Shadow public abstract double fetchFactor();
    @Shadow private double windAngle;
    @Unique private double friends$rainLimit = 1.0;
    @Unique private double friends$ratio;
    @Unique private double friends$lastTime = Double.NaN;
    @Unique private double friends$storm;

    // Apply the native packet once, after the weather model, where it also
    // reaches the non-storm spectrum. Never mutate the shared server config.
    @Redirect(method = "updateAt", at = @At(value = "FIELD",
        target = "Ldev/ashok/sablewaves/WavesConfig;waveGroups:Z"), require = 1, allow = 1)
    private boolean friends$nativeGroups(WavesConfig cfg, Level level, double seconds) {
        return cfg.waveGroups && !Wind.active(level);
    }

    @Inject(method = "updateAt", at = @At("RETURN"))
    private void friends$stormSwell(Level level, double time, CallbackInfo ci) {
        if (!Wind.active(level)) return;
        var weather = LocalSea.currentWeather(level);
        double ratio = WeatherSwell.ratio(weather);
        double rainLimit = HullWaveResponse.rainLimit(weather);
        double target = ratio == 1.0 ? 1.0 : 0.0;
        if (Double.isNaN(friends$lastTime) || time < friends$lastTime - 1.0) {
            friends$storm = target;
            friends$ratio = ratio;
            friends$rainLimit = rainLimit;
        } else {
            double elapsed = Math.max(0, time - friends$lastTime);
            double blend = -Math.expm1(-elapsed / 12.0);
            friends$storm += (target - friends$storm) * blend;
            friends$ratio += (ratio - friends$ratio) * blend;
            friends$rainLimit += (rainLimit - friends$rainLimit) * blend;
        }
        friends$lastTime = time;
        friends$gain = Math.min(HullWaveResponse.gain(friends$ratio), friends$rainLimit);
        var cfg = config();
        double group = cfg.waveGroups ? WeatherSwell.group(time, cfg.waveGroupDepth) : 1.0;
        double scale = friends$biomeGain * BiomeWaves.STRENGTH;
        double windX = Math.cos(windAngle), windZ = Math.sin(windAngle);
        double peak = 0.75 * Math.min(2.0 * cfg.maxWaveAmplitude, 5.6 * cfg.waveIntensity / 1.2);
        for (GerstnerWave wave : components()) {
            if (wave.k >= (2.0 * Math.PI / 3.0)) {
                // Sable Waves 3 resolves sub-three-block capillaries from wind
                // and mesh detail. They don't carry the long swell of a storm.
                wave.amplitude *= scale;
                continue;
            }
            double alignment = Math.max(0, wave.dirX * windX + wave.dirZ * windZ);
            double reference = peak * wave.relAmplitude * (0.3 + 0.7 * alignment);
            double base = WeatherSwell.amplitude(wave.amplitude, reference, wave.k, friends$ratio,
                    friends$storm, cfg.fetchEnabled ? fetchFactor() : 1.0, wave.k > 0.4);
            wave.amplitude = scale * Math.min(base * group, 0.59 / wave.k);
        }
    }
}

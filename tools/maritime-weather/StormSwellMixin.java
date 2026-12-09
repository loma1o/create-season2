package friends.maritime.mixin;

import dev.ashok.sablewaves.ocean.GerstnerWave;
import dev.ashok.sablewaves.ocean.OceanConditions;
import friends.maritime.LocalSea;
import friends.maritime.Wind;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = OceanConditions.class, remap = false)
abstract class StormSwellMixin {
    @Shadow public abstract GerstnerWave[] components();
    @Unique private double friends$lastTime = Double.NaN;
    @Unique private double friends$storm;

    @Inject(method = "updateAt", at = @At("RETURN"))
    private void friends$stormSwell(Level level, double time, CallbackInfo ci) {
        if (!Wind.active(level)) return;
        double target = LocalSea.thunderstorm(level) ? 1.0 : 0.0;
        if (Double.isNaN(friends$lastTime) || time < friends$lastTime - 1.0) {
            friends$storm = target;
        } else {
            double elapsed = Math.max(0, time - friends$lastTime);
            friends$storm += (target - friends$storm) * -Math.expm1(-elapsed / 12.0);
        }
        friends$lastTime = time;
        // The upstream method freshly calculates all components before this hook.
        for (GerstnerWave wave : components()) {
            wave.amplitude = Math.min(wave.amplitude * (1.0 + 1.05 * friends$storm),
                                      (0.35 + 0.20 * friends$storm) / wave.k);
        }
    }
}

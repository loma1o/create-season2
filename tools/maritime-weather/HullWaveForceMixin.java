package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ashok.sablewaves.ocean.OceanConditions;
import dev.ashok.sablewaves.physics.WaveForceEngine;
import friends.maritime.HullWaveResponse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WaveForceEngine.class, remap = false)
abstract class HullWaveForceMixin {
    // Scale both lift passes, including the normalization budget, plus orbital drag.
    // The velocity-dependent damping term is separate and keeps its original strength.
    @ModifyExpressionValue(method = "applyWaveForces", at = {
        @At(value = "INVOKE", target = "Ldev/ashok/sablewaves/physics/WaveForceEngine;columnDelta(DDDD)D"),
        @At(value = "FIELD", target = "Ldev/ashok/sablewaves/WavesConfig;maxAccelerationG:D"),
        @At(value = "FIELD", target = "Ldev/ashok/sablewaves/WavesConfig;waveDragMultiplier:D")
    }, require = 4, allow = 4)
    private double friends$calmHull(double value, @Local(argsOnly = true) OceanConditions ocean) {
        return value * ((HullWaveResponse)(Object)ocean).friends$hullGain();
    }
}

package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ashok.sablewaves.ocean.OceanConditions;
import dev.ashok.sablewaves.physics.WaveForceEngine;
import friends.maritime.BiomeWaveResponse;
import friends.maritime.BiomeWaves;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The spectrum already scales lift and orbital flow. Scale only its force ceiling here,
 * so saturation cannot restore the ocean-strength maximum; do not scale lift twice. */
@Mixin(value=WaveForceEngine.class,remap=false,priority=900)
abstract class BiomeWaveForceCapMixin {
    // Preserve the old depth/breaking coefficient; otherwise smaller spectrum amplitudes
    // increase shoalFactor and can cancel the requested one-third reduction in shallow water.
    @ModifyExpressionValue(method="apply",at=@At(value="INVOKE",target="Ldev/ashok/sablewaves/ocean/OceanConditions;totalAmplitude()D"),require=1)
    private double friends$unscaledShoalBudget(double value,@Local(argsOnly=true)OceanConditions ocean){
        return value/(((BiomeWaveResponse)(Object)ocean).friends$biomeWaveGain()*BiomeWaves.STRENGTH);
    }

    @ModifyExpressionValue(method="applyWaveForces",at=@At(value="FIELD",target="Ldev/ashok/sablewaves/WavesConfig;maxAccelerationG:D"),require=1)
    private double friends$inlandForceCeiling(double value,@Local(argsOnly=true)OceanConditions ocean){
        return value*((BiomeWaveResponse)(Object)ocean).friends$biomeWaveGain()*BiomeWaves.STRENGTH;
    }
}

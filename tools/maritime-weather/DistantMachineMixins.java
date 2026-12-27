package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.sonicether.soundphysics.config.SoundPhysicsConfig;
import com.sonicether.soundphysics.longrange.LongRangeFarFieldResult;
import com.sonicether.soundphysics.thruster.CreatePropulsionThrusterSnapshot;
import friends.maritime.RangeFade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Keep the native Doppler, cabin filters, RPM/thrust range and propagation.
// Taper direct amplitudes before the source is retired. Train body and Create
// Horns already have zero-ended curves, configured in their respective files.
@Pseudo
@Mixin(targets="com.sonicether.soundphysics.propeller.PropellerFarFieldEffect", remap=false)
abstract class PropellerFadeMixin {
    @ModifyReturnValue(method="gameplayGain", at=@At("RETURN"))
    private static double friends$fade(double gain, double distance, double range, SoundPhysicsConfig config) {
        return gain * RangeFade.gain(distance, range);
    }
}

@Pseudo
@Mixin(targets="com.sonicether.soundphysics.thruster.CreatePropulsionThrusterFarField", remap=false)
abstract class ThrusterFadeMixin {
    @ModifyReturnValue(method="evaluate", at=@At("RETURN"))
    private static LongRangeFarFieldResult friends$fade(LongRangeFarFieldResult result, double distance,
            double range, CreatePropulsionThrusterSnapshot.Style style) {
        if (style == null || range <= 0 || !Double.isFinite(range) || !Double.isFinite(distance)) return result;
        double fade = RangeFade.gain(distance, range);
        if (fade == 1) return result;
        return new LongRangeFarFieldResult(result.cutoffMultiplier(), (float)(result.gainMultiplier() * fade),
                result.airAbsorptionBonus(), result.reflectionWork());
    }
}

@Pseudo
@Mixin(targets="com.sonicether.soundphysics.longrange.whistle.TrainWhistleMath", remap=false)
abstract class TrainWhistleFadeMixin {
    @ModifyReturnValue(method="directGain", at=@At("RETURN"))
    private static double friends$fade(double gain, double distance, boolean low) {
        return gain * RangeFade.gain(distance, RangeFade.LIMIT);
    }
}

@Pseudo
@Mixin(targets="com.sonicether.soundphysics.longrange.StationaryWhistleMath", remap=false)
abstract class StationaryWhistleFadeMixin {
    @ModifyReturnValue(method="directAmplitude", at=@At("RETURN"))
    private static double friends$fade(double gain, double distance) {
        return gain * RangeFade.gain(distance, RangeFade.LIMIT);
    }
}

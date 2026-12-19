package friends.maritime.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** BnT collects contact paths for cosmetic dust and sparks only inside this distance. */
@Pseudo
@Mixin(targets = "dev.qwxon.bitsntracks.client.BntWheelEffects", remap = false)
abstract class TrackParticleDistanceMixin {
    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 2304.0), require = 1, allow = 1)
    private static double friends$particleRange(double original) { return 32.0 * 32.0; }
}

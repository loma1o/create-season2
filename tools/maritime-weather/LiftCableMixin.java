package friends.maritime.mixin;

import com.blorbee.liftlines.content.cable.CableStrength;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Change only extra sag under load. Keep the manufacturer's span, snap and stress rules. */
@Mixin(value = CableStrength.class, remap = false)
abstract class LiftCableMixin {
    @ModifyConstant(method = "<clinit>", constant = @Constant(doubleValue = 0.45), require = 1, allow = 1)
    private static double friends$reinforcedSag(double original) {
        return 0.24;
    }

    @ModifyConstant(method = "<clinit>", constant = @Constant(doubleValue = 8.0), require = 1, allow = 1)
    private static double friends$longSpanSag(double original) {
        return 1.20;
    }
}

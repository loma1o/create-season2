package friends.maritime.mixin;

import com.blorbee.liftlines.content.cable_grip.CableGripBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Limit roll and pitch at the joint. Yaw still follows both turns and direction changes. */
@Mixin(value = CableGripBlockEntity.class, remap = false)
abstract class LiftGripMixin {
    @ModifyConstant(method = "<clinit>", constant = @Constant(doubleValue = 25.0), require = 1, allow = 1)
    private static double friends$pendulumLimit(double degrees) {
        // With one narrow block below the grip a centred 3x3 roof clears the rollers
        // also when both axes reach their limits. Solid supports must stay above the line.
        return 12.0;
    }
}

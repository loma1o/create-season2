package friends.maritime.mixin;
import friends.maritime.Wind;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.maxenonyme.highseas.sail.SailWindSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SailWindSystem.class, remap = false)
abstract class SailCalmMixin {
    @WrapOperation(method = "pull", at = @At(value = "INVOKE",
        target = "Lcom/maxenonyme/highseas/sail/SailForce;windFactor(Lnet/minecraft/world/phys/Vec3;)D"))
    private static double stopInCalm(Vec3 wind, Operation<Double> original, @Local(argsOnly = true) ServerLevel level) {
        double factor = original.call(wind);
        // High Seas normally grants half of its wind factor even in a dead calm.
        return Wind.active(level) ? factor * Math.min(1.0, wind.length() * 4.0) : factor;
    }
}

package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import com.maxenonyme.createsubmarine.submarine.client.SubmarineFogHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SubmarineFogHandler.class, remap = false)
abstract class DryPocketFogMixin {
    @Inject(method = "computeShouldFog", at = @At("HEAD"), cancellable = true)
    private static void friends$dryEyes(Level level, Vec3 eyes, CallbackInfoReturnable<Boolean> result) {
        if (CompartmentTracker.isInSealedExact(level, eyes)) result.setReturnValue(false);
    }
}

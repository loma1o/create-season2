package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import com.maxenonyme.createsubmarine.submarine.client.SubmarineFogHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SubmarineFogHandler.class, remap = false)
abstract class DryPocketFogMixin {
    @Unique private static boolean friends$dryEyes;

    // Keep the upstream result for the shader's exterior hull-depth pass.
    @Inject(method = "computeShouldFog", at = @At("RETURN"))
    private static void friends$eyeState(Level level, Vec3 eyes, CallbackInfoReturnable<Boolean> result) {
        friends$dryEyes = result.getReturnValue() && CompartmentTracker.isInSealedExact(level, eyes);
    }

    @Inject(method = "shouldFog", at = @At("RETURN"), cancellable = true)
    private static void friends$interiorFog(CallbackInfoReturnable<Boolean> result) {
        if (friends$dryEyes && result.getReturnValue()) result.setReturnValue(false);
    }
}

package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import com.maxenonyme.createsubmarine.submarine.client.SubmarineFogHandler;
import friends.maritime.OutsideWater;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.multiplayer.ClientLevel;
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
        friends$dryEyes = false;
        if (!result.getReturnValue() || !(level instanceof ClientLevel client)) return;
        var id = CompartmentTracker.findSealedSublevelExact(level, eyes);
        if (id == null) return;
        var sub = CompartmentTracker.getSub(id);
        // Keep Deep Seas' exterior fog and its own per-hull interior defogging on a full dive.
        // On a floating hull the cabin can straddle the waterline without a sky-color switch.
        friends$dryEyes = !(sub instanceof ClientSubLevel ship) ||
                !OutsideWater.at(client, new Vec3(eyes.x, ship.boundingBox().maxY() + 0.05, eyes.z));
    }

    @Inject(method = "shouldFog", at = @At("RETURN"), cancellable = true)
    private static void friends$interiorFog(CallbackInfoReturnable<Boolean> result) {
        if (friends$dryEyes && result.getReturnValue()) result.setReturnValue(false);
    }
}

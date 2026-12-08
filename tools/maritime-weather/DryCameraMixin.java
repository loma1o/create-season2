package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import friends.maritime.OutsideWater;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Camera.class, remap = false)
abstract class DryCameraMixin {
    @Inject(method = "getFluidInCamera", at = @At("RETURN"), cancellable = true)
    private void friends$dryCamera(CallbackInfoReturnable<FogType> result) {
        var level = Minecraft.getInstance().level;
        var original = result.getReturnValue();
        if (level == null || (original != FogType.NONE && original != FogType.WATER)) return;
        var eyes = ((Camera)(Object)this).getPosition();
        if (CompartmentTracker.isInSealedExact(level, eyes)) {
            if (original == FogType.WATER) result.setReturnValue(FogType.NONE);
        } else if (original == FogType.NONE && OutsideWater.at(level, eyes)) {
            result.setReturnValue(FogType.WATER);
        }
    }
}

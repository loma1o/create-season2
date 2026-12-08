package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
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
        if (level != null && result.getReturnValue() == FogType.WATER &&
            CompartmentTracker.isInSealedExact(level, ((Camera)(Object)this).getPosition()))
            result.setReturnValue(FogType.NONE);
    }
}

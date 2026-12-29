package friends.nature.mixin;

import friends.nature.DistantBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// DH 3.5 accepts zero from the API but clamps it to 5% in RenderUtil. Only
// lift that floor for our automatic radius. DH still applies the positive
// one-block safety plane, aspect correction, LOD-only mode and altitude override.
@Pseudo
@Mixin(targets="com.seibel.distanthorizons.core.util.RenderUtil", remap=false)
abstract class HorizonClipMixin {
    @ModifyConstant(method="getNearClipPlaneInBlocks", constant=@Constant(floatValue=.05f), require=1, allow=1)
    private static float friends$useAutomaticRadius(float floor) {
        return DistantBudget.minimumOverdraw(floor);
    }
}

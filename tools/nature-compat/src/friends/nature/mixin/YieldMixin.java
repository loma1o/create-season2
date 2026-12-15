package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import friends.nature.FarmCare;
import org.athisworkshop.animalhusbandry.care.AnimalCareData;

@Mixin(value = AnimalCareData.class, remap = false)
public abstract class YieldMixin {
    // Limit both the basic calculation and the separate post-trait bonus.
    @Inject(method = {"getYieldMultiplier()F",
        "getYieldMultiplier(Lorg/athisworkshop/animalhusbandry/genetics/AnimalGenetics;)F"},
        at = @At("RETURN"), cancellable = true, require = 2)
    private void friends$limitYield(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(FarmCare.limit(cir.getReturnValueF()));
    }
}

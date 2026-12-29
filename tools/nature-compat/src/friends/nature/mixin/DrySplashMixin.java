package friends.nature.mixin;

import friends.nature.DryFooting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class DrySplashMixin {
    @Inject(method="doWaterSplashEffect",at=@At("HEAD"),cancellable=true,require=1)
    private void friends$dryEntry(CallbackInfo ci) {
        if ((Object)this instanceof LivingEntity living && DryFooting.dry(living)) ci.cancel();
    }
}

package friends.maritime.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets={"dev.otectus.mcamobcompat.integration.vanilla.PillagerAdapter", "dev.otectus.mcamobcompat.integration.vanilla.IllagerAdapter"}, remap=false)
abstract class NativeRaidMixin {
    @Inject(method="bridgesActors()Z", at=@At("HEAD"), cancellable=true, require=1)
    private void friends$nativeRaid(CallbackInfoReturnable<Boolean> ci) { ci.setReturnValue(false); }
}

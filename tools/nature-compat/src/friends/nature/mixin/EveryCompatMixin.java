package friends.nature.mixin;

import net.mehvahdjukaar.every_compat.EveryCompat;
import net.mehvahdjukaar.every_compat.EveryCompatCommon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Both physical sides must skip the same generated blocks before registry creation.
@Mixin(value=EveryCompatCommon.class,remap=false)
abstract class EveryCompatMixin {
    @Inject(method="addModules",at=@At("HEAD"),require=1)
    private void friends$skipChipped(CallbackInfo ci){
        EveryCompat.disableModule("chipped");
    }
}

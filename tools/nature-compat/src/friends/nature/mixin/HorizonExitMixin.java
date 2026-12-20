package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.seibel.distanthorizons.core.api.internal.SharedApi;
import friends.nature.ClientExit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SharedApi.class, remap = false)
abstract class HorizonExitMixin {
    @WrapOperation(method = "setDhWorld", at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"),
            require = 0, allow = 1)
    private static void friends$collectOnUnload(Operation<Void> original) {
        if (!ClientExit.shareCollection()) original.call();
    }
}

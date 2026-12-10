package friends.maritime.mixin;

import dev.engine_room.flywheel.api.backend.Backend;
import dev.engine_room.flywheel.impl.BackendManagerImpl;
import net.irisshaders.iris.api.v0.IrisApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Retain the proven native shader path; restore normal instancing without shaders. */
@Mixin(value=BackendManagerImpl.class,remap=false,priority=900)
abstract class ShaderBackendPolicyMixin {
    @Shadow private static Backend backend;
    @Inject(method="chooseBackend",at=@At("RETURN"))
    private static void friends$shaderFallback(CallbackInfo ci) {
        if(IrisApi.getInstance().isShaderPackInUse())backend=BackendManagerImpl.OFF_BACKEND;
    }
}

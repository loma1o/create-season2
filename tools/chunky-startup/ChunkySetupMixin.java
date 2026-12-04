package friends.chunkystartup.mixin;

import friends.chunkystartup.ChunkyStartup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.seibel.distanthorizons.core.wrapperInterfaces.modAccessor.AbstractChunkyAccessor", remap = false)
public abstract class ChunkySetupMixin {
    @Shadow protected abstract void bindOnGenerationProgressEvent();

    @Inject(method = "tryRunFirstTimeSetup()V", at = @At("HEAD"), cancellable = true, require = 1)
    private void friends$bindAfterServerStart(CallbackInfo ci) {
        ChunkyStartup.bindWhenReady(this::bindOnGenerationProgressEvent);
        ci.cancel();
    }
}

package friends.nature.mixin;

import friends.nature.ClientExit;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class LocalExitMixin {
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"),
            require = 0, allow = 1)
    private void friends$beforeDisconnect(CallbackInfo ci) {
        ClientExit.disconnect();
    }
}

package friends.maritime.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class SkyFlashMixin {
    @Inject(method="setSkyFlashTime",at=@At("HEAD"),cancellable=true,require=1)
    private void friends$quietSky(int ticks,CallbackInfo ci){
        if(ticks>0) ci.cancel();
    }
}

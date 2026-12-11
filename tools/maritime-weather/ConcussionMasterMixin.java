package friends.maritime.mixin;
import com.vinlanx.explosionoverhaul.Config;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets={"com.vinlanx.explosionoverhaul.client.CameraShakeConcussionEffect",
    "com.vinlanx.explosionoverhaul.client.LowPassConcussionEffect"},remap=false)
abstract class ConcussionMasterMixin {
    @Inject(method="start(IF)V",at=@At("HEAD"),cancellable=true)
    private static void friends$respectMasterSwitch(CallbackInfo ci) {
        if(!Config.CLIENT.enableConcussion.get())ci.cancel();
    }
}

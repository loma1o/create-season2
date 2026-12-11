package friends.maritime.mixin;
import com.vinlanx.explosionoverhaul.Config;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(targets="com.vinlanx.explosionoverhaul.client.DeafnessConcussionEffect",remap=false)
abstract class DeafnessMasterMixin {
    @Inject(method="start",at=@At("HEAD"),cancellable=true)
    private static void friends$respectMasterSwitch(CallbackInfoReturnable<Boolean> ci) {
        if(!Config.CLIENT.enableConcussion.get())ci.setReturnValue(false);
    }
}

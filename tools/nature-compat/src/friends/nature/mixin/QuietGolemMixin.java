package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=io.github.jason13official.silent_caves.impl.client.sound.SoundSuppression.class,remap=false)
abstract class QuietGolemMixin {
 @Inject(method="adjustClientVolumeLevels",at=@At("HEAD"),cancellable=true)
 private static void friends$noSliderWrites(CallbackInfo ci){ci.cancel();}
}

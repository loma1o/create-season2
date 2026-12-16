package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(net.minecraft.client.sounds.SoundEngine.class)
abstract class QuietSoundMixin {
 @Inject(method="calculateVolume(FLnet/minecraft/sounds/SoundSource;)F",at=@At("RETURN"),cancellable=true)
 private void friends$hush(float volume,SoundSource source,CallbackInfoReturnable<Float> ci){
  if(source==SoundSource.AMBIENT||source==SoundSource.BLOCKS||source==SoundSource.NEUTRAL||source==SoundSource.WEATHER||source==SoundSource.HOSTILE)
   ci.setReturnValue(ci.getReturnValue()*friends.nature.CaveHush.gain);
 }
}

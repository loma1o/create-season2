package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import friends.nature.CabinAudio;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundEngine.class)
public abstract class CabinSoundMixin {
    @ModifyReturnValue(method="calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F",at=@At("RETURN"),require=1)
    private float friends$cabin(float volume,SoundInstance sound){
        var id=sound.getLocation();
        return volume*CabinAudio.gain(sound)*friends.nature.WildlifeGain.gain(id.getNamespace(),id.getPath());
    }
}

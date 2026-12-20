package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import friends.nature.WeatherAudio;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightningBolt.class)
abstract class ThunderRollMixin {
    // Replace the thunder only. The short impact at the strike point remains vanilla.
    @WrapOperation(method="tick",at=@At(value="INVOKE",ordinal=0,
        target="Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"),
        require=1,allow=1)
    private void friends$roll(Level level,double x,double y,double z,SoundEvent sound,SoundSource source,
                              float volume,float pitch,boolean delay,Operation<Void> original) {
        if(sound==SoundEvents.LIGHTNING_BOLT_THUNDER && level.isClientSide && WeatherAudio.thunder(level,x,y,z))return;
        original.call(level,x,y,z,sound,source,volume,pitch,delay);
    }
}

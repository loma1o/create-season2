package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import net.antopfr.advancedweather.client.particle.AWParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Terrain heightmaps still contain the sea hidden by a moving dry compartment.
 * Filter its phantom rain impacts after AW selects the ordinary/freezing particle.
 * Other particles and actual fluid-filled compartment cells keep their normal path. */
@Mixin(value=ClientLevel.class,remap=false)
abstract class DryRainMixin {
    @Inject(method="addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V",at=@At("HEAD"),cancellable=true)
    private void friends$dryRain(ParticleOptions particle,double x,double y,double z,
            double dx,double dy,double dz,CallbackInfo ci) {
        if(particle.getType()!=ParticleTypes.RAIN && particle.getType()!=AWParticles.FREEZING_RAIN.get()) return;
        if(CompartmentTracker.isInSealedExact((ClientLevel)(Object)this,new Vec3(x,y,z))) ci.cancel();
    }
}

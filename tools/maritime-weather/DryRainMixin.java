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

/** Remove the short-range ordinary rain impact spray. Freezing rain still keeps
 * the exact dry-compartment filter for terrain water hidden by moving hulls. */
@Mixin(value=ClientLevel.class,remap=false)
abstract class DryRainMixin {
    @Inject(method="addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V",at=@At("HEAD"),cancellable=true)
    private void friends$dryRain(ParticleOptions particle,double x,double y,double z,
            double dx,double dy,double dz,CallbackInfo ci) {
        // Vanilla impact sprays only spawn within a small camera-centred square.
        // Remove that visual ring; falling rain geometry, sounds and roof drips remain.
        if(particle.getType()==ParticleTypes.RAIN) { ci.cancel(); return; }
        if(particle.getType()!=AWParticles.FREEZING_RAIN.get()) return;
        if(CompartmentTracker.isInSealedExact((ClientLevel)(Object)this,new Vec3(x,y,z))) ci.cancel();
    }
}

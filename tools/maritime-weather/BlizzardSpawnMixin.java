package friends.maritime.mixin;

import friends.maritime.SnowShelter;
import net.antopfr.advancedweather.weather.effect.types.blizzard_particles.BlizzardParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlizzardParticle.Provider.class, remap = false)
abstract class BlizzardSpawnMixin {
    @Inject(method = "createParticle(Lnet/minecraft/core/particles/SimpleParticleType;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void friends$skipSheltered(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                      double dx, double dy, double dz, CallbackInfoReturnable<Particle> callback) {
        if (SnowShelter.covered(level, new Vec3(x, y, z))) callback.setReturnValue(null);
    }
}

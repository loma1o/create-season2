package friends.maritime.mixin;

import friends.maritime.SnowShelter;
import net.antopfr.advancedweather.weather.effect.types.blizzard_particles.BlizzardParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlizzardParticle.class, remap = false)
abstract class BlizzardShelterMixin extends TextureSheetParticle {
    protected BlizzardShelterMixin(ClientLevel level, double x, double y, double z) { super(level, x, y, z); }

    @Inject(method = "tick", at = @At("RETURN"))
    private void friends$stopInside(CallbackInfo ci) {
        if (SnowShelter.covered(level, new Vec3(x, y, z))) remove();
    }
}

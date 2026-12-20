package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import friends.nature.ExplosionSheets;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.particle.TTParticleSheets", remap = false)
abstract class ParticlePreloadMixin {
    // Thaumaturge 1.1.1 eagerly resolves *every* mod's particle PNGs, including EO's second copies.
    @ModifyReturnValue(method = "lambda$onRegisterReloadListeners$1(Lnet/minecraft/resources/ResourceLocation;)Z",
            at = @At("RETURN"), require = 0, allow = 1)
    private static boolean friends$uniqueParticles(boolean accepted, ResourceLocation id) {
        return accepted && (!ExplosionSheets.duplicate(id.getNamespace(), id.getPath())
                || Boolean.getBoolean("friends.dynamicExplosionSheets"));
    }
}

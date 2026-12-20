package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import friends.nature.ExplosionSheets;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.vinlanx.explosionoverhaul.ExplosionOverhaul$ClientSetup$TexturePreloader", remap = false)
abstract class ExplosionPreloadMixin {
    // Don't preload the 16 alternate copies under textures/particle. Explicit lookups still work.
    @ModifyReturnValue(method = "lambda$reload$0(Lnet/minecraft/resources/ResourceLocation;)Z",
            at = @At("RETURN"), require = 0, allow = 1)
    private static boolean friends$uniquePreload(boolean accepted, ResourceLocation id) {
        return accepted && (!ExplosionSheets.duplicate(id.getNamespace(), id.getPath())
                || Boolean.getBoolean("friends.dynamicExplosionSheets"));
    }
}

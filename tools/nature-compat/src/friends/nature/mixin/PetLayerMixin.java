package friends.nature.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Redomesticate's pet overlay requires a vanilla living layer parent. */
@Pseudo
@Mixin(targets = "com.evandev.redomesticate.client.LayerManager", remap = false)
abstract class PetLayerMixin {
    @Inject(method = "addLayerIfApplicable(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/client/renderer/entity/EntityRenderer;)V",
        at = @At("HEAD"), cancellable = true, require = 0, allow = 1)
    private static void friends$checkPetParent(EntityType<?> type, EntityRenderer<?> renderer, CallbackInfo ci) {
        if (!(renderer instanceof LivingEntityRenderer<?, ?>)) ci.cancel();
    }
}

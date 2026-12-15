package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.resources.ResourceLocation;

@Mixin(targets = "org.violetmoon.quark.content.client.module.VariantAnimalTexturesModule$Client", remap = false)
public abstract class LivestockCoatMixin {
    @Inject(method = {"getCowTexture", "getPigTexture", "getChickenTexture", "getRabbitTexture"},
        at = @At("HEAD"), cancellable = true, require = 4)
    private static void friends$useInheritedCoat(CallbackInfoReturnable<ResourceLocation> cir) {
        cir.setReturnValue(null);
    }
}

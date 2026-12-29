package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Alex's Mobs tries a narrowing cast for every custom renderer on each resource reload. */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.client.ClientLayerRegistry", remap = false)
abstract class RainbowLayerMixin {
    @ModifyExpressionValue(method = "addLayerIfApplicable", require = 0, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/event/EntityRenderersEvent$AddLayers;getRenderer(Lnet/minecraft/world/entity/EntityType;)Lnet/minecraft/client/renderer/entity/EntityRenderer;"))
    private static EntityRenderer<?> friends$rainbowRenderer(EntityRenderer<?> renderer) {
        return renderer instanceof LivingEntityRenderer<?, ?> ? renderer : null;
    }
}

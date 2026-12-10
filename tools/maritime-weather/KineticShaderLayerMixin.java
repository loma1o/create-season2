package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.irisshaders.iris.Iris;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = KineticBlockEntityRenderer.class, remap = false)
abstract class KineticShaderLayerMixin {
    // All inherited kinetic fallback models use the same moving-block atlas layer.
    @ModifyReturnValue(method = "getRenderType", at = @At("RETURN"))
    private RenderType friends$movingAtlasLayer(RenderType original) {
        if (!Iris.getCurrentPack().isPresent()) return original;
        if (original == RenderType.solid() || original == RenderType.cutout() || original == RenderType.cutoutMipped()) {
            return RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
        }
        return original;
    }
}

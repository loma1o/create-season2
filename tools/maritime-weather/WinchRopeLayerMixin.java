package friends.maritime.mixin;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.danzy.carwinch.client.CarWinchRopeRenderer", remap = false)
abstract class WinchRopeLayerMixin {
    // Draw this moving atlas model using the same two-sided entity path with or without Iris.
    @Redirect(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/RenderType;solid()Lnet/minecraft/client/renderer/RenderType;"))
    private static RenderType friends$steelRopeLayer() {
        return RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
    }
}

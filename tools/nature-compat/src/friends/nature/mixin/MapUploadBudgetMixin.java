package friends.nature.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import xaero.map.MapProcessor;
import xaero.map.gui.GuiMap;

/** Tighten the pre-upload deadline while playing. Full map / no-limits modes stay native. */
@Mixin(value = MapProcessor.class, remap = false)
abstract class MapUploadBudgetMixin {
    @ModifyConstant(method = "onRenderProcess", constant = @Constant(longValue = 4L), require = 1, allow = 1)
    private long friends$preUploadDivisor(long original) {
        return Minecraft.getInstance().screen instanceof GuiMap ? original : 8L;
    }
}

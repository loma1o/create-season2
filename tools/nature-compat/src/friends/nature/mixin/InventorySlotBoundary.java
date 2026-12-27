package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import friends.nature.InventoryPanel;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InventoryScreen.class)
abstract class InventorySlotBoundary {
    // Releasing a dragged stack over an external control must never count as dropping it outside.
    @ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
    private boolean friends$includePanel(boolean outside, double x, double y) {
        return outside && !InventoryPanel.contains((InventoryScreen)(Object)this, x, y);
    }
}

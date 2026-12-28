package friends.maritime.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.irishgreencitrus.occultengineering.content.block.mechanical_pulverizer.PulverizerBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0.13.1 checks the base yield, then multiplies it and discards any overflow. */
@Mixin(value = PulverizerBlockEntity.class, remap = false)
abstract class PulverizerOutputMixin {
    @Shadow public ItemStackHandler outputInv;

    @Inject(method = "process()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"), cancellable = true, require = 1, allow = 1)
    private void friends$fitWholeBatch(CallbackInfo ci, @Local(ordinal = 1) ItemStack result) {
        // The output slot still contains the original stack. Wait for extraction
        // without consuming the input, including when a hopper backs up.
        if (!ItemHandlerHelper.insertItem(outputInv, result, true).isEmpty()) ci.cancel();
    }
}

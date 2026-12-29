package friends.nature.mixin;

import java.util.Map;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vazkii.patchouli.client.jei.PatchouliJeiPlugin;
import vazkii.patchouli.mixin.client.AccessorKeyMapping;

/** Patchouli 93 can initialize before JEI 19 registers its key mappings. */
@Mixin(value = PatchouliJeiPlugin.class, remap = false)
abstract class BookKeysMixin {
    @Shadow @Final @Mutable private static KeyMapping showRecipe;
    @Shadow @Final @Mutable private static KeyMapping showUses;

    @Inject(method = "onRuntimeAvailable", at = @At("TAIL"), require = 1)
    private void friends$retryBookKeys(IJeiRuntime runtime, CallbackInfo ci) {
        if (showRecipe != null && showUses != null) return;
        Map<String, KeyMapping> mappings = AccessorKeyMapping.getAllKeyMappings();
        if (showRecipe == null) showRecipe = mappings.get("key.jei.showRecipe");
        if (showUses == null) showUses = mappings.get("key.jei.showUses");
    }
}

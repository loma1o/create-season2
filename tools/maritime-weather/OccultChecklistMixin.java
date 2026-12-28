package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Preserve the exact tag ID in the material list, including modded and pack-defined tags. */
@Mixin(targets = "io.github.irishgreencitrus.occultengineering.content.pentacleschematics.PentacleMaterialChecklist$ChecklistTagEntry", remap = false)
abstract class OccultChecklistMixin {
    @ModifyReturnValue(method = "getEntryName", at = @At("RETURN"), require = 1, allow = 1)
    private MutableComponent friends$tagLabel(MutableComponent fallback) {
        String label = fallback.getString();
        if (!label.startsWith("Any #")) return fallback;
        return Component.translatableWithFallback("friends.occult.tag_any", "Any %s", label.substring(4));
    }
}

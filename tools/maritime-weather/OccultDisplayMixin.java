package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.irishgreencitrus.occultengineering.content.block.mechanical_chamber.display.CurrentPentacleDisplaySource;
import io.github.irishgreencitrus.occultengineering.content.block.mechanical_chamber.display.RitualResultItemDisplaySource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A display link constructs its text on the server. Keep it translatable for each viewer. */
@Mixin(value = {CurrentPentacleDisplaySource.class, RitualResultItemDisplaySource.class}, remap = false)
abstract class OccultDisplayMixin {
    @ModifyExpressionValue(method = "provideLine", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"),
            require = 1, allow = 1)
    private MutableComponent friends$noRitual(MutableComponent fallback) {
        return Component.translatableWithFallback("occultengineering.tooltip.ritualnotactive", fallback.getString());
    }
}

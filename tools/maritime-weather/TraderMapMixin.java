package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.corvino.aeronauticsdiscovery.entities.SoaringTrader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Only the trader's generated names. Keep authored loot names and native decoration keys intact. */
@Mixin(value = SoaringTrader.class, remap = false)
abstract class TraderMapMixin {
    @ModifyExpressionValue(method = "tryStructure", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"),
            require = 1, allow = 1)
    private MutableComponent friends$mapTitle(MutableComponent fallback, @Local(argsOnly = true) String structure) {
        return Component.translatableWithFallback("filled_map.friends." + structure.replace(':', '.'), fallback.getString());
    }

    // The trader retries every enabled target. Bound dense placements (especially mineshafts)
    // to the current cell plus the three nearest rings rather than 800 checks on the server thread.
    @ModifyConstant(method = "tryStructure", constant = @Constant(intValue = 800), require = 1, allow = 1)
    private int friends$limitCandidates(int original) {
        return Math.min(original, 49);
    }
}

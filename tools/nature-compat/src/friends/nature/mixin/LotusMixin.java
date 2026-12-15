package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.voidarkana.fintastic.common.block.custom.LotusPadBlock;

@Mixin(value = LotusPadBlock.class, remap = false)
abstract class LotusMixin {
    @ModifyExpressionValue(method = "animateTick", require = 4, allow = 4,
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/ModConfigSpec$ConfigValue;get()Ljava/lang/Object;"))
    private Object friends$volume(Object value) {
        if (value instanceof Double d) return d.floatValue();
        return value;
    }
}

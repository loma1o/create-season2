package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.state.BlockState;
import net.voidarkana.fintastic.common.block.custom.LotusPadBlock;

@Mixin(value = LotusPadBlock.class, remap = false)
abstract class LotusMixin {
    @ModifyExpressionValue(method = "animateTick", require = 4, allow = 4,
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/ModConfigSpec$ConfigValue;get()Ljava/lang/Object;"))
    private Object friends$lotusSound(Object value, BlockState state) {
        // Only flowering pads emit frog and insect recordings. The same
        // frequency setting also drives water sounds on plain pads.
        if (value instanceof Integer chance && state.getValue(LotusPadBlock.FLOWER)) {
            return (chance + 1) / 2;
        }
        if (value instanceof Double d) return d.floatValue();
        return value;
    }
}

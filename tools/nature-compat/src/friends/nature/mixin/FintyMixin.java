package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import net.voidarkana.fintastic.util.FintyCommonConfig;

@Mixin(value = FintyCommonConfig.class, remap = false)
abstract class FintyMixin {
    // NightConfig reads TOML fractions as Double. Match the validator to the parsed type.
    @ModifyArg(method = "<clinit>", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/common/ModConfigSpec$Builder;define(Ljava/lang/String;Ljava/lang/Object;)Lnet/neoforged/neoforge/common/ModConfigSpec$ConfigValue;"))
    private static Object friends$volume(String key, Object value) {
        if ("Lotus Pad Volume".equals(key) && value instanceof Float f) return f.doubleValue();
        return value;
    }
}

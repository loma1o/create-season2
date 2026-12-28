package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.corvino.aeronauticsdiscovery.loot.StructureMapLootFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Loot maps use a different code path from trader offers. The first literal is an authored name. */
@Mixin(value = StructureMapLootFunction.class, remap = false)
abstract class DiscoveryMapMixin {
    @ModifyExpressionValue(method = "applyName", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"),
            require = 1, allow = 1)
    private MutableComponent friends$mapTitle(MutableComponent fallback, @Local(argsOnly = true) ResourceLocation key) {
        return Component.translatableWithFallback("filled_map.friends." + key.getNamespace() + "." + key.getPath(),
                fallback.getString());
    }
}

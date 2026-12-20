package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Collection;
import java.util.List;
import net.mehvahdjukaar.every_compat.EveryCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EveryCompat.class, remap = false)
abstract class EveryCompatModulesMixin {
    // TradeWorks registers its module during parallel mod construction. EveryCompat.addModule
    // is static synchronized, but forAllModules walks a live view of its LinkedHashMap.
    // Copy under the writer's monitor, then let the original callbacks run without the lock.
    @ModifyExpressionValue(method = "forAllModules(Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Multimap;values()Ljava/util/Collection;"),
            require = 1, allow = 1)
    private static Collection<?> friends$moduleSnapshot(Collection<?> modules) {
        synchronized (EveryCompat.class) {
            return List.copyOf(modules);
        }
    }
}

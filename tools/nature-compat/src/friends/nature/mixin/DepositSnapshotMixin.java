package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import java.util.Map;
import friends.nature.JoinCache;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.injection.At;
import uk.niknik.coedeposits.network.DepositSnapshot;

@Mixin(value = DepositSnapshot.class, remap = false)
abstract class DepositSnapshotMixin {
    @WrapOperation(method = "fromDeposit", at = @At(value = "INVOKE",
        target = "Luk/niknik/coedeposits/network/DepositSnapshot;resolveDrillOutputsMap(Lnet/minecraft/world/item/crafting/RecipeManager;)Ljava/util/Map;"))
    private static Map<?, ?> friends$outputs(RecipeManager manager, Operation<Map<?, ?>> original) {
        return JoinCache.resolve(manager, () -> original.call(manager));
    }
}

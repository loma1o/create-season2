package friends.nature.mixin;

import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// JER 1.6.0.66 calls Optional.get even for professions without a registered POI.
@Mixin(targets="jeresources.util.VillagersHelper",remap=false)
abstract class JerWorkstationMixin {
    @Inject(method="getPoiBlocks(Ljava/util/function/Predicate;)Ljava/util/Set;",at=@At("HEAD"),
            cancellable=true,require=1,allow=1)
    private static void friends$workstation(Predicate<Holder<PoiType>> predicate,
                                             CallbackInfoReturnable<Set<BlockState>> ci) {
        ci.setReturnValue(BuiltInRegistries.POINT_OF_INTEREST_TYPE.holders().filter(predicate)
                .findFirst().map(h->h.value().matchingStates()).orElseGet(Set::of));
    }
}

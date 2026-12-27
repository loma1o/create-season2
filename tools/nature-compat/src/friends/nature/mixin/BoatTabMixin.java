package friends.nature.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.teamabnormals.boatload.core.api.BoatloadBoatType;
import com.teamabnormals.boatload.core.registry.BoatloadItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=BoatloadItems.class, remap=false)
abstract class BoatTabMixin {
    // 6.1.4 keeps only the chest loop here. Its own guard handles an empty
    // supplier result, but some integrations register a null supplier.
    @ModifyExpressionValue(method="onBuildCreativeTab", at=@At(value="INVOKE",
        target="Lcom/teamabnormals/boatload/core/api/BoatloadBoatType;values()Lcom/google/common/collect/ImmutableList;",
        ordinal=0), require=1, allow=1)
    private static ImmutableList<BoatloadBoatType> friends$chestVariants(ImmutableList<BoatloadBoatType> types) {
        var visible = ImmutableList.<BoatloadBoatType>builder();
        for (var type : types) {
            var chest = type.chestBoat();
            if (chest != null && chest.get() != null) visible.add(type);
        }
        return visible.build();
    }
}

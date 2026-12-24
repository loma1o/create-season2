package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.simulated_team.simulated.client.BlockPropertiesTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BlockPropertiesTooltip.class, remap = false)
abstract class DefaultBlockMassTooltipMixin {
    @ModifyReturnValue(method = "getMassComponent", at = @At("RETURN"))
    private static Component friends$showDefaultMass(Component original, BlockStateExtension state,
                                                     BlockItem item, boolean showValue) {
        return friends.maritime.BlockRatings.mass(item.getBlock().defaultBlockState());
    }
}

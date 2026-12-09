package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.simulated_team.simulated.client.BlockPropertiesTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.EmptyBlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BlockPropertiesTooltip.class, remap = false)
abstract class DefaultBlockMassTooltipMixin {
    @ModifyReturnValue(method = "getMassComponent", at = @At("RETURN"))
    private static Component friends$showDefaultMass(Component original, BlockStateExtension state,
                                                     BlockItem item, boolean showValue) {
        if (original != null) return original;
        double mass = PhysicsBlockPropertyHelper.getMass(EmptyBlockGetter.INSTANCE, BlockPos.ZERO,
            item.getBlock().defaultBlockState());
        return Component.translatable("simulated.unit.mass", mass).withStyle(ChatFormatting.GRAY);
    }
}

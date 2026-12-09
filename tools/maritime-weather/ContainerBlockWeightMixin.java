package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.weight.mass.ItemWeights", remap = false)
abstract class ContainerBlockWeightMixin {
    @WrapOperation(method = "containerMass", at = @At(value = "INVOKE",
        target = "Lcom/weight/mass/ItemWeights;stackWeight(Lnet/minecraft/world/item/ItemStack;)D"))
    private static double friends$blockCargo(ItemStack stack, Operation<Double> original) {
        double mass = original.call(stack);
        return stack.getItem() instanceof BlockItem ? 2.0 * mass : mass;
    }
}

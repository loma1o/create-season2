package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.system.SubmarineSinkingSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value=SubmarineSinkingSystem.class,remap=false)
abstract class FloodedInteriorMixin {
    // Impulse and failure of the exterior remain native. In an imploded compartment,
    // a waterlogged fixture is not a free water cell to be cleared by the cleanup.
    @Redirect(method="implodeCompartment",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/Level;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"))
    private static FluidState friends$freeWater(Level level,BlockPos pos){
        var state=level.getBlockState(pos);
        return state.getBlock() instanceof LiquidBlock ? state.getFluidState() : Fluids.EMPTY.defaultFluidState();
    }
}

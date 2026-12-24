package friends.nature.mixin;

import com.cxw.aeroengineering.registry.ModFluids;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import friends.nature.JetBurn;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets="com.cxw.aeroengineering.content.blockentity.EngineCombustorBlockEntity",remap=false)
abstract class AviationUseMixin {
    @Shadow private FluidStack storedFluid;
    // Metering and the gauge call this method. The turbine uses getBaseFuelConsumptionRate for power.
    @ModifyReturnValue(method="getFuelConsumptionRate",at=@At("RETURN"))
    private int friends$cleanFuel(int flow){
        return JetBurn.running(flow,flow>0 && !storedFluid.isEmpty() &&
                storedFluid.getFluid().isSame(ModFluids.AVIATION_KEROSENE.get()));
    }
}

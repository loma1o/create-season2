package friends.nature.mixin;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets="com.cxw.aeroengineering.registry.ModFluids",remap=false)
abstract class KeroseneMixin {
 @Unique private static final TagKey<Fluid> friends$kerosene=TagKey.create(Registries.FLUID,ResourceLocation.parse("c:kerosene"));
 @Inject(method="isAviationKerosene",at=@At("RETURN"),cancellable=true)
 private static void friends$allowKerosene(FluidStack stack,CallbackInfoReturnable<Boolean> ci){
  if(!ci.getReturnValueZ()&&!stack.isEmpty()&&stack.getFluid().is(friends$kerosene))ci.setReturnValue(true);
 }
}

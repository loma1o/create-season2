package friends.nature.mixin;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import friends.nature.FarmCare;
@Mixin(targets="org.athisworkshop.animalhusbandry.pen.PenManager",remap=false)
abstract class FlowerPenMixin {
 @Inject(method="isManaged",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$flower(Animal a,CallbackInfoReturnable<Boolean> ci){
  if(FarmCare.flower(a))ci.setReturnValue(true);
 }
}
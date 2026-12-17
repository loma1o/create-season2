package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import github.nitespring.monsterplus.common.entity.*;

@Mixin(value=MotherLavaSquid.class,remap=false)
abstract class BroodMixin {
 @Shadow int birthTick;
 @Inject(method="aiStep",at=@At("HEAD"),require=1)
 private void friends$brood(CallbackInfo ci){
  var mother=(MotherLavaSquid)(Object)this;
  var target=mother.getTarget();
  if(mother.level().isClientSide || target==null || !target.isAlive() || mother.distanceToSqr(target)>1600){
   birthTick=-1;return;
  }
  if(birthTick>=399 && (!mother.hasLineOfSight(target) ||
     mother.level().getEntitiesOfClass(LavaSquid.class,mother.getBoundingBox().inflate(32),
      squid->squid.isAlive() && !(squid instanceof MotherLavaSquid)).size()>=4))birthTick=-1;
 }
}
package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import friends.nature.DisplayRules;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
@Mixin(targets="xaero.map.world.MapDimension",remap=false)
abstract class AutoLayerMixin {
 @Shadow private int caveModeType;
 // Both directions use the same two states. A saved manual (2) reads as layered.
 @Inject(method="toggleCaveModeType(Z)V",at=@At("HEAD"),cancellable=true,require=1)
 private void friends$toggle(boolean forward,CallbackInfo ci){
  caveModeType=DisplayRules.nextCaveMode(caveModeType);
  ci.cancel();
 }
 @ModifyReturnValue(method="getCaveModeType",at=@At("RETURN"))
 private int friends$layered(int type){return type==2?1:type;}
}

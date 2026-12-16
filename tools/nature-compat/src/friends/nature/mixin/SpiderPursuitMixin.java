package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="com.vomiter.spidersonceiling.common.entity.ai.SpiderAttackOnCeilingGoal",remap=false)
abstract class SpiderPursuitMixin {
 @ModifyConstant(method="tick",constant=@Constant(doubleValue=2.5))
 private double friends$drop(double old){return .81;}
 @ModifyConstant(method="tick",constant=@Constant(intValue=8))
 private int friends$roof(int old){return 13;}
}

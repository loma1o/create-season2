package friends.nature.mixin;

import java.util.Map;
import friends.nature.MealPlan;
import friends.relaxedaoc.NutritionRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=NutritionRules.class,remap=false)
public abstract class DietCurveMixin {
    @Inject(method="retainedAfterDeath",at=@At("HEAD"),cancellable=true)
    private static void friends$retain(float v,CallbackInfoReturnable<Float> out){out.setReturnValue(MealPlan.retained(v));}
    @Inject(method="tier",at=@At("HEAD"),cancellable=true)
    private static void friends$tier(float v,CallbackInfoReturnable<Integer> out){out.setReturnValue(MealPlan.tier(v));}
    @Inject(method="gainMultiplier",at=@At("HEAD"),cancellable=true)
    private static void friends$prepared(long groups,CallbackInfoReturnable<Float> out){out.setReturnValue(1f);}
    @Inject(method="benefits",at=@At("HEAD"),cancellable=true)
    private static void friends$benefits(Map<String,Float> values,CallbackInfoReturnable<NutritionRules.Benefits> out){
        double sum=0;
        float weakest=1;
        for(int i=0;i<4;i++){
            float v=MealPlan.unit(values.getOrDefault(MealPlan.GROUPS.get(i),0f));
            sum+=MealPlan.strength(v);
            weakest=Math.min(weakest,v);
        }
        double balance=MealPlan.strength(weakest);
        double sugar=MealPlan.strength(values.getOrDefault("sugars",0f));
        out.setReturnValue(new NutritionRules.Benefits(2*(sum+balance),2*balance,.1*balance,.1*sum,
            sum,.25*sugar,MealPlan.tier(weakest)));
    }
}

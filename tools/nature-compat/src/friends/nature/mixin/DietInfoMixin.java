package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets="friends.relaxedaoc.client.NutritionScreen",remap=false)
public abstract class DietInfoMixin {
    @ModifyConstant(method="render",constant=@Constant(stringValue="relaxed_aoc.diet.thresholds"))
    private String friends$thresholds(String old){return "friends.diet.thresholds";}
    @ModifyConstant(method="renderBg",constant=@Constant(stringValue="relaxed_aoc.diet.death"))
    private String friends$death(String old){return "friends.diet.death";}
    @ModifyConstant(method="renderBg",constant=@Constant(floatValue=.2f))
    private float friends$first(float old){return .30f;}
    @ModifyConstant(method="renderBg",constant=@Constant(floatValue=.4f))
    private float friends$second(float old){return .60f;}
    @ModifyConstant(method="renderBg",constant=@Constant(floatValue=.6f))
    private float friends$third(float old){return .90f;}
}

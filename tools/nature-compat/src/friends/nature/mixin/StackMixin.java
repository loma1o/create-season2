package friends.nature.mixin;
import velrondevs.botania.compat.sophisticated.BotaniaStackUpgradeItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
/** Keep all four upgrade tiers and native capacity checks, use ordinary multipliers. */
@Mixin(value=BotaniaStackUpgradeItem.class,remap=false)
abstract class StackMixin {
 @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
 private static double friends$stack(double value){return value<=1000000?8:value<=2000000?12:value<=3000000?16:24;}
}

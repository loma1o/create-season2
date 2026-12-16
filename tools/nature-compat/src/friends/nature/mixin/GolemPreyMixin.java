package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=io.github.jason13official.silent_caves.impl.common.entity.SilencingGolem.class,remap=false)
abstract class GolemPreyMixin {
 @ModifyConstant(method="registerGoals",constant=@Constant(classValue=net.minecraft.world.entity.LivingEntity.class))
 private Class<?> friends$players(Class<?> original){return net.minecraft.world.entity.player.Player.class;}
 @ModifyConstant(method="createMobAttributes",constant=@Constant(doubleValue=200.0))
 private static double friends$health(double original){return 96;}
 @ModifyConstant(method="createMobAttributes",constant=@Constant(doubleValue=15.0))
 private static double friends$attack(double original){return 12;}
}

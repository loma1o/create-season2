package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
@Mixin(targets="xaero.map.mods.SupportXaeroMinimap",remap=false)
abstract class MapFallbackMixin {
 @ModifyExpressionValue(method="getCaveStart",at=@At(value="INVOKE",
   target="Lxaero/lib/common/config/single/SingleConfigManager;getEffective(Lxaero/lib/common/config/option/ConfigOption;)Ljava/lang/Object;"),
   require=1,allow=1)
 private Object friends$auto(Object saved){return Integer.MAX_VALUE;}
}

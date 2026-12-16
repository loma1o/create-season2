package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
@Mixin(targets="xaero.map.world.MapDimension",remap=false)
abstract class AutoLayerMixin {
 @ModifyReturnValue(method="getCaveModeType",at=@At("RETURN"))
 private int friends$layered(int type){return type==2?1:type;}
}

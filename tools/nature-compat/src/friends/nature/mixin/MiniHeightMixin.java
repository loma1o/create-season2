package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(targets="xaero.common.minimap.MinimapProcessor",remap=false)
abstract class MiniHeightMixin {
 @Inject(method="isManualCaveMode",at=@At("HEAD"),cancellable=true)
 private void friends$auto(CallbackInfoReturnable<Boolean> ci){ci.setReturnValue(false);}
}

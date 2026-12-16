package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="xaero.map.gui.GuiCaveModeOptions",remap=false)
abstract class CaveWidgetsMixin {
 // tick only refreshes the manual controls and dereferences the Y text field.
 @Inject(method={"updateSlider","updateField","tick"},at=@At("HEAD"),cancellable=true,require=3)
 private void friends$removeManualY(CallbackInfo ci){ci.cancel();}
}

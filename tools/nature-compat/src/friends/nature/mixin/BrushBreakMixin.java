package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=noobanidus.mods.lootr.neoforge.event.HandleBreak.class,remap=false)
abstract class BrushBreakMixin {
 @Inject(method="onBlockBreak",at=@At("HEAD"),cancellable=true)
 private static void friends$dig(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e,CallbackInfo ci){
  if(e.getState().getBlock() instanceof noobanidus.mods.lootr.common.block.LootrBrushableBlock)ci.cancel();
 }
}

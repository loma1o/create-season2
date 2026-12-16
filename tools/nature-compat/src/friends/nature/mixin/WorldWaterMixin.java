package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="xaero.map.region.Overlay",remap=false)
abstract class WorldWaterMixin {
 @Shadow public abstract boolean isWater();
 @Inject(method="getPixelColour",at=@At("RETURN"))
 private void friends$water(CallbackInfo ci,@Local(argsOnly=true) int[] pixel,@Local(argsOnly=true) xaero.map.region.MapBlock block){
  if(pixel[0]!=-1 && isWater())pixel[3]=friends.nature.DisplayRules.waterAlpha(block==null?0:block.getTopHeight()-block.getHeight());
 }
}

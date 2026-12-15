package friends.nature.mixin;
import friends.maritime.FishingCompat;
import friends.nature.FishCatalog;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=FishingCompat.class,remap=false)
abstract class FishingCompatMixin {
 @Inject(method="species",at=@At("HEAD"),cancellable=true)
 private static void friends$species(ResourceLocation item,CallbackInfoReturnable<String> cir){
  String species=FishCatalog.ITEMS.get(item.toString());if(species!=null)cir.setReturnValue(species);
 }
}

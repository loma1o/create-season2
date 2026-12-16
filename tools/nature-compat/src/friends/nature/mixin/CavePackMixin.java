package friends.nature.mixin;
import com.llamalad7.mixinextras.sugar.Local;
import friends.nature.CavePolicy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.packs.resources.IoSupplier;
import java.io.InputStream;

@Mixin(PathPackResources.class)
abstract class CavePackMixin {
 @Inject(method="getResource",at=@At("HEAD"),cancellable=true)
 private void friends$one(PackType type,ResourceLocation id,CallbackInfoReturnable<IoSupplier<InputStream>> ci){
  if(type==PackType.SERVER_DATA && CavePolicy.ours(((PackResources)(Object)this).packId()) &&
    !CavePolicy.allow(id.getNamespace(),id.getPath()))ci.setReturnValue(null);
 }
 @ModifyVariable(method="listResources",at=@At("HEAD"),argsOnly=true,ordinal=0)
 private PackResources.ResourceOutput friends$list(PackResources.ResourceOutput original,@Local(argsOnly=true) PackType type){
  if(type!=PackType.SERVER_DATA||!CavePolicy.ours(((PackResources)(Object)this).packId()))return original;
  return (id,stream)->{if(CavePolicy.allow(id.getNamespace(),id.getPath()))original.accept(id,stream);};
 }
}

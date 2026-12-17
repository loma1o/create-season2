package friends.nature.mixin;
import friends.nature.PackAlbum;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets="team.tnt.collectorsalbum.common.menu.AlbumCategoryMenu$CardSlot",remap=false)
abstract class AlbumStackMixin {
 @Inject(method="getMaxStackSize()I",at=@At("HEAD"),cancellable=true)
 private void friends$capacity(CallbackInfoReturnable<Integer> ci){
  ci.setReturnValue(PackAlbum.LIMIT);
 }
 @Inject(method="getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I",at=@At("HEAD"),cancellable=true)
 private void friends$capacityFor(ItemStack item,CallbackInfoReturnable<Integer> ci){
  ci.setReturnValue(Math.min(PackAlbum.LIMIT,item.getMaxStackSize()));
 }
}
package friends.nature.mixin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets="team.tnt.collectorsalbum.common.menu.AlbumCategoryMenu",remap=false)
abstract class AlbumTransferMixin {
 @Shadow private int cardSlotCount;
 @Inject(method="quickMoveStack",at=@At("HEAD"),cancellable=true)
 private void friends$merge(Player player,int index,CallbackInfoReturnable<ItemStack> ci){
  var slots=((AbstractContainerMenu)(Object)this).slots;
  if(index<cardSlotCount||index>=slots.size())return;
  var source=slots.get(index);
  var stack=source.getItem();
  if(stack.isEmpty()||!source.mayPickup(player))return;
  for(int i=0;i<cardSlotCount;i++){
   var target=slots.get(i);
   if(!target.mayPlace(stack))continue;
   var old=target.getItem();
   // Different editions of one number retain the original upgrade behavior.
   if(!old.isEmpty()&&!ItemStack.isSameItemSameComponents(old,stack))return;
   int take=Math.min(stack.getCount(),target.getMaxStackSize(stack)-old.getCount());
   if(take>0){
    target.set(stack.copyWithCount(old.getCount()+take));
    source.set(stack.copyWithCount(stack.getCount()-take));
   }
   ci.setReturnValue(ItemStack.EMPTY);
   return;
  }
 }
}
package friends.nature.mixin;
import friends.nature.Reel;
import friends.nature.RodStand;
import java.util.function.Predicate;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.Container;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(value=Inventory.class,remap=false)
abstract class BaitMixin {
 @WrapMethod(method="clearOrCountMatchingItems")
 private int friends$spent(Predicate<ItemStack> filter,int max,Container extra,Operation<Integer> op){
  var inv=(Inventory)(Object)this;
  if(max!=1||!(inv.player instanceof ServerPlayer p)||!Reel.tracking(p))return op.call(filter,max,extra);
  var lure=p.getOffhandItem();
  // Old saves can still contain the original, slime-backed lures.
  if(!(lure.is(RodStand.LURE.get())||lure.is(Items.SLIME_BALL))||!filter.test(lure)||
     lure.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound("reelrivals").getString("lure").isEmpty())return op.call(filter,max,extra);
  for(int i=0;i<inv.getContainerSize();i++){
   var candidate=inv.getItem(i);
   if(candidate.isEmpty()||!filter.test(candidate))continue;
   if(!ItemStack.isSameItemSameComponents(candidate,lure))return op.call(filter,max,extra);
   var before=candidate.copy();
   int result=op.call(filter,max,extra);
   if(result==1&&inv.getItem(i).getCount()==before.getCount()-1)Reel.spent(p,before);
   return result;
  }
  return op.call(filter,max,extra);
 }
}

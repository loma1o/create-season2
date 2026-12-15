package friends.nature;
import friends.enchant.EnchantmentPolicy;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
public final class BotaniaRules {
 private BotaniaRules(){}
 /** Authorize and debit only at the actual application, not at preview/gather. */
 public static boolean consume(BlockEntity altar,Holder<Enchantment> type,int level){
  if(!EnchantmentPolicy.protectedLevel(type,level))return true;
  var world=altar.getLevel();if(world==null||world.isClientSide)return false;
  var pos=altar.getBlockPos();
  for(var entity:world.getEntitiesOfClass(ItemEntity.class,new AABB(pos.getX()-2,pos.getY(),pos.getZ()-2,pos.getX()+3,pos.getY()+1,pos.getZ()+3))){
   var book=entity.getItem();if(!book.is(Items.ENCHANTED_BOOK))continue;
   var ench=EnchantmentHelper.getEnchantmentsForCrafting(book);
   if(ench.getLevel(type)<level)continue;
   // Consume one copy, preserve other enchantments on a multi-enchantment book.
   var remaining=new ItemEnchantments.Mutable(ench);remaining.set(type,0);
   var rest=remaining.toImmutable();var replacement=book.copyWithCount(1);
   replacement.set(DataComponents.STORED_ENCHANTMENTS,rest);
   book.shrink(1);
   if(book.isEmpty()){
    if(rest.isEmpty())entity.discard();else entity.setItem(replacement);
   }else if(!rest.isEmpty())world.addFreshEntity(new ItemEntity(world,entity.getX(),entity.getY(),entity.getZ(),replacement));
   return true;
  }
  return false;
 }
 public static boolean renewableLoot(ItemStack item){
  var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem());
  return !id.getNamespace().equals("collectorsalbum") && EnchantmentPolicy.printable(item);
 }
}

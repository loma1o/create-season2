package friends.nature;

import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

public final class AnglerPouch extends Item {
 static final java.util.function.Supplier<Item> ITEM=RodStand.ITEMS.register("angler_pouch",AnglerPouch::new);
 static void register(){}
 private AnglerPouch(){super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));}
 private static ItemStack modded(String id,int count){
  var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
  return item==Items.AIR?new ItemStack(Items.EMERALD):new ItemStack(item,count);
 }
 private static void give(ServerPlayer p,ItemStack stack){
  if(!p.getInventory().add(stack)&&!stack.isEmpty())p.drop(stack,false);
 }
 static void award(ServerPlayer p,int grade){
  if(grade==2 && Prizes.award(grade,p.getRandom().nextInt(5)))give(p,new ItemStack(ITEM.get()));
 }
 @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
  ItemStack bag=player.getItemInHand(hand);
  if(player instanceof ServerPlayer p && bag.is(ITEM.get()) && !bag.isEmpty()){
   var r=p.getRandom();
   var prize=switch(Prizes.prize(r.nextInt(100),Reel.noPacks(p))){
    case 1->new ItemStack(Items.IRON_NUGGET,3+r.nextInt(5));
    case 2->new ItemStack(Items.GOLD_NUGGET,2+r.nextInt(3));
    case 3->new ItemStack(Items.EMERALD,1+r.nextInt(2));
    case 4->new ItemStack(Items.PRISMARINE_SHARD,1+r.nextInt(3));
    case 5->modded("botania:mana_powder",1);
    case 6->new ItemStack(Items.NAME_TAG);
    case 7->new ItemStack(Items.NAUTILUS_SHELL);
    case 8->new ItemStack(Items.ENDER_PEARL);
    case 9->{
     var book=new ItemStack(Items.ENCHANTED_BOOK);
     var key=switch(r.nextInt(3)){case 0->Enchantments.EFFICIENCY;case 1->Enchantments.UNBREAKING;default->Enchantments.LURE;};
     book.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key),2);
     yield book;
    }
    case 10->modded("collectorsalbum:common_card_pack",1);
    case 11->new ItemStack(Items.DIAMOND);
    default->throw new IllegalStateException("Unknown pouch reward");
   };
   bag.shrink(1);
   if(bag.isEmpty())p.setItemInHand(hand,ItemStack.EMPTY);
   give(p,prize);
   p.getCooldowns().addCooldown(this,6);
  }
  return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
 }
}
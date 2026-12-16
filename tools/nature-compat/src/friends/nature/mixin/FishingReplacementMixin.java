package friends.nature.mixin;
import dev.hybridlabs.aquatic.loot.HAGlobalLootModifier;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import friends.nature.FishRules;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Preserve RR special catches and avoid mutation of a live loot iterator. */
@Mixin(value=HAGlobalLootModifier.class,remap=false)
abstract class FishingReplacementMixin {
 @Inject(method="doApply",at=@At("HEAD"),cancellable=true)
 private void friends$fish(ObjectArrayList<ItemStack> loot,LootContext context,CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir){
  var self=(HAGlobalLootModifier)(Object)this;
  if(!self.getTarget().getPath().equals("gameplay/fishing")||!self.getItemTag().location().toString().equals("minecraft:fishes"))return;
  // Leave the common-fish supply of learned RR lures intact.
  var source=context.getParamOrNull(LootContextParams.THIS_ENTITY);
  if(!context.getQueriedLootTableId().equals(self.getTarget()))return;
  if(!friends.nature.Reel.personal()){
   for(var item:loot){
    var data=item.get(DataComponents.CUSTOM_DATA);
    if(data!=null&&data.copyTag().getCompound("reelrivals").getBoolean("unweighed"))
     net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA,item,t->t.remove("reelrivals"));
   }
  }
  if(source instanceof FishingHook hook&&hook.getPlayerOwner()!=null){
   var lure=hook.getPlayerOwner().getOffhandItem().get(DataComponents.CUSTOM_DATA);
   if(lure!=null&&!lure.copyTag().getCompound("reelrivals").getString("lure").isEmpty()){cir.setReturnValue(loot);return;}
  }
  var result=new ObjectArrayList<ItemStack>();
  for(var item:loot){
   var data=item.get(DataComponents.CUSTOM_DATA);
   boolean special=data!=null&&!FishRules.replaceable(data.copyTag());
   if(!context.getQueriedLootTableId().equals(self.getTarget())||special||friends.nature.FishCatalog.ITEMS.containsKey(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString())||!item.is(self.getItemTag())){result.add(item);continue;}
   var cave=friends.nature.Atlas.underground(context);
   if(!cave.isEmpty())result.add(cave);
   else if(context.getRandom().nextFloat()<self.getChance())result.add(item);
   else result.add(friends.nature.Atlas.select(context,item));
  }
  cir.setReturnValue(result);
 }
}

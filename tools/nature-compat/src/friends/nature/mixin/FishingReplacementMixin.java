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
  if(source instanceof FishingHook hook&&hook.getPlayerOwner()!=null){
   var lure=hook.getPlayerOwner().getOffhandItem().get(DataComponents.CUSTOM_DATA);
   if(lure!=null&&!lure.copyTag().getCompound("reelrivals").getString("lure").isEmpty()){cir.setReturnValue(loot);return;}
  }
  var result=new ObjectArrayList<ItemStack>();
  for(var item:loot){
   var data=item.get(DataComponents.CUSTOM_DATA);
   boolean special=data!=null&&!FishRules.replaceable(data.copyTag());
   if(!context.getQueriedLootTableId().equals(self.getTarget())||special||!item.is(self.getItemTag())||context.getRandom().nextFloat()<self.getChance()){result.add(item);continue;}
   var pick=self.getTables().getRandom(context.getRandom());
   if(pick.isEmpty()){result.add(item);continue;}
   var key=ResourceKey.create(Registries.LOOT_TABLE,pick.get().data());
   var table=context.getLevel().getServer().reloadableRegistries().getLootTable(key);
   var replacement=table.getRandomItems(new LootParams(context.getLevel(),java.util.Map.of(),java.util.Map.of(),context.getLuck()));
   if(replacement.isEmpty())result.add(item);else result.addAll(replacement);
  }
  cir.setReturnValue(result);
 }
}

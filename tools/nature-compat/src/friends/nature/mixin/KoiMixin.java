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
@Mixin(targets="io.github.bonsaistudi0s.crittersandcompanions.neoforge.common.loot.ReplaceItemModifier",remap=false)
abstract class KoiMixin {
 @Inject(method="doApply",at=@At("HEAD"),cancellable=true)
 private void friends$keepPrize(ObjectArrayList<ItemStack> loot,LootContext context,CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir){
  if(loot.isEmpty()||!"minecraft:gameplay/fishing".equals(String.valueOf(context.getQueriedLootTableId())))return;
  var item=loot.get(0);
  var data=item.get(DataComponents.CUSTOM_DATA);
  if(!item.is(net.minecraft.tags.ItemTags.FISHES)||(data!=null&&!FishRules.replaceable(data.copyTag()))
      ||friends.nature.FishCatalog.ITEMS.containsKey(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString()))cir.setReturnValue(loot);
 }
}

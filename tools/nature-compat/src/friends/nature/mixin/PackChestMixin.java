package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import friends.nature.Reel;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.loot.AddTableLootModifier;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=AddTableLootModifier.class,remap=false)
abstract class PackChestMixin {
 @Inject(method="doApply",at=@At("HEAD"),cancellable=true)
 private void friends$skip(ObjectArrayList<ItemStack> items,LootContext ctx,CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir){
  var table=((AddTableLootModifier)(Object)this).table().location();
  boolean packTable=(table.getNamespace().equals("friends_album") && table.getPath().startsWith("chests/"))
      || (table.getNamespace().equals("friends_caves") && table.getPath().equals("chests/album"));
  if(packTable && Reel.noPacks(ctx.getParamOrNull(LootContextParams.THIS_ENTITY)))cir.setReturnValue(items);
 }
}

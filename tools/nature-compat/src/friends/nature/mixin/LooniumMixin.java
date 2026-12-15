package friends.nature.mixin;
import friends.nature.BotaniaRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import velrondevs.botania.common.block.flower.functional.LooniumBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=LooniumBlockEntity.class,remap=false)
abstract class LooniumMixin {
 @Inject(method="pickRandomLootItem",at=@At("RETURN"),cancellable=true)
 private static void friends$loot(ServerLevel world,LootTable table,CallbackInfoReturnable<ItemStack> cir){
  if(!BotaniaRules.renewableLoot(cir.getReturnValue()))cir.setReturnValue(ItemStack.EMPTY);
 }
}

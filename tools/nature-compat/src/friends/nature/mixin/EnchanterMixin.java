package friends.nature.mixin;
import friends.nature.BotaniaRules;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.entity.BlockEntity;
import velrondevs.botania.common.block.block_entity.ManaEnchanterBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=ManaEnchanterBlockEntity.class,remap=false)
abstract class EnchanterMixin {
 @WrapOperation(method="runStage",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;enchant(Lnet/minecraft/core/Holder;I)V"))
 private void friends$consumeBook(ItemStack item,Holder<Enchantment> type,int level,Operation<Void> original){
  if(BotaniaRules.consume((BlockEntity)(Object)this,type,level))original.call(item,type,level);
 }
}

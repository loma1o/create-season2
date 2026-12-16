package friends.nature.mixin;
import friends.nature.Encounters;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Pseudo
@Mixin(targets="tech.alexnijjar.endermanoverhaul.common.items.pearls.SoulPearlItem",remap=false)
abstract class SoulBindMixin {
 @Inject(method="interactLivingEntity",at=@At("HEAD"),cancellable=true,require=1)
 private void friends$bind(ItemStack stack,Player user,LivingEntity target,InteractionHand hand,CallbackInfoReturnable<InteractionResult> ci){
  if(Encounters.protectedTarget(target,user))ci.setReturnValue(InteractionResult.FAIL);
 }
}

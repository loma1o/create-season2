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
@Mixin(targets="tech.alexnijjar.endermanoverhaul.common.entities.projectiles.ThrownSoulPearl",remap=false)
abstract class SoulHitMixin {
 @Shadow private Entity boundEntity;
 @Inject(method="onHit",at=@At("HEAD"),cancellable=true,require=1)
 private void friends$bound(HitResult result,CallbackInfo ci){
  var self=(net.minecraft.world.entity.projectile.Projectile)(Object)this;
  if(!self.level().isClientSide()&&Encounters.protectedTarget(boundEntity,self.getOwner())){
   self.discard();ci.cancel();
  }
 }
}

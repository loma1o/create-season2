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
@Mixin(targets="tech.alexnijjar.endermanoverhaul.common.entities.projectiles.ThrownSummonerPearl",remap=false)
abstract class SummonHitMixin {
 @Redirect(method="onHit",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;teleportTo(DDD)V"),require=1)
 private void friends$pull(Entity entity,double x,double y,double z){
  if(!Encounters.protectedTarget(entity,((net.minecraft.world.entity.projectile.Projectile)(Object)this).getOwner()))entity.teleportTo(x,y,z);
 }
}

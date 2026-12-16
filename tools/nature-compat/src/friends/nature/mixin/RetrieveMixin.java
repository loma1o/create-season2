package friends.nature.mixin;
import friends.nature.Reel;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.scouter.netherdepthsupgrade.entity.entities.LavaFishingBobberEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(value={FishingHook.class,com.teammetallurgy.aquaculture.entity.AquaFishingBobberEntity.class,LavaFishingBobberEntity.class},remap=false)
abstract class RetrieveMixin {
 @WrapMethod(method="retrieve")
 private int friends$retrieve(ItemStack rod,Operation<Integer> op){
  if(((FishingHook)(Object)this).getPlayerOwner() instanceof ServerPlayer p)
   return Reel.retrieve(p,rod,()->op.call(rod));
  return op.call(rod);
 }
}

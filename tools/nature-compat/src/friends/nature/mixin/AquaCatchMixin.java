package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import java.util.List;
import com.teammetallurgy.aquaculture.entity.AquaFishingBobberEntity;
import friends.maritime.FishingCompat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AquaFishingBobberEntity.class,remap=false)
abstract class AquaCatchMixin {
 @Inject(method="spawnLoot",at=@At("HEAD"))
 private void friends$mark(Player angler,List<ItemStack> loot,CallbackInfo ci){
  FishingCompat.caught(angler.getServer(),loot);
 }
}

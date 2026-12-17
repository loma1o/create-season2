package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import com.nethermaw.entity.NethermawEntity;
import com.nethermaw.NethermawConfig;
import java.util.List;

@Mixin(targets="com.nethermaw.entity.NethermawSpawner",remap=false)
abstract class MawMixin {
 @Inject(method="trySpawnNear",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$rare(ServerLevel level,ServerPlayer player,RandomSource random,NethermawConfig config,List<NethermawEntity> nearby,CallbackInfoReturnable<NethermawEntity> ci){
  if(random.nextInt(30)!=0)ci.setReturnValue(null);
 }
}
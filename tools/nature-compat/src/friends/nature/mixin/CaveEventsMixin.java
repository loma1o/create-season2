package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="com.teamabnormals.caverns_and_chasms.core.other.CCEvents",remap=false)
abstract class CaveEventsMixin {
 // Only vanilla creeper replacement and unrelated villager trades.
 @Inject(method={"onLivingSpawn","onVillagerTradesEvent"},at=@At("HEAD"),cancellable=true,require=2)
 private static void friends$keepVanilla(CallbackInfo ci){ci.cancel();}
}

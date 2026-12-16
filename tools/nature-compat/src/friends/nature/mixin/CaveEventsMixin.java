package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="com.teamabnormals.caverns_and_chasms.core.other.CCEvents",remap=false)
abstract class CaveEventsMixin {
 // Keep the native substrate, biome and spawn type tests. Never add an extra spawn.
 @Inject(method="onLivingSpawn",at=@At("HEAD"),cancellable=true)
 private static void friends$rare(net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent event,CallbackInfo ci){
  var e=event.getEntity();
  if(e.getType()!=net.minecraft.world.entity.EntityType.CREEPER||e.level().dimension()!=net.minecraft.world.level.Level.OVERWORLD
      ||event.getY()>60||event.getLevel().canSeeSky(e.blockPosition())
      ||e.getRandom().nextInt(1000)>=friends.nature.CaveRules.creeperPermille(event.getY()))ci.cancel();
 }
 @Inject(method="onVillagerTradesEvent",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$keepVanilla(CallbackInfo ci){ci.cancel();}
}

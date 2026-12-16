package friends.nature.mixin;

import com.titammods.aeronautics_curios_compat.registry.ModKeyBindings;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Client ticks may precede RegisterKeyMappingsEvent during the initial resource reload.
// The original handler, including its typewriter tick, is untouched once registration completes.
@Mixin(targets="com.titammods.aeronautics_curios_compat.event.client.ClientKeyInputHandler",remap=false)
abstract class RemoteKeyMixin {
 @Inject(method="onClientTick",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$waitForRemote(ClientTickEvent.Post event,CallbackInfo ci){
  if(ModKeyBindings.REMOTE_USE==null)ci.cancel();
 }
}

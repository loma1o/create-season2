package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import friends.nature.JoinCache;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import uk.niknik.coedeposits.event.PlayerJoinSyncListener;

@Mixin(value = PlayerJoinSyncListener.class, remap = false)
abstract class DepositLoginMixin {
    @WrapMethod(method = "onPlayerJoin")
    private static void friends$login(PlayerLoggedInEvent event, Operation<Void> original) {
        JoinCache.during(() -> original.call(event));
    }
}

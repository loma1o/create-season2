package friends.nature;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import xaero.pac.common.claims.action.api.ClaimingAction;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.claims.action.listener.api.IClaimActionListenerAPI;
import xaero.pac.common.server.claims.action.listener.override.api.ClaimActionPermissionOverride;
import xaero.pac.common.server.claims.action.listener.override.api.ClaimActionPermissionOverrideType;
import xaero.pac.common.server.claims.api.IServerClaimsManagerAPI;
import xaero.pac.common.server.player.config.PlayerConfig;

/** Pause *new* player land without changing claim limits, saved chunks, party membership or protection. */
@EventBusSubscriber(modid = "friends_nature_compat")
public final class LandAccess implements IClaimActionListenerAPI {
    public static final boolean PAUSED = true;

    @SubscribeEvent
    public static void attach(ServerStartedEvent event) {
        if (PAUSED) OpenPACServerAPI.get(event.getServer()).getServerClaimsManager()
                .getActionListenerManager().register(new LandAccess());
    }

    @Override public String getName() { return "Create Friends"; }

    @Override public ClaimActionPermissionOverride overrideClaimingActionPermission(
            UUID owner, ResourceLocation dimension, int x, int z, ClaimingAction action,
            IServerClaimsManagerAPI claims, ClaimActionPermissionOverride previous, MinecraftServer server) {
        if (action != ClaimingAction.CLAIM || PlayerConfig.SERVER_CLAIM_UUID.equals(owner)) return previous;
        var current = claims.get(dimension, x, z);
        if (current != null && owner.equals(current.getPlayerId())) return previous;
        return new ClaimActionPermissionOverride(ClaimActionPermissionOverrideType.INTERRUPT,
                Component.translatableWithFallback("friends.land.paused", "Новые приваты пока отключены."));
    }

    @Override public void handleSuccessfulClaimingAction(UUID owner, ResourceLocation dimension, int x, int z,
            ClaimingAction action, IServerClaimsManagerAPI claims, MinecraftServer server) {}
}

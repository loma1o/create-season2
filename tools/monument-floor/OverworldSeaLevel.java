package friends.monumentfloor;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod("friends_monument_floor")
public final class OverworldSeaLevel {
    public static int getClientSeaLevel() { return clientSeaLevel; }

    static volatile int clientSeaLevel = 63;

    record SeaLevel(int y) implements CustomPacketPayload {
        static final Type<SeaLevel> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("friends_monument_floor", "sea_level"));
        @Override public Type<SeaLevel> type() { return TYPE; }
    }

    public OverworldSeaLevel(IEventBus modBus) {
        modBus.addListener(this::registerPayload);
        NeoForge.EVENT_BUS.addListener(this::onLogin);
    }

    private void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(SeaLevel.TYPE, ByteBufCodecs.VAR_INT.map(SeaLevel::new, SeaLevel::y),
                (packet, context) -> clientSeaLevel = packet.y());
    }

    private void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var overworld = player.server.overworld();
            PacketDistributor.sendToPlayer(player, new SeaLevel(overworld.getSeaLevel()));
        }
    }
}

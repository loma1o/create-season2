package friends.maritime;

import java.util.concurrent.atomic.AtomicLong;
import me.corvino.aeronauticsdiscovery.util.ChunkLoadingHelper.ChunkBounds;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

/** One non-persistent request per assembly. All access stays on the server thread. */
public final class DiscoveryRegion {
    // LoadChunkStep aborts at 600 ticks. Expiration is a backstop if a queue is discarded.
    private static final TicketType<Long> PREFETCH = TicketType.create("friends_discovery_prefetch", Long::compare, 640);
    private static final AtomicLong IDS = new AtomicLong();
    private final ChunkBounds bounds;
    private Long ticket;

    public DiscoveryRegion(ChunkBounds bounds) {
        this.bounds = bounds;
    }

    public boolean ready(ServerChunkCache source) {
        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                if (source.getChunkNow(x, z) != null) continue;
                if (ticket == null) {
                    ticket = IDS.incrementAndGet();
                    setTickets(source, true);
                }
                return false;
            }
        }
        return true;
    }

    public void close(ServerChunkCache source) {
        if (ticket != null) {
            setTickets(source, false);
            ticket = null;
        }
    }

    private void setTickets(ServerChunkCache source, boolean add) {
        // Radius 0 asks for FULL. Discovery retains ownership of ticking,
        // serialization and final unloading through its own TicketController.
        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                ChunkPos pos = new ChunkPos(x, z);
                if (add) source.addRegionTicket(PREFETCH, pos, 0, ticket);
                else source.removeRegionTicket(PREFETCH, pos, 0, ticket);
            }
        }
    }
}

package friends.nature;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.block.entity.LootrBrushableBlockEntity;

@EventBusSubscriber(value = Dist.CLIENT, modid = "friends_nature_compat")
public final class BrushableParticles {
    // Positions only. A cache entry cannot keep a world or block entity alive.
    private static final java.util.ArrayList<net.minecraft.core.BlockPos> nearby = new java.util.ArrayList<>();
    private static int ttl, cx, cz;
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var level = client.level;
        var player = client.player;
        if (level == null || player == null || client.isPaused() || !level.tickRateManager().runsNormally()) return;
        var center = player.chunkPosition();
        var eye = player.getEyePosition();
        if (ttl-- <= 0 || cx!=center.x || cz!=center.z) {
            ttl=4; cx=center.x; cz=center.z;
            nearby.clear();
            scan(level,center);
        }
        for (int i=0; i<nearby.size(); i++) {
            var pos=nearby.get(i);
            if (pos.distToCenterSqr(eye)>16*16) continue;
            var chunk=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
            if (chunk!=null && chunk.getBlockEntities().get(pos) instanceof LootrBrushableBlockEntity brush
                    && !brush.isRemoved())
                ILootrBlockEntity.ticker(level, pos, brush.getBlockState(), brush);
        }
    }

    private static void scan(net.minecraft.client.multiplayer.ClientLevel level,net.minecraft.world.level.ChunkPos center) {
        for (int x = center.x - 1; x <= center.x + 1; x++) {
            for (int z = center.z - 1; z <= center.z + 1; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entry : chunk.getBlockEntities().values()) {
                    if (!(entry instanceof LootrBrushableBlockEntity brush) || brush.isRemoved()) continue;
                    nearby.add(brush.getBlockPos().immutable());
                }
            }
        }
    }

    private BrushableParticles() {}
}

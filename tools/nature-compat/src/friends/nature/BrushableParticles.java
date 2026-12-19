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
    // No persistent list: chunk unloads, brushing and block replacements are
    // reflected immediately. Chests and their lid animations keep ticking normally.
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var level = client.level;
        var player = client.player;
        if (level == null || player == null || client.isPaused() || !level.tickRateManager().runsNormally()) return;
        var center = player.chunkPosition();
        var eye = player.getEyePosition();
        for (int x = center.x - 1; x <= center.x + 1; x++) {
            for (int z = center.z - 1; z <= center.z + 1; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entry : chunk.getBlockEntities().values()) {
                    if (!(entry instanceof LootrBrushableBlockEntity brush) || brush.isRemoved()) continue;
                    var pos = brush.getBlockPos();
                    if (pos.distToCenterSqr(eye) <= 16 * 16)
                        ILootrBlockEntity.ticker(level, pos, brush.getBlockState(), brush);
                }
            }
        }
    }

    private BrushableParticles() {}
}

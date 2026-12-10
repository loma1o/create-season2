package friends.maritime.mixin;

import dev.throughmud.RutMemory;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RutMemory.class, remap = false)
abstract class RutCleanupMixin {
    @Shadow @Final private Map<Long, LinkedHashSet<BlockPos>> cleanup;
    @Shadow @Final private Set<Long> exactCleanup;
    @Shadow @Final private Map<BlockPos, RutMemory.Entry> entries;

    // Through Mud queues every position on unload and again when reading saved data.
    // Leave rolling ruts in the timed queue. Preserve excavations and manual cleanup.
    @Inject(method = "nextCleanup", at = @At("HEAD"), cancellable = true)
    private void friends$keepTimedRuts(CallbackInfoReturnable<BlockPos> result) {
        int budget = 256;
        var chunks = cleanup.entrySet().iterator();
        while (chunks.hasNext()) {
            var chunk = chunks.next();
            if (exactCleanup.contains(chunk.getKey())) return;
            var positions = chunk.getValue().iterator();
            while (positions.hasNext()) {
                if (budget-- == 0) {
                    result.setReturnValue(null);
                    return;
                }
                var entry = entries.get(positions.next());
                if (entry == null || entry.excavation() || entry.expiry() <= 0) return;
                positions.remove();
            }
            chunks.remove();
        }
    }
}

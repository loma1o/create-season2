package friends.maritime.mixin;

import com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkPosQueue;
import java.util.concurrent.locks.LockSupport;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DH 3.5 peeks before dequeueing. Never spin on an unready head or a saturated pool. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkUpdateQueueManager", remap = false)
abstract class DhQueueBackoffMixin {
    @Shadow @Final public ChunkPosQueue preUpdateQueue;

    // Skip return 0 (empty) and the successful dispatch. The last invoke handles
    // a rejected submission, which is still put back on the queue in 3.5.
    @Inject(method = "tryDispatchReadyChunkUpdate", at = {
        @At(value = "RETURN", ordinal = 1),
        @At(value = "RETURN", ordinal = 2),
        @At(value = "RETURN", ordinal = 3),
        @At(value = "INVOKE",
        target = "Lcom/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkPosQueue;addItem(Lcom/seibel/distanthorizons/core/pos/DhChunkPos;Lcom/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkUpdateData;)V",
        shift = At.Shift.AFTER)}, require = 4, allow = 4)
    private void friends$deferredQueueBackoff(CallbackInfo ci) {
        if (preUpdateQueue.isEmpty()) LockSupport.parkNanos(1_000_000L);
    }
}

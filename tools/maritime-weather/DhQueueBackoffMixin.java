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

/** DH 3.3.3 retries deferred work without sleeping whenever its queue is nonempty. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkUpdateQueueManager", remap = false)
abstract class DhQueueBackoffMixin {
    @Shadow @Final public ChunkPosQueue preUpdateQueue;

    // Only the three deferred paths: debounce, missing executor, rejected submission.
    // Useful submissions and pending pre-updates keep their original throughput.
    @Inject(method = "tryDispatchReadyChunkUpdate", at = @At(value = "INVOKE",
        target = "Lcom/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkPosQueue;addItem(Lcom/seibel/distanthorizons/core/pos/DhChunkPos;Lcom/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkUpdateData;)V",
        shift = At.Shift.AFTER), require = 3, allow = 3)
    private void friends$deferredQueueBackoff(CallbackInfo ci) {
        if (preUpdateQueue.isEmpty()) LockSupport.parkNanos(1_000_000L);
    }
}

package friends.maritime.mixin;

import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Preserve diagnostic counters at debug level without changing the lunar spawn scan. */
@Mixin(value = com.northstar_structures.NorthstarStructures.class, remap = false)
abstract class LunaScanLogMixin {
    @Redirect(method = "spawnLunaWarmAtNearbyAnchors", at = @At(value = "INVOKE",
        target = "Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"))
    private static void friends$empty(Logger log, String message, Object dimension, Object tick) {
        log.debug(message, dimension, tick);
    }

    @Redirect(method = "spawnLunaWarmAtNearbyAnchors", at = @At(value = "INVOKE",
        target = "Lorg/slf4j/Logger;info(Ljava/lang/String;[Ljava/lang/Object;)V"))
    private static void friends$scan(Logger log, String message, Object[] stats) {
        log.debug(message, stats);
    }
}

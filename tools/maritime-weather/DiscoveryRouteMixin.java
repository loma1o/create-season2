package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import friends.maritime.AirRoute;
import me.corvino.aeronauticsdiscovery.event.FlyoverEventScheduler;
import me.corvino.aeronauticsdiscovery.event.SpawnPosition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Limit automatic flyovers to existing terrain. Manual spawns and player aircraft are independent. */
@Mixin(value = FlyoverEventScheduler.class, remap = false)
abstract class DiscoveryRouteMixin {
    @ModifyReturnValue(method = "offsetFromViewDistance", at = @At("RETURN"), require = 1, allow = 1)
    private static int friends$withinView(int original, ServerLevel level) {
        return Math.min(original, AirRoute.radius(level.getServer().getPlayerList().getViewDistance()));
    }

    @Redirect(method = "spawnForPlayer", at = @At(value = "INVOKE",
            target = "Lme/corvino/aeronauticsdiscovery/event/SpawnPosition;noObstaclesInFront(I)Lme/corvino/aeronauticsdiscovery/event/SpawnPosition$Constraint;"),
            require = 1, allow = 1)
    private static SpawnPosition.Constraint friends$loadedRoute(int distance) {
        return (pos, yaw, level) -> AirRoute.clear(pos.getX(), pos.getY(), pos.getZ(), yaw, distance, (x, z) -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            return chunk == null ? Integer.MAX_VALUE : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        });
    }
}

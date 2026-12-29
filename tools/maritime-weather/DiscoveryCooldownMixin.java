package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.WeakHashMap;
import org.spongepowered.asm.mixin.Unique;
import me.corvino.aeronauticsdiscovery.assembly.queue.AssemblyQueue;
import me.corvino.aeronauticsdiscovery.event.FlyoverEventConfig;
import me.corvino.aeronauticsdiscovery.event.MacroChunkTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Discovery 2.4.0. Only periodic flights go through this tracker, not patrols or commands. */
@Mixin(value = MacroChunkTracker.class, remap = false)
abstract class DiscoveryCooldownMixin {
    @Unique private static final Map<ServerLevel, Long> friends$nextFlight = new WeakHashMap<>();

    @Inject(method = "trySpawn", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private static void friends$retry(ServerLevel level, ServerPlayer player, long area,
            Map<UUID, Integer> players, Map<Long, Integer> areas, CallbackInfo ci) {
        long remaining = friends$nextFlight.getOrDefault(level, 0L) - level.getGameTime();
        if (remaining > 0) {
            players.put(player.getUUID(), (int)Math.min(remaining, Integer.MAX_VALUE));
            ci.cancel();
            return;
        }
        // This player is due. An empty registry or unsuitable biome would otherwise reroll every tick.
        // On success Discovery overwrites this with its full, randomized per-player cooldown.
        players.put(player.getUUID(), 3 * 60 * 20);
    }

    // A group of five players should not turn one route into five independent
    // flights. Use Discovery's actual randomized cooldown, only on success.
    @Inject(method = "trySpawn", at = @At("TAIL"), require = 1, allow = 1)
    private static void friends$spaceFlights(ServerLevel level, ServerPlayer player, long area,
            Map<UUID, Integer> players, Map<Long, Integer> areas, CallbackInfo ci) {
        int delay = players.getOrDefault(player.getUUID(), 0);
        if (delay > 0 && areas.containsKey(area)) {
            friends$nextFlight.put(level, level.getGameTime() + delay);
        }
    }

    @WrapOperation(method = "trySpawn", at = @At(value = "INVOKE",
            target = "Lme/corvino/aeronauticsdiscovery/event/FlyoverEventScheduler;spawnForPlayer(Lnet/minecraft/server/level/ServerLevel;Lme/corvino/aeronauticsdiscovery/event/FlyoverEventConfig;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/Random;)V"),
            require = 1, allow = 1)
    private static void friends$checkFlight(ServerLevel level, FlyoverEventConfig config, ServerPlayer player,
            Random random, Operation<Void> original, @Cancellable CallbackInfo ci) {
        // spawnForPlayer returns void even if all five approaches are blocked. Enqueue is synchronous
        // on the server thread. The queue is drained in a separate level event, never during this call.
        AssemblyQueue queue = AssemblyQueue.get(level);
        int before = queue.getEntries().size();
        original.call(level, config, player, random);
        if (queue.getEntries().size() == before) {
            // Keep the short retry, skip the success message and leave this area free for other players.
            ci.cancel();
        }
    }
}

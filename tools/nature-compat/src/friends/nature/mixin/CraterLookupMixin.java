package friends.nature.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.vinlanx.explosionoverhaul.ServerExplosionHandler", remap = false)
abstract class CraterLookupMixin {
    // Explosion Overhaul 0.2.3.0 iterates a Set of unique crater candidates.
    // Only the already filtered vanilla positions can overlap those candidates.
    // Index them once per explosion, preserving the original list and its order.
    @Redirect(method = "onExplosion(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/Explosion;Ljava/util/List;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;contains(Ljava/lang/Object;)Z", ordinal = 0),
            require = 1, allow = 1, remap = false)
    private boolean friends$craterContains(List<BlockPos> blocks, Object pos,
            @Share("craterPositions") LocalRef<Set<BlockPos>> index) {
        if (index.get() == null) index.set(new HashSet<>(blocks));
        return index.get().contains(pos);
    }
}

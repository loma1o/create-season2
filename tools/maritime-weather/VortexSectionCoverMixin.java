package friends.maritime.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.Map;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.maxenonyme.vortexengine.light.LightIndex", remap = false)
abstract class VortexSectionCoverMixin {
    @Shadow static int cover(BlockState state, Map<?, ?> glow) { throw new AssertionError(); }

    // cover returns an unsigned 8-bit mask. Keep results local to this scan and its glow table.
    @Redirect(method = {"collectSolids", "collectParts"}, at = @At(value = "INVOKE",
            target = "Lcom/maxenonyme/vortexengine/light/LightIndex;cover(Lnet/minecraft/world/level/block/state/BlockState;Ljava/util/Map;)I"))
    private static int friends$sectionCover(BlockState state, Map<?, ?> glow,
            @Share("sectionCover") LocalRef<Reference2IntOpenHashMap<BlockState>> memo) {
        var cache = memo.get();
        if (cache == null) {
            cache = new Reference2IntOpenHashMap<>();
            cache.defaultReturnValue(-1);
            memo.set(cache);
        }
        int mask = cache.getInt(state);
        if (mask == -1) {
            mask = cover(state, glow);
            cache.put(state, mask);
        }
        return mask;
    }
}

package friends.nature.mixin;

import friends.nature.LandingArea;
import net.magister.liberanimalium.body.WorldSense;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WorldSense.class, remap = false)
abstract class FaunaLandingMixin {
    @Shadow @Final private Mob self;

    // FAUNA checks only the centre column. Its entire vertical search shares
    // the same horizontal collision footprint. Skip an unavailable candidate
    // before block or collision queries can wait on a pending FULL chunk.
    @Inject(method = "standableNear", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void friends$loadedLanding(BlockPos pos, CallbackInfoReturnable<BlockPos> ci) {
        if (!(self.level() instanceof ServerLevel level)) return;
        AABB box = self.getBoundingBox();
        double dx = pos.getX() + 0.5 - self.getX();
        double dz = pos.getZ() + 0.5 - self.getZ();
        var source = level.getChunkSource();
        if (!LandingArea.loaded(box.minX + dx, box.minZ + dz, box.maxX + dx, box.maxZ + dz,
                (x, z) -> source.getChunkNow(x, z) != null)) ci.setReturnValue(null);
    }
}

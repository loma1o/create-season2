package friends.maritime.mixin;

import friends.maritime.DiscoveryRegion;
import me.corvino.aeronauticsdiscovery.assembly.AssemblyContext;
import me.corvino.aeronauticsdiscovery.assembly.steps.AssemblyStep;
import me.corvino.aeronauticsdiscovery.assembly.steps.LoadChunkStep;
import me.corvino.aeronauticsdiscovery.util.ChunkLoadingHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LoadChunkStep.class, remap = false)
abstract class DiscoveryLoadMixin extends AssemblyStep {
    @Unique private DiscoveryRegion friends$opening;

    // The existing controller calls ServerLevel.getChunk before registering
    // its persistent tickets. Let the existing pipeline wait *before* that call.
    @Inject(method = "build", at = @At("HEAD"), require = 1, allow = 1)
    private void friends$waitForRegion(Sequence steps, CallbackInfo ci) {
        steps.waitUntil(this::friends$ready);
    }

    @Unique private boolean friends$ready(AssemblyContext ctx) {
        if (friends$opening == null) {
            friends$opening = new DiscoveryRegion(ChunkLoadingHelper.calculateChunkBounds(ctx));
        }
        return friends$opening.ready(ctx.level.getChunkSource());
    }

    @Inject(method = "computeBoundsAndForceTickets", at = @At("RETURN"), require = 1, allow = 1)
    private void friends$handover(AssemblyContext ctx, CallbackInfo ci) {
        friends$release(ctx);
    }

    @Inject(method = "onAbort", at = @At("HEAD"), require = 1, allow = 1)
    private void friends$cancel(AssemblyContext ctx, CallbackInfo ci) {
        friends$release(ctx);
    }

    @Unique private void friends$release(AssemblyContext ctx) {
        if (friends$opening != null) {
            friends$opening.close(ctx.level.getChunkSource());
            friends$opening = null;
        }
    }
}

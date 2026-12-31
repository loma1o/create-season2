package friends.maritime.mixin;

import friends.maritime.DhSectionIndex;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderSection.class, remap = false)
abstract class DhSectionIndexMixin {
    @Inject(method = "setLastVisibleFrame", at = @At("TAIL"), require = 1, allow = 1)
    private void friends$visible(int frame, CallbackInfo ci) {
        DhSectionIndex.record((RenderSection)(Object)this, frame);
    }
}

package friends.maritime.mixin;

import java.util.Optional;
import friends.maritime.PanelPerspective;
import net.irisshaders.iris.pipeline.PipelineManager;
import net.irisshaders.iris.pipeline.WorldRenderingPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PipelineManager.class, remap = false)
abstract class PanelPipelineMixin {
    @Shadow private WorldRenderingPipeline pipeline;
    @Unique private WorldRenderingPipeline friends$panelPipeline;

    // Iris creates its vanilla pipeline before preparing the first dimension.
    // Reuse it: constructing another would reset the active terrain vertex format.
    @Inject(method = "<init>", at = @At("RETURN"))
    private void friends$rememberVanilla(CallbackInfo ci) {
        friends$panelPipeline = pipeline;
    }

    @Inject(method = {"preparePipeline", "getPipelineNullable"}, at = @At("HEAD"), cancellable = true)
    private void friends$panelPipeline(CallbackInfoReturnable<WorldRenderingPipeline> ci) {
        if (PanelPerspective.drawingPanel()) ci.setReturnValue(friends$panelPipeline);
    }

    @Inject(method = "getPipeline", at = @At("HEAD"), cancellable = true)
    private void friends$optionalPanelPipeline(CallbackInfoReturnable<Optional<WorldRenderingPipeline>> ci) {
        if (PanelPerspective.drawingPanel()) ci.setReturnValue(Optional.of(friends$panelPipeline));
    }
}

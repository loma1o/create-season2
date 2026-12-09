package friends.maritime.mixin;

import com.maxenonyme.highseas.client.WindVaneRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = WindVaneRenderer.class, remap = false)
abstract class WindVaneRenderMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target =
        "Ldev/engine_room/flywheel/api/visualization/VisualizationManager;supportsVisualization(Lnet/minecraft/world/level/LevelAccessor;)Z"))
    private boolean renderArrowHere(LevelAccessor level) {
        return false;
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/RenderType;entityCutout(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType drawBothSides(ResourceLocation atlas) {
        return RenderType.entityCutoutNoCull(atlas);
    }
}

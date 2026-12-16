package friends.nature.mixin;

import com.caeruleusTait.world.preview.client.gui.widgets.PreviewDisplay;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = PreviewDisplay.class, remap = false)
abstract class PreviewProjectionMixin {
    // World Preview rebuilds an orthographic matrix from the window size.
    // The parent screen may have a different scale or depth range.
    @WrapMethod(method = "renderWidget")
    private void friends$keepProjection(GuiGraphics graphics, int x, int y, float tick, Operation<Void> draw) {
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();
        graphics.flush();
        try {
            draw.call(graphics, x, y, tick);
            graphics.flush();
        } finally {
            RenderSystem.setProjectionMatrix(projection, sorting);
        }
    }
}

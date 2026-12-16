package friends.nature.mixin;

import com.caeruleusTait.world.preview.client.gui.screens.PreviewContainer;
import com.caeruleusTait.world.preview.client.gui.widgets.PreviewDisplay;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PreviewContainer.class, remap = false)
abstract class PreviewOrderMixin {
    @Shadow @Final private List<AbstractWidget> toRender;
    @Shadow @Final private PreviewDisplay previewDisplay;

    // The map occupies its own rectangle. Render the entire toolbar before
    // the map switches to pixel coordinates, keeping the original controls.
    @Inject(method = "<init>", at = @At("RETURN"), require = 1)
    private void friends$mapLast(CallbackInfo ci) {
        if (toRender.remove(previewDisplay)) toRender.add(previewDisplay);
    }
}

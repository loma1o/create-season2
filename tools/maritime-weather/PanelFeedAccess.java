package friends.maritime.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.tonicarter.cameramonitoring.client.render.LiveFeedRenderer$Feed", remap = false)
public interface PanelFeedAccess {
    @Accessor("camera") BlockPos friends$camera();
    @Accessor("target") RenderTarget friends$target();
    @Accessor("everDrawn") void friends$setVisible(boolean visible);
    @Accessor("lastDrawnMillis") void friends$setLastDrawn(long millis);
}

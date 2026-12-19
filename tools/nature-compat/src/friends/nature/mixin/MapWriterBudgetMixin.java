package friends.nature.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import xaero.map.MapProcessor;
import xaero.map.MapWriter;
import xaero.map.gui.GuiMap;

/** Retain the native scan, cursor and layer invalidation. Only scale background budgets. */
@Mixin(value = MapWriter.class, remap = false)
abstract class MapWriterBudgetMixin {
    @Shadow public abstract MapProcessor getMapProcessor();

    @ModifyConstant(method = "onRender", constant = @Constant(intValue = 1500), require = 1, allow = 1)
    private int friends$tileRate(int original) {
        return Minecraft.getInstance().screen instanceof GuiMap || getMapProcessor().isForceFastWritingConfig()
            ? original : 800;
    }

    // Nanoseconds per elapsed millisecond. Xaero always finishes a tile before yielding.
    @ModifyConstant(method = "onRender", constant = @Constant(longValue = 86960L), require = 1, allow = 1)
    private long friends$writerShare(long original) {
        return Minecraft.getInstance().screen instanceof GuiMap ? original : 36000L;
    }
}

package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.throughmud.SoilWorld;
import friends.maritime.BeltSlopeRuts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=SoilWorld.class, remap=false)
abstract class BeltSlopeDepthMixin {
    @ModifyReturnValue(method="rollingDepth", at=@At("RETURN"))
    private static int friends$slopeDepth(int original, int cap, int wheelDepth, double mass, double threshold, boolean belt) {
        return BeltSlopeRuts.depth(original,cap,mass,threshold,belt);
    }
}

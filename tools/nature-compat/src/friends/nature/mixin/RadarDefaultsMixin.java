package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Category defaults only. Players may still opt into portraits or labels. */
@Mixin(targets="xaero.hud.minimap.radar.category.setting.EntityRadarCategorySettings",remap=false)
abstract class RadarDefaultsMixin {
    @ModifyConstant(method="<clinit>",constant=@Constant(doubleValue=1.0,ordinal=0),require=1,allow=1,
            slice=@Slice(from=@At(value="CONSTANT",args="stringValue=icons")))
    private static double friends$dots(double original){return 0.0;}

    @ModifyConstant(method="<clinit>",constant=@Constant(intValue=1,ordinal=0),require=1,allow=1,
            slice=@Slice(from=@At(value="CONSTANT",args="stringValue=displayNameWhenIconFails")))
    private static int friends$noFallback(int original){return 0;}
}

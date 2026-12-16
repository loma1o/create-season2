package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(targets="xaero.hud.minimap.common.config.option.MinimapProfiledConfigOptions",remap=false)
abstract class MapDefaultMixin {
 @ModifyConstant(method="<clinit>",constant=@Constant(intValue=2,ordinal=0),
   slice=@Slice(from=@At(value="CONSTANT",args="stringValue=minimap_auto_cave_mode")))
 private static int friends$off(int original){return 0;}
}

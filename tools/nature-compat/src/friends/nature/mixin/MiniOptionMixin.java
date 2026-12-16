package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.gen.Accessor;
import xaero.lib.common.config.option.ConfigOption;

@Mixin(targets="xaero.lib.client.config.option.ui.ConfigOptionScreenEntry",remap=false)
public interface MiniOptionMixin {
 @Accessor("option") ConfigOption<?> friends$option();
}

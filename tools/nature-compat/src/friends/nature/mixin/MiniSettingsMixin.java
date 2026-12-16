package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import xaero.common.gui.GuiMinimapBlockMapSettings;
import xaero.hud.minimap.common.config.option.MinimapProfiledConfigOptions;
import xaero.lib.client.gui.ISettingEntry;
import java.util.Arrays;

@Mixin(value=GuiMinimapBlockMapSettings.class,remap=false)
abstract class MiniSettingsMixin {
 @WrapOperation(method="<init>",at=@At(value="FIELD",opcode=181,
    target="Lxaero/common/gui/GuiMinimapBlockMapSettings;entries:[Lxaero/lib/client/gui/ISettingEntry;"))
 private void friends$auto(GuiMinimapBlockMapSettings screen,ISettingEntry[] entries,Operation<Void> original){
  var filtered=Arrays.stream(entries).filter(e->!(e instanceof MiniOptionMixin option) ||
    option.friends$option()!=MinimapProfiledConfigOptions.MANUAL_CAVE_MODE_START).toArray(ISettingEntry[]::new);
  original.call(screen,filtered);
 }
}

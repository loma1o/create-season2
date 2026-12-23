package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.irisshaders.iris.gui.element.ShaderPackSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value=ShaderPackSelectionList.ShaderPackEntry.class,remap=false)
abstract class PackLabelsMixin {
    // Change only the drawn label. Iris uses the original filename as its settings key.
    @ModifyExpressionValue(method="render",at=@At(value="FIELD",target="Lnet/irisshaders/iris/gui/element/ShaderPackSelectionList$ShaderPackEntry;packName:Ljava/lang/String;"),require=1)
    private String friends$label(String name) {
        return switch(name) {
            case "MakeUp-UltraFast-9.6b.zip" -> "[Performance] MakeUp 9.6b";
            case "Solstice-v3.1.zip" -> "[Performance] Solstice 3.1";
            case "ComplementaryReimagined_r5.10.zip" -> "[Balanced] Complementary r5.10";
            case "photon_v1.4.zip" -> "[Quality] Photon 1.4";
            case "Solas Shader V3.9.zip" -> "[Quality] Solas 3.9";
            default -> name;
        };
    }
}

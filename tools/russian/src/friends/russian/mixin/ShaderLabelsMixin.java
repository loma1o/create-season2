package friends.russian.mixin;

import friends.russian.Tables;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;
import java.util.Map;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.LanguageMap", remap = false)
abstract class ShaderLabelsMixin {
    @Shadow @Final private Map<String, Map<String, String>> translationMaps;

    @Inject(method = "<init>(Ljava/nio/file/Path;)V", at = @At("RETURN"))
    private void friendsRussian$translate(Path directory, CallbackInfo ci) {
        Tables.addShaderLabels(translationMaps);
    }
}

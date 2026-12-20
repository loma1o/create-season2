package friends.maritime.mixin;

import friends.maritime.PackProfiles;
import java.nio.file.Path;
import net.irisshaders.iris.shaderpack.ShaderPack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value=ShaderPack.class, remap=false)
abstract class PackProfilesMixin {
    @Inject(method="readProperties",at=@At("RETURN"),cancellable=true,require=1)
    private static void friends$profiles(Path root,String name,CallbackInfoReturnable<String> ci) {
        if("shaders.properties".equals(name))ci.setReturnValue(PackProfiles.select(ci.getReturnValue()));
    }
}

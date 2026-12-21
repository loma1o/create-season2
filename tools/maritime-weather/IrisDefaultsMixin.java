package friends.maritime.mixin;

import friends.maritime.PackProfiles;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;
import net.irisshaders.iris.Iris;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value=Iris.class,remap=false)
abstract class IrisDefaultsMixin {
    @Inject(method="tryReadConfigProperties",at=@At("RETURN"),cancellable=true,require=1)
    private static void friends$high(Path path,CallbackInfoReturnable<Optional<Properties>> ci) {
        // Iris returns Optional.of(empty Properties) for a missing file.
        if(ci.getReturnValue().isEmpty() || !ci.getReturnValue().get().isEmpty())return;
        Properties defaults=PackProfiles.fresh(path);
        if(!defaults.isEmpty())ci.setReturnValue(Optional.of(defaults));
    }
}

package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Skip only the recommendation to install Luminous:Tag on login. Do not
// install a shared config over existing Nether spawn and item settings.
@Pseudo
@Mixin(targets="net.mcreator.luminousnether.procedures.LuminousTagReminderProcedure", remap=false)
abstract class LuminousReminderMixin {
    @Inject(method="onPlayerLoggedIn", at=@At("HEAD"), cancellable=true, require=1, allow=1)
    private static void friends$skipInstallHint(CallbackInfo ci) {
        ci.cancel();
    }
}

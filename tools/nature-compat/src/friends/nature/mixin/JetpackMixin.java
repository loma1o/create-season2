package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep old saves readable, but disable thrust even for pre-existing chestplates. */
@Pseudo
@Mixin(targets = {
        "net.mcreator.createstuffadditions.procedures.AndesitePropelerBodyTickEventProcedure",
        "net.mcreator.createstuffadditions.procedures.CopperPropelerBodyTickEventProcedure",
        "net.mcreator.createstuffadditions.procedures.BrassEncasedPropelerBodyTickEventProcedure",
        "net.mcreator.createstuffadditions.procedures.NetheriteJetpackChestplateTickEventProcedure"
}, remap = false)
abstract class JetpackMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void friends$retireJetpack(CallbackInfo ci) {
        ci.cancel();
    }
}

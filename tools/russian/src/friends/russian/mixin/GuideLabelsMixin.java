package friends.russian.mixin;

import friends.russian.Russian;
import friends.russian.Tables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
        "com.rieno.gadgetsandgizmos.lib.documentation.DocumentationSource$Page",
        "com.rieno.gadgetsandgizmos.lib.tutorial.GuidedTutorial",
        "com.rieno.gadgetsandgizmos.lib.tutorial.GuidedTutorial$Step"
}, remap = false)
abstract class GuideLabelsMixin {
    @Inject(method = {"title()Ljava/lang/String;", "body()Ljava/lang/String;"}, at = @At("RETURN"), cancellable = true)
    private void friendsRussian$label(CallbackInfoReturnable<String> ci) {
        if (Russian.active()) ci.setReturnValue(Tables.caption(ci.getReturnValue()));
    }
}

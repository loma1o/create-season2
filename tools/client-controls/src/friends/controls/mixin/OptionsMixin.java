package friends.controls.mixin;

import friends.controls.ClientControls;
import java.io.File;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
abstract class OptionsMixin {
    @Shadow @Final private File optionsFile;
    @Shadow public KeyMapping[] keyMappings;
    @Shadow public abstract void save();
    @Unique private ClientControls.Pending friendsControls$pending;

    // NeoForge calls load(true) on the client thread after RegisterKeyMappingsEvent.
    // The earlier load(false) only knows about vanilla controls.
    @Inject(method = "load(Z)V", at = @At("RETURN"))
    private void friendsControls$load(boolean limited, CallbackInfo ci) {
        if (limited) {
            friendsControls$pending = ClientControls.install(optionsFile.toPath(), keyMappings);
            if (friendsControls$pending != null) save();
            ClientControls.installLayout(optionsFile.toPath(), keyMappings);
        }
    }

    @Inject(method = "save()V", at = @At("RETURN"))
    private void friendsControls$saved(CallbackInfo ci) {
        if (friendsControls$pending != null && friendsControls$pending.recordIfSaved()) {
            friendsControls$pending = null;
        }
    }
}

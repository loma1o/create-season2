package friends.maritime.mixin;

import com.mojang.blaze3d.audio.Channel;
import friends.maritime.BlastSound;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Channel.class, remap = false)
abstract class BlastChannelMixin {
    @Shadow @Final private int source;
    @Unique private final BlastSound friends$blastSound = new BlastSound();

    @Inject(method = "setRelative(Z)V", at = @At("RETURN"))
    private void friends$positional(boolean relative, CallbackInfo ci) {
        friends$blastSound.relative(source, relative);
    }

    @ModifyVariable(method = "setVolume(F)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float friends$gain(float volume) {
        return friends$blastSound.volume(volume);
    }

    // ChannelAccess schedules updateStream for static and streaming voices alike.
    @Inject(method = {"play()V", "updateStream()V"}, at = @At("HEAD"), require = 2)
    private void friends$apply(CallbackInfo ci) {
        friends$blastSound.update(source);
    }

    @Inject(method = "destroy()V", at = @At("HEAD"))
    private void friends$released(CallbackInfo ci) {
        friends$blastSound.close(source);
    }
}

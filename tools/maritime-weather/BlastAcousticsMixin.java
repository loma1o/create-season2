package friends.maritime.mixin;

import com.sonicether.soundphysics.EfxResourceManager;
import com.sonicether.soundphysics.config.EffectiveQualityPolicy;
import friends.maritime.BlastSound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sound Physics: Aeronautics owns the lifetime of each source's direct filter.
 * Use its confirmed ordinary attachment. Multipath leases can be band-pass and
 * must never be treated as low-pass filters. */
@Pseudo
@Mixin(targets = "com.sonicether.soundphysics.EfxResourceManager", remap = false)
abstract class BlastAcousticsMixin {
    @Inject(method = "applyOrdinary(Lcom/sonicether/soundphysics/config/EffectiveQualityPolicy;IJJLcom/sonicether/soundphysics/EfxResourceManager$EnvironmentValues;Z)Lcom/sonicether/soundphysics/EfxResourceManager$ApplyResult;",
            at = @At("RETURN"))
    private void friends$baseFilter(EffectiveQualityPolicy quality, int source, long generation, long epoch,
            EfxResourceManager.EnvironmentValues values, boolean directOnly,
            CallbackInfoReturnable<EfxResourceManager.ApplyResult> ci) {
        var result = ci.getReturnValue();
        if (result != null && result.directAttached() && values != null) {
            BlastSound.environment(source, (EfxResourceManager)(Object)this, result.directFilter(),
                    values.directCutoff(), values.directGain());
        }
    }
}

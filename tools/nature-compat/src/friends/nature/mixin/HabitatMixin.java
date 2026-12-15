package friends.nature.mixin;
import dev.hybridlabs.aquatic.config.HAConfig;
import dev.hybridlabs.aquatic.config.BiomeConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Enforce the pack's worldgen contract without replacing the spawn configuration. */
@Mixin(value=HAConfig.class,remap=false)
abstract class HabitatMixin {
 @Unique private static final BiomeConfig friends$biomes=new BiomeConfig(false,false,false,false,false,false,false,false,false,false,false,false,false,false,false);
 @Inject(method="getBiomeConfig",at=@At("HEAD"),cancellable=true)
 private void friends$keepBiomes(CallbackInfoReturnable<BiomeConfig> cir){cir.setReturnValue(friends$biomes);}
}

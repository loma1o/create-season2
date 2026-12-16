package friends.nature.mixin;

import friends.nature.GravelHint;
import net.minecraft.world.phys.HitResult;
import noobanidus.mods.lootr.common.block.LootrBrushableBlock;
import noobanidus.mods.lootr.common.integration.jade.LootrWailaPlugin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IWailaClientRegistration;

@Mixin(value = LootrWailaPlugin.class, remap = false)
abstract class GravelJadeMixin {
    @Inject(method = "registerClient", at = @At("HEAD"), cancellable = true, require = 1)
    private void friends$registerHint(IWailaClientRegistration registration, CallbackInfo ci) {
        registration.registerBlockComponent(GravelHint.INSTANCE, LootrBrushableBlock.class);
        ci.cancel();
    }

}

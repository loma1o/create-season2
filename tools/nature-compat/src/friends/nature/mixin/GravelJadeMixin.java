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
    @Inject(method = "registerClient", at = @At("RETURN"), require = 1)
    private void friends$registerHint(IWailaClientRegistration registration, CallbackInfo ci) {
        registration.registerBlockComponent(GravelHint.INSTANCE, LootrBrushableBlock.class);
    }

    // Keep the actual Lootr block for Jade until this player has brushed it.
    // Otherwise let Lootr substitute the normal gravel or sand as usual.
    @Inject(method = "lambda$registerClient$0", at = @At("HEAD"), cancellable = true, require = 1)
    private static void friends$showGravel(IWailaClientRegistration registration, HitResult hit,
            Accessor<?> target, Accessor<?> original, CallbackInfoReturnable<Accessor<?>> result) {
        if (target instanceof BlockAccessor block && GravelHint.available(block)) result.setReturnValue(target);
    }
}

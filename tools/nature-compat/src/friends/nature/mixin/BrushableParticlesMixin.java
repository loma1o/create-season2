package friends.nature.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import noobanidus.mods.lootr.common.block.LootrBrushableBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LootrBrushableBlock.class, remap = false)
abstract class BrushableParticlesMixin {
    // Lootr 1.11.38.127 only runs particle logic here on the client. Never remove
    // the integrated server's ticker, scheduled falling or brush progress updates.
    @Inject(method = "getTicker", at = @At("HEAD"), cancellable = true, require = 1)
    private void friends$nearbyParticles(Level level, BlockState state, BlockEntityType<?> type,
            CallbackInfoReturnable<BlockEntityTicker<?>> cir) {
        if (level instanceof ClientLevel) cir.setReturnValue(null);
    }
}

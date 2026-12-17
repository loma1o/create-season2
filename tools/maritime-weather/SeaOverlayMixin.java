package friends.maritime.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import dev.ashok.sablewaves.client.WaveOverlayRenderer;
import dev.ashok.sablewaves.ocean.OceanConditions;
import friends.maritime.ShaderSea;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WaveOverlayRenderer.class, remap = false)
abstract class SeaOverlayMixin {
    @org.spongepowered.asm.mixin.Shadow private double smoothTime;

    @org.spongepowered.asm.mixin.injection.Redirect(method = "render", require = 2,
        at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
            target = "Ldev/ashok/sablewaves/client/WaveOverlayRenderer;smoothTime:D"))
    private void friends$visualTime(WaveOverlayRenderer renderer, double ignored) {
        smoothTime = friends.maritime.WeatherClock.seconds();
    }

    // Anchor the native renderer's bounded water-column scan to sea level from a high shore.
    @ModifyVariable(method = "columnSurface", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int friends$coastalScan(int cameraY, @Local(argsOnly = true) ClientLevel level) {
        return Math.min(cameraY, level.getSeaLevel() + 16);
    }

    // Beach swash uses the first solid top as its launch height. Ice is a lid, not a beach.
    @ModifyArg(method = "columnSurface", index = 4, at = @At(value = "INVOKE",
        target = "Ldev/ashok/sablewaves/client/WaveOverlayRenderer$Column;<init>(FIFFFJ)V"))
    private float friends$excludeFrozenSurface(float groundY, @Local(argsOnly = true) ClientLevel level,
            @Local(argsOnly = true, ordinal = 0) int x, @Local(argsOnly = true, ordinal = 1) int z) {
        if (!Float.isFinite(groundY)) return groundY;
        BlockPos top = new BlockPos(x, (int) groundY - 1, z);
        BlockState state = level.getBlockState(top);
        if (state.is(Blocks.SNOW)) state = level.getBlockState(top.below());
        return state.is(BlockTags.ICE) || state.is(Blocks.FROSTED_ICE) ? Float.NaN : groundY;
    }

    @ModifyReturnValue(method = "shape", at = @At("RETURN"))
    private static double friends$visualAmplitude(double height) {
        return height * 0.85;
    }

    // The local vanilla boat controller consumes this via ClientBoatOwner.
    @Inject(method = "activeOcean", at = @At("HEAD"), cancellable = true)
    private static void friends$physicalSurface(CallbackInfoReturnable<OceanConditions> ci) {
        if (ModList.get().isLoaded("iris") && ShaderSea.replacesOverlay()) ci.setReturnValue(ShaderSea.activeOcean());
    }

    @Inject(method = "onRenderStage", at = @At("HEAD"), cancellable = true)
    private void friends$oneSurface(RenderLevelStageEvent event, CallbackInfo ci) {
        if (ModList.get().isLoaded("iris") && ShaderSea.replacesOverlay()) ci.cancel();
    }
}

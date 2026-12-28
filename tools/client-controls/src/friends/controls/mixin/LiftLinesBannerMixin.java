package friends.controls.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.blorbee.liftlines.CreateLiftLinesClient", remap = false)
abstract class LiftLinesBannerMixin {
    // Lift Lines 1.0.0 pauses the banner on every tick outside the creative inventory.
    // Even pausing looks up a GUI sprite. The next normal tick will retry it after loading.
    @WrapWithCondition(method = "onClientTick(Lnet/neoforged/neoforge/client/event/ClientTickEvent$Post;)V",
            at = @At(value = "INVOKE",
                    target = "Ldev/simulated_team/simulated/registrate/simulated_tab/SimulatedCreativeTab;setPlaying(Lnet/minecraft/resources/ResourceLocation;Z)V"),
            require = 1, allow = 1)
    private static boolean friendsControls$bannerReady(ResourceLocation banner, boolean playing) {
        Minecraft client = Minecraft.getInstance();
        return client.isGameLoadFinished() && !(client.getOverlay() instanceof LoadingOverlay);
    }
}

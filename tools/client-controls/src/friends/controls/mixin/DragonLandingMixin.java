package friends.controls.mixin;

import net.magister.liberanimalium.chassis.FaunaCreature;
import net.magister.liberanimalium.body.locomotion.Motor;
import net.magister.liberanimalium.ride.client.RideKeys;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reuse crouch only after landing. FAUNA reads crouch to fold wings and dive. */
@Pseudo
@Mixin(targets = "net.magister.liberanimalium.ride.client.RideClientEvents", remap = false)
abstract class DragonLandingMixin {
    @Inject(method = "onKeyInput(IIII)V", at = @At("HEAD"), allow = 1)
    private static void friendsControls$landed(int key, int scan, int action, int mods, CallbackInfo ci) {
        if (key != GLFW.GLFW_KEY_LEFT_SHIFT || action != GLFW.GLFW_PRESS
                || (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0) return;
        var client = Minecraft.getInstance();
        if (client.screen != null || client.getOverlay() != null || client.player == null
                || !(client.player.getVehicle() instanceof FaunaCreature animal)
                || Motor.of(animal).flying() || !animal.onGround() || animal.isInWaterOrBubble() || animal.isInLava()) return;

        var sneak = client.options.keyShift;
        var exit = RideKeys.of(animal).dismount();
        if (exit == null || !exit.getName().equals("key.bookofdragons.dismount")
                || !exit.isDefault() || exit.getKeyModifier() != KeyModifier.ALT
                || exit.getKey().getValue() != GLFW.GLFW_KEY_G
                || !sneak.isDefault() || !sneak.matches(key, scan)) return;
        for (var other : client.options.keyMappings) {
            if (other != sneak && !other.isDefault() && other.matches(key, scan)) return;
        }
        // Queue one click for the mount's own handler in this event. Never dispatch
        // a synthetic physical key, interfere with G, or send a second network packet.
        var access = (DefaultKeyAccess) (Object) exit;
        if (access.friendsControls$queued() == 0) access.friendsControls$setQueued(1);
    }
}

package friends.controls.mixin;

import com.simibubi.create.AllKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.client.event.InputEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.player.ClientInputEvents", remap = false)
abstract class ToolScrollMixin {
    @Inject(method = "clientMouseScrolled", at = @At("HEAD"), cancellable = true)
    private static void friendsControls$toolScroll(InputEvent.MouseScrollingEvent event, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.screen != null || client.player == null || !AllKeys.TOOL_MENU.isPressed()) return;
        var id = BuiltInRegistries.ITEM.getKey(client.player.getMainHandItem().getItem());
        if (id.getNamespace().equals("bits_n_tracks")
                && (id.getPath().equals("cog_alignment_lever") || id.getPath().equals("suspension_tool"))) {
            // Skip just the spell listener. Do not cancel the underlying scroll event.
            ci.cancel();
        }
    }
}

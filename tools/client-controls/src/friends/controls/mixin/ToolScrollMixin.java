package friends.controls.mixin;

import com.simibubi.create.AllKeys;
import com.simibubi.create.CreateClient;
import friends.controls.ContextKeys;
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
        if (client.screen != null || client.player == null || event.getScrollDeltaY() == 0) return;
        if (event.isCanceled()) { ci.cancel(); return; }
        if (ContextKeys.remoteControl()) { ci.cancel(); return; }
        var schematics = CreateClient.SCHEMATIC_HANDLER;
        if (schematics != null && schematics.isActive() && schematics.getActiveSchematicItem() == client.player.getMainHandItem()) {
            var selection = ((SchematicSelectionAccess) (Object) schematics).friendsControls$selection();
            if (selection != null && selection.focused) { ci.cancel(); return; }
        }
        var id = BuiltInRegistries.ITEM.getKey(client.player.getMainHandItem().getItem());
        if (client.level != null && id.getNamespace().equals("create") && id.getPath().equals("schematic_and_quill") && AllKeys.ctrlDown()) { ci.cancel(); return; }
        if (!AllKeys.TOOL_MENU.isPressed()) return;
        if (id.getNamespace().equals("bits_n_tracks")
                && (id.getPath().equals("cog_alignment_lever") || id.getPath().equals("suspension_tool"))) {
            // Skip just the spell listener. Do not cancel the underlying scroll event.
            ci.cancel();
        }
    }
}

package friends.nature.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import friends.nature.ExplosionSheets;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.vinlanx.explosionoverhaul.client.ExplosionTextureManager", remap = false)
abstract class ExplosionSheetMixin {
    @Shadow @Final private Map<Integer, ResourceLocation> resourceLocations;

    // The pinned particle renderer reads only the location. The game's file-backed texture
    // releases its staging image after upload. EO.clear() still releases the registered id.
    @Inject(method = "loadTexture(ILjava/lang/String;)V", at = @At("HEAD"), cancellable = true,
            require = 0, allow = 1)
    private void friends$uploadStatic(int index, String file, CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread() || Boolean.getBoolean("friends.dynamicExplosionSheets")
                || !ExplosionSheets.matches(index, file)) return;
        var client = Minecraft.getInstance();
        var source = ResourceLocation.fromNamespaceAndPath("explosionoverhaul", "explosions/" + file);
        var resources = client.getResourceManager();
        if (resources == null || resources.getResource(source)
                .filter(resource -> "mod/explosionoverhaul".equals(resource.sourcePackId())).isEmpty()) return;
        var textures = client.getTextureManager();
        // Never take ownership of an entry another renderer registered first.
        if (textures.getTexture(source, null) != null) return;
        var sheet = textures.getTexture(source);
        if (sheet instanceof SimpleTexture && textures.getTexture(source, null) == sheet) {
            resourceLocations.put(index, source);
            ci.cancel();
        }
    }
}

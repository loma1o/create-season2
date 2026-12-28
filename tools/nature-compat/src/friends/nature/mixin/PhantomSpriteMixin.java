package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.railwayteam.railways.content.custom_tracks.phantom.PhantomSpriteManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PhantomSpriteManager.class, remap = false)
abstract class PhantomSpriteMixin {
    // A worker registers the sprite in its constructor, before it has mipmaps
    // or an upload position. Check the actual reference that renderTick uses,
    // not the map at method entry, which can change during a resource reload.
    @ModifyExpressionValue(method = "renderTick()V", at = @At(value = "INVOKE",
            target = "Ljava/lang/ref/WeakReference;get()Ljava/lang/Object;"), require = 1, allow = 1)
    private static Object friends$publishedSprite(Object value) {
        if (!(value instanceof SpriteContents contents)) return value;
        var manager = Minecraft.getInstance().getModelManager();
        var atlas = manager == null ? null : manager.getAtlas(InventoryMenu.BLOCK_ATLAS);
        var tile = atlas == null ? null : atlas.getTextures().get(contents.name());
        return tile != null && tile.contents() == contents ? contents : null;
    }
}

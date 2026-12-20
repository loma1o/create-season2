package friends.nature.mixin;

import friends.nature.ChestAtlasSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

@Pseudo
@Mixin(targets = "org.betterx.bclib.client.BCLibClient", remap = false)
abstract class ChestAtlasMixin {
    // 21.0.31 adds a global entity/chest scan to the block atlas after the first load.
    @ModifyArg(method = "onClientSetup(Lnet/neoforged/fml/event/lifecycle/FMLClientSetupEvent;)V",
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=entity/chest"),
                           to = @At(value = "CONSTANT", args = "stringValue=blocks")),
            at = @At(value = "INVOKE", target = "Lorg/betterx/bclib/client/textures/AtlasSetManager;addSource(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/renderer/texture/atlas/SpriteSource;)V"),
            index = 1, require = 0, allow = 1)
    private static SpriteSource friends$skipDuplicateChests(SpriteSource source) {
        return Boolean.getBoolean("friends.legacyChestAtlas") ? source : new ChestAtlasSource(source);
    }
}

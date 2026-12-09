package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.sublevel.render.fancy.SubLevelMeshBuilder;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SubLevelMeshBuilder.class, remap = false)
abstract class FancyGlassLayerMixin {
    @ModifyExpressionValue(method = "compile", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/ItemBlockRenderTypes;getChunkRenderType(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType friends$shipGlass(RenderType layer, @Local(ordinal = 0) BlockState state) {
        return layer == RenderType.translucent() && (state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE)) ? RenderType.cutout() : layer;
    }
}

package friends.maritime.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = SectionCompiler.class, remap = false)
abstract class ShipGlassLayerMixin {
    // Change the destination buffer only. The baked model still receives its requested layer.
    // NeoForge's four-argument overload only delegates. Renderer mods can replace the five-argument body.
    @ModifyArg(method = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;"
        + "Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;"
        + "Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;", require = 0, expect = 0,
        at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/client/renderer/chunk/SectionCompiler;getOrBeginLayer(Ljava/util/Map;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/BufferBuilder;"), index = 2)
    private RenderType friends$shipGlass(RenderType layer, @Local BlockState state, @Local(argsOnly = true) SectionPos section) {
        if (layer != RenderType.translucent() || !(state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE))) return layer;
        var level = Minecraft.getInstance().level;
        var plots = level == null ? null : SubLevelContainer.getContainer(level);
        return plots != null && plots.inBounds(section.chunk()) ? RenderType.cutout() : layer;
    }
}

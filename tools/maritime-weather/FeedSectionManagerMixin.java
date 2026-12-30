package friends.maritime.mixin;

import friends.maritime.CameraFeedPass;
import friends.maritime.FeedSectionCollector;
import friends.maritime.FeedTerrainAccess;
import it.unimi.dsi.fastutil.longs.Long2ReferenceMap;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import net.caffeinemc.mods.sodium.client.render.chunk.tree.RemovableMultiForest;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = RenderSectionManager.class, remap = false)
abstract class FeedSectionManagerMixin implements FeedTerrainAccess {
    @Shadow @Final private Long2ReferenceMap<RenderSection> sectionByPosition;
    @Shadow @Final private RemovableMultiForest renderableSectionTree;
    @Shadow private SortedRenderLists renderLists;
    @Shadow private int lastUpdatedFrame;

    @Override public java.util.Collection<RenderSection> friends$sections() {return sectionByPosition.values();}
    @Override public int friends$lastVisibleFrame() {return lastUpdatedFrame;}

    @Override public void friends$prepareFeedTerrain(Viewport viewport) {
        var collector = new FeedSectionCollector(sectionByPosition);
        var previous = renderLists;
        CameraFeedPass.onExit(() -> {
            renderLists = previous;
            collector.finish();
        });
        renderableSectionTree.prepareForTraversal();
        renderableSectionTree.traverse(collector, viewport, Minecraft.getInstance().gameRenderer.getRenderDistance());
        renderLists = collector.createRenderLists(viewport);
    }
}

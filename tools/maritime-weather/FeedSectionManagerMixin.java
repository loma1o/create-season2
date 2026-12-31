package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import friends.maritime.CameraFeedPass;
import friends.maritime.DhSectionIndex;
import friends.maritime.FeedSectionCollector;
import friends.maritime.FeedTerrainAccess;
import it.unimi.dsi.fastutil.longs.Long2ReferenceMap;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import net.caffeinemc.mods.sodium.client.render.chunk.tree.RemovableMultiForest;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = RenderSectionManager.class, remap = false)
abstract class FeedSectionManagerMixin implements FeedTerrainAccess {
    @Shadow @Final private Long2ReferenceMap<RenderSection> sectionByPosition;
    @Shadow @Final private RemovableMultiForest renderableSectionTree;
    @Shadow private SortedRenderLists renderLists;
    @Shadow private int lastUpdatedFrame;

    @Unique private final DhSectionIndex friends$dhSections = new DhSectionIndex();

    @WrapMethod(method = "update")
    private void friends$trackVisible(Camera camera, Viewport viewport, boolean spectator, Operation<Void> original) {
        var iris = IrisApi.getInstance();
        boolean capture = !CameraFeedPass.active() && iris.isShaderPackInUse() && !iris.isRenderingShadowPass();
        var previous = friends$dhSections.begin(lastUpdatedFrame + 1, capture);
        try {
            original.call(camera, viewport, spectator);
            friends$dhSections.commit(lastUpdatedFrame);
        } finally {
            DhSectionIndex.restore(previous);
        }
    }

    @Override public java.util.Collection<RenderSection> friends$sections() {
        return friends$dhSections.sections(lastUpdatedFrame, sectionByPosition.values());
    }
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

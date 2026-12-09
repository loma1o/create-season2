package friends.maritime;

import it.unimi.dsi.fastutil.longs.Long2ReferenceMap;
import java.util.IdentityHashMap;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.TaskQueueType;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.TreeSectionCollector;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import net.minecraft.core.SectionPos;

public final class FeedSectionCollector extends TreeSectionCollector {
    private final Long2ReferenceMap<RenderSection> sections;
    private final IdentityHashMap<RenderRegion, ChunkRenderList> byRegion = new IdentityHashMap<>();

    public FeedSectionCollector(Long2ReferenceMap<RenderSection> sections) {
        super(1, TaskQueueType.ALWAYS_DEFER, TaskQueueType.ALWAYS_DEFER, sections);
        this.sections = sections;
    }

    @Override public void visit(int x, int y, int z) {
        var section = sections.get(SectionPos.asLong(x, y, z));
        if (section == null || section.getFlags() == 0) return;
        var list = byRegion.computeIfAbsent(section.getRegion(), region -> {
            region.clearAllCachedBatches();
            var own = new ChunkRenderList(region);
            own.reset(1, true);
            getUnsortedRenderLists().add(own);
            return own;
        });
        list.add(section.getSectionIndex(), section.getFlags());
    }

    public void finish() {
        byRegion.keySet().forEach(RenderRegion::clearAllCachedBatches);
    }
}

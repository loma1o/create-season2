package friends.maritime;

import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;

public interface FeedTerrainAccess {
    void friends$prepareFeedTerrain(Viewport viewport);
    java.util.Collection<net.caffeinemc.mods.sodium.client.render.chunk.RenderSection> friends$sections();
    int friends$lastVisibleFrame();
}

package friends.maritime;

import com.seibel.distanthorizons.api.enums.rendering.EDhApiTerrainRenderPass;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiTerrainBufferContainer;
import com.seibel.distanthorizons.api.objects.util.IDhApiReadOnlyList;

/** Keeps DH's near-to-far order so the transparent pass can walk it backwards.
 * No GL calls, cached container references or modifications to the shared list. */
public final class DhPassBuffers implements IDhApiReadOnlyList<IDhApiTerrainBufferContainer> {
    private final IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> source;
    private final int[] indices;
    private int count;

    private DhPassBuffers(IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> source, int firstHole) {
        this.source = source;
        indices = new int[source.size()];
        for (int i = 0; i < firstHole; i++) indices[i] = i;
        count = firstHole;
    }

    public static IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> forPass(
            IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> list, EDhApiTerrainRenderPass pass) {
        if (list == null) return null;
        DhPassBuffers filtered = null;
        for (int i = 0, n = list.size(); i < n; i++) {
            var c = list.get(i);
            var vertices = pass == EDhApiTerrainRenderPass.TRANSPARENT ? c.getVboTransparentWrappers()
                    : pass == EDhApiTerrainRenderPass.OPAQUE_WITHOUT_SSAO ? c.getVboWithoutSsaoWrappers()
                    : c.getVboOpaqueWrappers();
            if (vertices == null || vertices.length == 0) {
                if (filtered == null) filtered = new DhPassBuffers(list, i);
            } else if (filtered != null) {
                filtered.indices[filtered.count++] = i;
            }
        }
        return filtered == null ? list : filtered;
    }

    @Override public int size() { return count; }
    @Override public IDhApiTerrainBufferContainer get(int index) { return source.get(indices[index]); }
}

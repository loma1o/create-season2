package friends.maritime;

import java.util.ArrayList;
import java.util.Collection;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;

/** Sodium 0.8.15 stamps sections as it visits the graph, including empty cells and
 * the frontier. Its draw list alone has neither. The stamp list is local to one
 * manager. DhReadyMask still checks visible frame, build and disposal after uploads. */
public final class DhSectionIndex {
    // All updates and setLastVisibleFrame calls run on the render thread.
    private static DhSectionIndex collecting;
    private final ArrayList<RenderSection> candidates = new ArrayList<>();
    private int frame;
    private boolean complete;

    public DhSectionIndex begin(int nextFrame, boolean capture) {
        var previous = collecting;
        complete = false;
        frame = nextFrame;
        candidates.clear();
        // -1 is the initial unvisited value. Use the full scan on counter wrap.
        collecting = capture && nextFrame > 0 ? this : null;
        return previous;
    }

    public static void record(RenderSection section, int stamp) {
        var active = collecting;
        if (active != null && stamp == active.frame) active.candidates.add(section);
    }

    public void commit(int currentFrame) {
        // Without any observed stamps prefer the full path, even on an empty graph.
        complete = collecting == this && frame == currentFrame && !candidates.isEmpty();
    }

    public static void restore(DhSectionIndex previous) {
        collecting = previous;
    }

    public Collection<RenderSection> sections(int visibleFrame, Collection<RenderSection> fallback) {
        return complete && visibleFrame == frame ? candidates : fallback;
    }
}

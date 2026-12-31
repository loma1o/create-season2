import friends.maritime.DhSectionIndex;
import java.util.List;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;

public final class DhSectionIndexCheck {
    private static void check(boolean value, String test) {
        if (!value) throw new AssertionError(test);
    }

    public static void main(String[] args) {
        var a = new RenderSection(null, 0, -16, 0);
        var b = new RenderSection(null, -12, 12, 7);
        var c = new RenderSection(null, 3, 5, 6);
        var all = List.of(a, b, c);
        var primary = new DhSectionIndex();
        var secondary = new DhSectionIndex();
        check(primary.sections(0, all) == all, "before first update");
        var first = primary.begin(8, true);
        try {
            DhSectionIndex.record(a, 8);
            DhSectionIndex.record(b, 7);
            var prior = secondary.begin(9, true);
            try {
                DhSectionIndex.record(b, 9);
                secondary.commit(9);
            } finally { DhSectionIndex.restore(prior); }
            DhSectionIndex.record(c, 8);
            check(primary.sections(8, all) == all, "partial traversal");
            primary.commit(8);
        } finally { DhSectionIndex.restore(first); }
        DhSectionIndex.record(b, 8);
        check(primary.sections(8, all).equals(List.of(a,c)), "stamps and restoration");
        check(secondary.sections(9, all).equals(List.of(b)), "independent renderers");
        check(primary.sections(9, all) == all, "unexpected frame");
        for (int frame : new int[]{10, 11, 12, 13, 0, -1, Integer.MIN_VALUE}) {
            var prior = primary.begin(frame, frame != 10);
            try {
                if (frame != 11) DhSectionIndex.record(b, frame);
                if (frame != 13) primary.commit(frame == 12 ? 13 : frame);
            } finally { DhSectionIndex.restore(prior); }
            check(primary.sections(frame, all) == all, "fallback for frame " + frame);
        }
        var prior = primary.begin(14, true);
        try {
            DhSectionIndex.record(b, 14);
            primary.commit(14);
        } finally { DhSectionIndex.restore(prior); }
        check(primary.sections(14, all).equals(List.of(b)), "no stale entries");
        System.out.println("PASS: DH section stamps, nested updates, full fallback, no stale entries");
    }
}

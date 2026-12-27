package friends.nature;

/** JDK 21, run with assertions. No Minecraft classes needed. */
public final class InventoryLayoutTest {
    public static void main(String[] args) {
        int cases = 0;
        for (int w = 320; w <= 1280; w++) {
            for (int h : new int[]{240, 276, 360, 472, 540, 720}) {
                for (boolean open : new boolean[]{false, true}) {
                    int left = open && w >= 379 ? 177 + (w - 376) / 2 : (w - 176) / 2;
                    for (int ops : new int[]{0, 1, 3, 4}) {
                        for (int rows : new int[]{3, 5, 6, 7}) {
                            InventoryLayout p = InventoryLayout.fit(w, h, left, (h - 166) / 2, open, ops, rows);
                            var f = p.frame();
                            cases++;
                            if (p.bookOnly()) {
                                assert open && w < 456;
                                assert p.cell(0).equals(new InventoryLayout.Box(left + 104, (h - 166) / 2 + 61, 20, 18));
                                continue;
                            }
                            assert f.x() >= 0 && f.y() >= 0 && f.y() + f.h() <= h - 24;
                            assert f.x() + f.w() <= (open ? (w - 147) / 2 - 120 : left - 24);
                            assert !f.contains(f.x() + f.w(), f.y());
                            assert !f.contains(f.x(), f.y() + f.h());
                            if (w >= (open ? 588 : 424)) assert p.labels();
                            for (int i = 0; i < ops + rows; i++) {
                                var b = p.cell(i);
                                assert b.w() >= 18 && b.h() >= 17;
                                assert f.contains(b.x(), b.y()) && f.contains(b.x()+b.w()-1, b.y()+b.h()-1);
                                if (p.labels() && i < ops) assert b.y() == p.cell(0).y();
                                if (p.labels() && i >= ops) assert b.w() >= 86;
                                if (ops > 0) assert i < ops ? b.y() + b.h() <= p.separatorY() : b.y() > p.separatorY();
                                if (i > 0) {
                                    var prev = p.cell(i - 1);
                                    assert b.y() >= prev.y() + prev.h() || b.x() >= prev.x() + prev.w();
                                }
                            }
                        }
                    }
                }
            }
        }
        System.out.println("Inventory panel geometry passed " + cases + " combinations");
    }
}

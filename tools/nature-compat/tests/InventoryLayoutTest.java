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
                            InventoryLayout p = InventoryLayout.fit(w, h, left, open, ops, rows);
                            var f = p.frame();
                            cases++;
                            if (p.hidden()) {
                                assert open && w < 437;
                                assert f.w() == 0 && f.h() == 0 && !f.contains(0, 0);
                                continue;
                            }
                            assert !open || w >= 437;
                            assert f.w() <= 92;
                            if (!open && w == 853 && h == 472 && (rows == 5 || rows == 6) && (ops == 0 || ops == 4)) {
                                assert f.w() == 92 && f.h() == 4 + rows * 16 + (ops == 0 ? 0 : 19);
                            }
                            assert !f.contains(left + 104, h / 2 - 22);
                            assert f.x() >= 0 && f.y() >= 0 && f.y() + f.h() <= h - 24;
                            assert f.x() + f.w() <= (open ? (w - 147) / 2 - 120 : left - 24);
                            assert !f.contains(f.x() + f.w(), f.y());
                            assert !f.contains(f.x(), f.y() + f.h());
                            assert p.labels() == (w >= (open ? 573 : 410));
                            for (int i = 0; i < ops + rows; i++) {
                                var b = p.cell(i);
                                assert b.w() >= 16 && b.h() >= 15;
                                assert f.contains(b.x(), b.y()) && f.contains(b.x()+b.w()-1, b.y()+b.h()-1);
                                if (p.labels() && i < ops) assert b.y() == p.cell(0).y();
                                if (p.labels() && i >= ops) assert b.w() >= 84;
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

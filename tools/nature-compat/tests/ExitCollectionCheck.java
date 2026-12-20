package friends.nature;

import static friends.nature.ExitCollection.Decision.*;

public final class ExitCollectionCheck {
    private static final long G = 1L << 30;

    private static ExitCollection closing() {
        ExitCollection gate = new ExitCollection();
        gate.opened(true);
        gate.leaving(50);
        gate.start(100, 7);
        return gate;
    }

    private static ExitCollection after(long observed, long count) {
        ExitCollection gate = closing();
        assert !gate.complete(1400, observed, count, 5*G, 8*G);
        return gate;
    }

    public static void main(String[] args) {
        ExitCollection remote = new ExitCollection();
        remote.leaving(30);
        remote.start(100, 7);
        assert remote.request(110, 4*G, 8*G) == RUN;
        assert !remote.complete(1400, 1300, 8, 4*G, 8*G);
        assert remote.request(1500, 4*G, 8*G) == RUN;

        ExitCollection gate = after(1300, 7);
        assert gate.request(1500, 6*G, 8*G) == REUSE;
        assert gate.request(1501, 6*G, 8*G) == RUN;
        assert after(99, 7).request(1500, 4*G, 8*G) == RUN;
        assert after(1401, 7).request(1500, 4*G, 8*G) == RUN;
        assert after(1300, 8).request(6301, 4*G, 8*G) == RUN;
        assert after(1300, 7).request(1299, 4*G, 8*G) == RUN;
        assert after(1300, 7).request(1500, 6*G+1, 8*G) == RUN;
        assert after(1300, 7).request(1500, 3*G, 4*G) == RUN;
        assert after(1300, 7).request(1500, G, 0) == RUN;
        assert after(-1, 8).request(1500, 5*G, 8*G) == REUSE;
        gate = after(1300, 8);
        gate.opened(false);
        assert gate.request(1401, 4*G, 8*G) == RUN;
        gate.opened(true);
        assert gate.request(1500, 4*G, 8*G) == RUN;

        // DH finishes while the server is still saving.
        gate.leaving(1600);
        assert gate.request(1650, 7*G, 8*G) == DEFER;
        assert gate.request(1651, 7*G, 8*G) == RUN;
        gate.start(4700, 9);
        assert !gate.complete(6020, 6000, 10, 5*G, 8*G);
        assert gate.request(6030, 5*G, 8*G) == RUN;

        // DH reaches the request between G1 collection and Windows working-set trimming.
        gate = closing();
        assert gate.request(1300, 5*G, 8*G) == DEFER;
        assert !gate.complete(1400, -1, 8, 5*G, 8*G);
        assert gate.request(1500, 5*G, 8*G) == RUN;

        gate = closing();
        assert gate.request(200, 4*G, 8*G) == DEFER;
        assert gate.complete(1500, -1, -1, 5*G, 8*G);
        assert !gate.complete(1501, -1, -1, 5*G, 8*G);
        gate = closing();
        assert gate.request(200, 4*G, 8*G) == DEFER;
        assert gate.complete(1500, 1400, 8, 7*G, 8*G);
        assert closing().request(5200, 4*G, 8*G) == RUN;
        assert closing().request(1500, 8*G-1, 8*G) == RUN;
        assert closing().request(1500, -1, 8*G) == RUN;
        System.out.println("Exit collection: order, counter, expiry, low memory and fallback checks passed.");
    }
}

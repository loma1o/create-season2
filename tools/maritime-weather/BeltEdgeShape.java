package friends.maritime;

public final class BeltEdgeShape {
    private BeltEdgeShape() {}
    public static boolean exposed(double neighbourTop, int top) {
        return Double.isFinite(neighbourTop) && neighbourTop <= (top-6)/16.0;
    }
    // Bits: west, east, north, south. Distances are in the native 3x3 patch grid.
    public static int depth(int incoming, int cap, int x, int z, int edges) {
        if (edges == 0 || incoming <= 0 || cap <= 0) return incoming;
        int base=Math.min(incoming,2), distance=2;
        if ((edges&1)!=0) distance=Math.min(distance,x);
        if ((edges&2)!=0) distance=Math.min(distance,2-x);
        if ((edges&4)!=0) distance=Math.min(distance,z);
        if ((edges&8)!=0) distance=Math.min(distance,2-z);
        return Math.min(cap, base+(int)Math.round((cap-base)*(2-distance)/2.0));
    }
}

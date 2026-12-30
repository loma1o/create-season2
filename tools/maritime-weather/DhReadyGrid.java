package friends.maritime;

public final class DhReadyGrid {
    public static final int SIDE = 65, RADIUS = 32, MIN_Y = -32, HEIGHT = 128, LAYERS = HEIGHT / 32;
    public static final int PIXELS = SIDE * SIDE * LAYERS;

    private DhReadyGrid() {}

    public static int index(int x, int y, int z, int centerX, int centerZ) {
        if (y < MIN_Y || y >= MIN_Y + HEIGHT
                || Math.abs((long)x-centerX)>RADIUS || Math.abs((long)z-centerZ)>RADIUS) return -1;
        return Math.floorMod(x,SIDE) + SIDE * (Math.floorMod(z,SIDE) + SIDE*((y-MIN_Y)/32));
    }

    public static void mark(int[] mask,int x,int y,int z,int centerX,int centerZ) {
        int i=index(x,y,z,centerX,centerZ);
        if(i>=0)mask[i]|=1<<((y-MIN_Y)&31);
    }

    public static boolean ready(int[] mask,int x,int y,int z,int centerX,int centerZ) {
        int i=index(x,y,z,centerX,centerZ);
        return i>=0 && (mask[i] & (1<<((y-MIN_Y)&31)))!=0;
    }
}

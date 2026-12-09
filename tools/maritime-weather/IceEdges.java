package friends.maritime;

/** Capped chessboard distance on the existing map window, not a toroidal world. */
public final class IceEdges {
    public static final int SIZE=128, REACH=12;
    public static void distances(boolean[] ice,byte[] out,int originX,int originZ) {
        for(int z=0;z<SIZE;z++) for(int x=0;x<SIZE;x++)
            out[z*SIZE+x]=(byte)(ice[((z+originZ)&127)*SIZE+((x+originX)&127)]?0:REACH);
        for(int z=0;z<SIZE;z++) for(int x=0;x<SIZE;x++) {
            int at=z*SIZE+x,d=out[at];
            if(x>0) d=Math.min(d,out[at-1]+1);
            if(z>0) {
                d=Math.min(d,out[at-SIZE]+1);
                if(x>0) d=Math.min(d,out[at-SIZE-1]+1);
                if(x+1<SIZE) d=Math.min(d,out[at-SIZE+1]+1);
            }
            out[at]=(byte)d;
        }
        for(int z=SIZE-1;z>=0;z--) for(int x=SIZE-1;x>=0;x--) {
            int at=z*SIZE+x,d=out[at];
            if(x+1<SIZE) d=Math.min(d,out[at+1]+1);
            if(z+1<SIZE) {
                d=Math.min(d,out[at+SIZE]+1);
                if(x>0) d=Math.min(d,out[at+SIZE-1]+1);
                if(x+1<SIZE) d=Math.min(d,out[at+SIZE+1]+1);
            }
            out[at]=(byte)d;
        }
    }
}

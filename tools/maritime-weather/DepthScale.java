package friends.maritime;

/** Keep the original sea mark (frame 16) and use every one of the 48 existing dial sprites. */
public final class DepthScale {
    private DepthScale(){}
    public static int frame(int y,int min,int sea,int top){
        if(top<=min+1)return 16;
        sea=Math.clamp(sea,min+1,top-1);
        y=Math.clamp(y,min,top-1);
        return y<sea?16*(y-min)/(sea-min):16+32*(y-sea)/(top-sea);
    }
    public static int cover(int y,int topSolid){
        return Math.max(0,topSolid+1-y);
    }
}

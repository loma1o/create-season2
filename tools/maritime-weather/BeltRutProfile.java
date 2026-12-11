package friends.maritime;
public final class BeltRutProfile {
    private BeltRutProfile() {}
    public static int depth(int centre,double width,double directionX,double directionZ,double offsetX,double offsetZ) {
        double length=Math.hypot(directionX,directionZ);
        if(centre<=1||length<1e-8||!Double.isFinite(length))return centre;
        double across=Math.abs(-directionZ*offsetX+directionX*offsetZ)/length;
        return across<=Math.max(0,width)*.25+.055?centre:1;
    }
}

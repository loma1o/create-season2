import friends.maritime.DhReadyGrid;
import java.util.Arrays;

public class DhReadyGridCheck {
    static void check(boolean value, String message) {if(!value)throw new AssertionError(message);}
    public static void main(String[] args) {
        int[] mask=new int[DhReadyGrid.PIXELS];
        int cx=-40,cz=70;
        for(int y=DhReadyGrid.MIN_Y;y<DhReadyGrid.MIN_Y+DhReadyGrid.HEIGHT;y++) {
            DhReadyGrid.mark(mask,cx,y,cz,cx,cz);
            check(DhReadyGrid.ready(mask,cx,y,cz,cx,cz),"Y "+y);
            check(!DhReadyGrid.ready(mask,cx+1,y,cz,cx,cz),"unloaded horizontal neighbor");
        }
        check(!DhReadyGrid.ready(mask,cx+65,0,cz,cx,cz),"toroidal alias out of bounds");
        check(!DhReadyGrid.ready(mask,cx,-33,cz,cx,cz),"below mask");
        check(!DhReadyGrid.ready(mask,cx,96,cz,cx,cz),"above mask");
        Arrays.fill(mask,0);
        DhReadyGrid.mark(mask,cx,31,cz,cx,cz);
        check(DhReadyGrid.ready(mask,cx,31,cz,cx,cz),"ready section");
        check(!DhReadyGrid.ready(mask,cx,32,cz,cx,cz),"unbuilt section same column");
        Arrays.fill(mask,0);
        check(!DhReadyGrid.ready(mask,cx,31,cz,cx,cz),"unloaded keeps LOD");
        System.out.println("PASS: built section only; missing neighbors, negative coordinates, vertical bounds and toroidal alias keep LOD");
    }
}

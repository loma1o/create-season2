package friends.nature;

public final class CabinCurveCheck {
    public static void main(String[] args) {
        if(!CabinCurveCheck.class.desiredAssertionStatus())throw new AssertionError();
        for(int walls=0;walls<=4;walls++){
            float floor=CabinCurve.cover(walls);
            assert floor>0.43f && floor<0.89f;
            assert walls==0 || floor<CabinCurve.cover(walls-1);
            float gain=1;
            for(int i=0;i<40;i++){
                float next=CabinCurve.step(gain,floor);
                assert next<=gain && next>=floor;
                gain=next;
            }
            assert gain==floor;
            for(int i=0;i<40;i++)gain=CabinCurve.step(gain,1);
            assert gain==1;
        }
    }
}

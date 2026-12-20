package friends.nature;
public final class StormCurveCheck {
    public static void main(String[] args) {
        if(!StormCurveCheck.class.desiredAssertionStatus())throw new AssertionError();
        assert StormCurve.delay(0)==0 && StormCurve.delay(343)==20 && StormCurve.delay(512)==30;
        assert !StormCurve.far(56,0) && StormCurve.far(116,1);
        assert StormCurve.far(86,0.49) && !StormCurve.far(86,0.51);
        for(int i=1;i<=512;i++){
            assert StormCurve.delay(i)>=StormCurve.delay(i-1);
            assert StormCurve.gain(i)<=StormCurve.gain(i-1) && StormCurve.gain(i)>0;
        }
    }
}

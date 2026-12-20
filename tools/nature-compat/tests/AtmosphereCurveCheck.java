package friends.nature;
public final class AtmosphereCurveCheck {
    public static void main(String[] args) {
        if (!AtmosphereCurveCheck.class.desiredAssertionStatus()) throw new AssertionError();
        assert AtmosphereCurve.breeze(3)==0 && AtmosphereCurve.breeze(28)==1;
        assert AtmosphereCurve.breeze(Float.NaN)==0;
        assert AtmosphereCurve.haze(600,1,0,0)==1;
        assert AtmosphereCurve.haze(12000,1,0,0)==0;
        for(int i=0;i<24000;i++){
            float v=AtmosphereCurve.haze(i,1,0,0);
            assert v>=0 && v<=1;
            assert v==AtmosphereCurve.haze(i+24000,1,0,0);
            assert Math.abs(v-AtmosphereCurve.haze(i-1,1,0,0))<0.001f;
            assert AtmosphereCurve.haze(i,1,0,1)==0;
            assert AtmosphereCurve.haze(i,1,1,0)<=v;
        }
    }
}

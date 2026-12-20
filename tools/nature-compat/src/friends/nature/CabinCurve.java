package friends.nature;

public final class CabinCurve {
    public static float cover(int walls){return 0.88f-0.11f*walls;}
    public static float step(float a,float b){return Math.abs(b-a)<0.001f?b:a+(b-a)*0.22f;}
}

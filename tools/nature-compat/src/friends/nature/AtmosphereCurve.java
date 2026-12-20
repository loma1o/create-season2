package friends.nature;

final class AtmosphereCurve {
    static float breeze(float kmh) {
        return Float.isFinite(kmh) ? Math.clamp((kmh-3f)/25f,0f,1f) : 0f;
    }
    static float haze(long clock,float strength,float wind,float rain) {
        long distance=Math.abs(Math.floorMod(clock+11400L,24000L)-12000L);
        float light=Math.max(0,1f-distance/2100f);
        return light*light*(3-2*light)*strength*(1-0.85f*wind)*(1-rain);
    }
}

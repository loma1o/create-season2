package friends.maritime;

/** Policy shared by chunk reconciliation and its offline checks. Coverage is AW's 0..1. */
public final class SnowCatchup {
    public static int layers(int existing,float coverage,boolean blizzard,boolean perennial,boolean playerPlaced,boolean eligible) {
        if (perennial || playerPlaced || !eligible || !Float.isFinite(coverage)) return existing;
        float amount=Math.max(0,Math.min(1,coverage));
        if (amount<=0.01f) return 0;
        int ceiling=Math.max(1,(int)Math.ceil(amount*8));
        return existing>0?Math.min(existing,ceiling):(amount>=0.15f?(blizzard?ceiling:1):0);
    }
}

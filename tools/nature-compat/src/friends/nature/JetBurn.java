package friends.nature;

/** The native metering pump delivers whole mB each second. Keep idle and fine throttle steps intact. */
public final class JetBurn {
    private JetBurn(){}
    public static int running(int rate,boolean aviation){
        return aviation && rate>0 ? rate-rate/8 : rate;
    }
}

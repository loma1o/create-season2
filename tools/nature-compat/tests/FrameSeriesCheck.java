package friends.nature;
public final class FrameSeriesCheck {
    public static void main(String[] args) {
        FrameSeries f=new FrameSeries();
        assert !f.add(-1) && !f.add(0) && f.size()==0;
        for(int i=0;i<99;i++) assert f.add(10_000_000L);
        assert f.add(110_000_000L);
        String s=f.summary();
        assert s.contains("avg_fps=90.91 slowest_1pct_fps=9.09 p99_ms=10.00 max_ms=110.00"):s;
        assert f.csv().endsWith("1100000,110000\n");
        System.out.println(s);
    }
}

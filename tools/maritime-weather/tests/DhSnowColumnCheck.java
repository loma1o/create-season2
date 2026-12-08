import friends.maritime.DhSnowColumn;
import com.seibel.distanthorizons.core.util.FullDataPointUtil;
import it.unimi.dsi.fastutil.longs.LongArrayList;

public class DhSnowColumnCheck {
    static int checks;
    static void check(boolean value,String name) { if(!value) throw new AssertionError(name); checks++; }
    static long point(int id,int height,int y,int sky,int block) throws Exception {
        return FullDataPointUtil.encode(id,height,y,(byte)block,(byte)sky);
    }
    public static void main(String[] args) throws Exception {
        long air=point(0,30,91,15,0),snow=point(1,1,90,15,0),ground=point(2,30,60,8,2),cave=point(0,15,45,0,0);
        var original=LongArrayList.of(air,snow,ground,cave); var saved=new LongArrayList(original);
        var result=DhSnowColumn.withoutLayer(original,1);
        check(result!=original && result.size()==3,"rendering copy");
        check(original.equals(saved),"full data remains byte-for-byte unchanged");
        check(result.getLong(0)==air && result.getLong(2)==cave,"air and cave geometry unchanged");
        check(FullDataPointUtil.getId(result.getLong(1))==2,"surface retains ground material");
        check(FullDataPointUtil.getHeight(result.getLong(1))==30 && FullDataPointUtil.getBottomY(result.getLong(1))==60,"ground height unchanged");
        check(FullDataPointUtil.getSkyLight(result.getLong(1))==15 && FullDataPointUtil.getBlockLight(result.getLong(1))==2,"exposed skylight and existing block light");
        check(DhSnowColumn.withoutLayer(original,3)==original,"missing support");
        var gap=LongArrayList.of(snow,point(2,20,60,8,0));
        check(DhSnowColumn.withoutLayer(gap,0)==gap,"gap blocks stripping");
        var pile=LongArrayList.of(point(1,2,90,15,0),ground);
        check(DhSnowColumn.withoutLayer(pile,0)==pile,"multi-block snow preserved");
        System.out.println("PASS: "+checks+" actual DH packed-column preservation checks; no game/world");
    }
}

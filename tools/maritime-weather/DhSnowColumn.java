package friends.maritime;
import com.seibel.distanthorizons.core.util.FullDataPointUtil;
import it.unimi.dsi.fastutil.longs.LongArrayList;

/** Strip only the exposed weather layer from a rendering copy, preserving the saved column. */
public final class DhSnowColumn {
    public static LongArrayList withoutLayer(LongArrayList column,int index) {
        if(index<0 || index+1>=column.size()) return column;
        long snow=column.getLong(index),below=column.getLong(index+1);
        if(FullDataPointUtil.getHeight(snow)!=1 || FullDataPointUtil.getBottomY(below)+FullDataPointUtil.getHeight(below)!=FullDataPointUtil.getBottomY(snow)) return column;
        var result=new LongArrayList(column); result.removeLong(index);
        result.set(index,FullDataPointUtil.setSkyLight(below,Math.max(FullDataPointUtil.getSkyLight(snow),FullDataPointUtil.getSkyLight(below))));
        return result;
    }
}

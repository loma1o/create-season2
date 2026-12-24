package friends.maritime;

import java.util.Map;
import java.util.Set;

/** Filled 16³ cells of passive Copycats+ parts. The unplaced item shows one unit.
 * A facade changes paint, not the weight of the frame. */
public final class CopycatVolume {
    private CopycatVolume() {}
    public static final Set<String> PARTS=Set.of("copycat_slab","copycat_board","copycat_byte",
        "copycat_byte_panel","copycat_half_panel","copycat_half_layer","copycat_vertical_half_layer",
        "copycat_stacked_half_layer");

    private static int face(Map<String,?> properties,String key){
        return Boolean.TRUE.equals(properties.get(key))?1:0;
    }
    private static int layers(Map<String,?> properties,String key){
        return properties.get(key) instanceof Integer i ? Math.clamp(i,0,8) : 0;
    }
    public static int cells(String part,Map<String,?> properties){
        return switch(part){
            case "copycat_slab" -> "double".equals(String.valueOf(properties.get("type")))?4096:2048;
            case "copycat_board" -> {
                int x=face(properties,"east")+face(properties,"west");
                int y=face(properties,"up")+face(properties,"down");
                int z=face(properties,"north")+face(properties,"south");
                yield Math.max(256,4096-(16-x)*(16-y)*(16-z));
            }
            case "copycat_byte","copycat_byte_panel" -> {
                int pieces=0;
                for(var entry:properties.entrySet()){
                    String name=entry.getKey();
                    if((name.startsWith("top_")||name.startsWith("bottom_"))&&Boolean.TRUE.equals(entry.getValue()))
                        pieces++;
                }
                yield Math.max(1,pieces)*(part.equals("copycat_byte")?512:192);
            }
            case "copycat_half_panel" -> 384;
            case "copycat_half_layer","copycat_vertical_half_layer","copycat_stacked_half_layer" ->
                256*Math.max(1,layers(properties,"positive_layers")+layers(properties,"negative_layers"));
            default -> throw new IllegalArgumentException(part);
        };
    }
}

package friends.nature;

import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.*;

/** Registry-independent portion and diet arithmetic, shared by server, tooltip and checks. */
public final class MealPlan {
    private MealPlan() {}
    public static final List<String> GROUPS=List.of("grains","fruits","vegetables","proteins","sugars");
    public record Entry(int groups,String kind,int output,List<String> parts) {}
    public record Portion(float food,float saturation) {
        public static final Portion EMPTY=new Portion(0,0);
    }
    public static final Map<String,Entry> BOOK=read();
    private static Map<String,Entry> read(){
        Map<String,Entry> rows=new HashMap<>();
        try(var r=new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(MealPlan.class.getResourceAsStream("/friends_meals.tsv")),StandardCharsets.UTF_8))){
            for(String line;(line=r.readLine())!=null;){
                String[] a=line.split("\t");
                Entry e=new Entry(Integer.parseInt(a[1]),a[2],Integer.parseInt(a[3]),List.copyOf(Arrays.asList(a).subList(4,a.length)));
                if(e.groups<1||e.groups>31||e.output<1||rows.putIfAbsent(a[0],e)!=null)
                    throw new IllegalArgumentException("Invalid meal "+a[0]);
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return Map.copyOf(rows);
    }
    public static Map<String,Portion> portions(Map<String,Portion> originals){
        Map<String,Portion> result=new HashMap<>();
        for(String id:BOOK.keySet())portion(id,originals,result,new HashSet<>());
        return result;
    }
    private static Portion portion(String id,Map<String,Portion> base,Map<String,Portion> computed,Set<String> path){
        if(computed.containsKey(id))return computed.get(id);
        Portion original=base.getOrDefault(id,Portion.EMPTY);
        Entry e=BOOK.get(id);
        if(e==null||!path.add(id))return original;
        float food=0,sat=0;
        for(String input:e.parts){
            Portion p=portion(input,base,computed,path);
            food+=p.food;
            sat+=p.saturation;
        }
        path.remove(id);
        // Keep fractional intermediates through cutting, packing and serving.
        // Never lower the original properties or multiply a recipe by its yield.
        Portion out=new Portion(Math.max(original.food,Math.min(20,food/e.output)),
                                Math.max(original.saturation,Math.min(20,sat/e.output)));
        computed.put(id,out);
        return out;
    }

    public static float retained(float v){return .40f*unit(v);}
    public static float unit(float v){return Float.isFinite(v)?Math.clamp(v,0f,1f):0;}
    public static double strength(float value){double x=unit(value);return x*x;}
    public static int tier(float value){return value>=.9f?3:value>=.6f?2:value>=.3f?1:0;}

    public static Map<String,Float> gains(String id,Map<String,Float> nativeGains,Map<String,Float> current){
        Entry e=BOOK.get(id);
        String name=id.substring(id.indexOf(':')+1);
        int mask=e!=null?e.groups:0;
        if(e==null){
            // Variable sandwiches retain the actual groups supplied by AppleSeed.
            for(int i=0;i<5;i++)if(unit(nativeGains.getOrDefault(GROUPS.get(i),0f))>0)mask|=1<<i;
        }
        int n=Integer.bitCount(mask);
        if(n==0)return Map.of();
        String kind=e!=null?e.kind:n>1?"meal":"single";
        var gains=new LinkedHashMap<String,Float>();
        for(int i=0;i<5;i++){
            int bit=1<<i;
            if((mask&bit)==0)continue;
            String group=GROUPS.get(i);
            float points=switch(kind){
                case "slice" -> bit==8?1.0f:1.75f;
                case "sip" -> bit==16?2.0f:2.5f;
                case "snack" -> 2.0f;
                case "single" -> switch(bit){
                    case 1 -> 4.0f;
                    case 8 -> name.startsWith("cooked_")||name.startsWith("smoked_")||name.equals("beef_patty")?5f:3f;
                    case 16 -> 2.5f;
                    default -> 3f;
                };
                default -> n==1?7f:switch(bit){
                    case 1 -> 5f;
                    case 8 -> 6f;
                    case 16 -> 3f;
                    default -> 4f;
                };
            };
            float value=unit(current.getOrDefault(group,0f));
            float gain=points/100f;
            if(n==1&&!kind.equals("meal")){
                float other=0;
                for(String key:GROUPS)if(!key.equals(group))other=Math.max(other,unit(current.getOrDefault(key,0f)));
                // A staple can reach 100% by itself. A pair softens around 75% each.
                // Never remove progress just because a player ate a snack.
                float ceiling=1f-.24f*Math.clamp((other-.10f)/.55f,0f,1f);
                float taper=Math.clamp((ceiling-value)/.25f,0f,1f);
                gain=Math.min(Math.max(0,ceiling-value),gain*(1-.48f*value)*(.6f+.4f*taper));
            }
            if(gain>0)gains.put(group,Math.min(1-value,gain));
        }
        // Even exceptionally elaborate meals cannot deliver 25% in one serving.
        float sum=0;
        for(float gain:gains.values())sum+=gain;
        if(sum>.18f){
            float scale=.18f/sum;
            gains.replaceAll((key,gain)->gain*scale);
        }
        return gains;
    }
}

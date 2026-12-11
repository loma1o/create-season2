package friends.maritime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class FishingBalance {
    private static final String ROLL="$execute store result score @s rr.w run random value $(min)..$(max)";
    private static final String SAMPLE="$execute store result score #cf.fish.sample rr.tmp run random value $(min)..$(max)";
    private static final String MIN="scoreboard players operation @s rr.w < #cf.fish.sample rr.tmp";
    private static final String PHYSICAL_TIMES="execute if score #frenzy rr.t matches 1 run scoreboard players operation @s rr.w *= #5 rr.const";
    private static final String PHYSICAL_DIVIDE="execute if score #frenzy rr.t matches 1 run scoreboard players operation @s rr.w /= #4 rr.const";
    private static final String SUM="execute if score #mode rr.t matches 1 run scoreboard players operation @s rr.score += #last rr.t";
    private static final String BIGGEST="execute if score #mode rr.t matches 2 run scoreboard players operation @s rr.score > #last rr.t";
    private static final String COUNT="execute if score #mode rr.t matches 3 run scoreboard players add @s rr.score 1";
    private FishingBalance() {}
    private static boolean once(List<String> lines,String line) {return Collections.frequency(lines,line)==1;}
    public static List<String> rewrite(ResourceLocation id,List<String> lines) {
        if(!id.getNamespace().equals("reelrivals"))return lines;
        if(id.getPath().equals("catch/weigh")) {
            // Validate the pinned source contract before changing any part of the function.
            if(!once(lines,ROLL)||!once(lines,PHYSICAL_TIMES)||!once(lines,PHYSICAL_DIVIDE))return lines;
            var result=new ArrayList<String>();
            for(String line:lines) {
                if(line.equals(ROLL)) {
                    result.add(line);
                    result.add(SAMPLE);result.add(MIN);
                    result.add(SAMPLE);result.add(MIN);
                } else if(!line.equals(PHYSICAL_TIMES)&&!line.equals(PHYSICAL_DIVIDE)) {
                    result.add(line.startsWith("# feeding frenzy bonus:")
                        ?"# Create Friends: Frenzy affects tournament points, not fish weight.":line);
                }
            }
            return result;
        }
        if(id.getPath().equals("tournament/add_score")) {
            if(!once(lines,SUM)||!once(lines,BIGGEST)||!once(lines,COUNT))return lines;
            var result=new ArrayList<String>();
            result.add("scoreboard players operation #cf.fish.points rr.tmp = #last rr.t");
            result.add("execute if score #frenzy rr.t matches 1 run scoreboard players operation #cf.fish.points rr.tmp *= #5 rr.const");
            result.add("execute if score #frenzy rr.t matches 1 run scoreboard players operation #cf.fish.points rr.tmp /= #4 rr.const");
            for(String line:lines)result.add(line.equals(SUM)||line.equals(BIGGEST)
                ?line.replace("#last rr.t","#cf.fish.points rr.tmp"):line);
            return result;
        }
        if(id.getPath().equals("tournament/frenzy_start")) {
            var result=new ArrayList<String>();
            for(String line:lines)result.add(line.replace("+25% catch weight","+25% weight-based tournament points")
                .replace("+25% weight!","+25% weight-based tournament points!"));
            return result;
        }
        return lines;
    }
}

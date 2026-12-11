package friends.maritime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class FishingBalance {
    private static final String ROLL="$execute store result score @s rr.w run random value $(min)..$(max)";
    private static final String PHYSICAL_TIMES="execute if score #frenzy rr.t matches 1 run scoreboard players operation @s rr.w *= #5 rr.const";
    private static final String PHYSICAL_DIVIDE="execute if score #frenzy rr.t matches 1 run scoreboard players operation @s rr.w /= #4 rr.const";
    private static final String SUM="execute if score #mode rr.t matches 1 run scoreboard players operation @s rr.score += #last rr.t";
    private static final String BIGGEST="execute if score #mode rr.t matches 2 run scoreboard players operation @s rr.score > #last rr.t";
    private static final String COUNT="execute if score #mode rr.t matches 3 run scoreboard players add @s rr.score 1";
    private FishingBalance() {}
    private static boolean once(List<String> lines,String line) {return Collections.frequency(lines,line)==1;}
    public static List<String> rewrite(ResourceLocation id,List<String> lines) {
        if(!id.getNamespace().equals("reelrivals"))return lines;
        String path=id.getPath();
        if(path.equals("help")) {
            var result=new ArrayList<String>();
            for(String line:lines)result.add(line.replace("(flat rate)","(same mass-based rate; fractions saved)"));
            result.add("tellraw @s {\"text\":\"Create Friends: /friends_fishing records season | /friends_fishing records alltime <species>. Weight: 0.001 kg; market: 1 emerald/kg, bounty fish x2.\",\"color\":\"aqua\"}");
            return result;
        }
        if(path.equals("load")) {
            var result=new ArrayList<>(lines);result.add("friends_fishing migrate");return result;
        }
        if(path.equals("market/sell_held")||path.equals("market/do_held"))return List.of("friends_fishing sell");
        if(path.equals("market/sell_all")||path.equals("market/do_all"))return List.of("friends_fishing sellall");
        if(path.equals("records"))return List.of("friends_fishing records alltime");
        if(path.equals("stats/show"))return List.of("friends_fishing stats");
        if(path.equals("catch/feedback")||path.equals("catch/feedback_t"))
            return List.of("$friends_fishing "+(path.endsWith("_t")?"feedback_t":"feedback")+" \"$(disp)\"");
        if(path.equals("catch/apply_weight"))return lines.stream().map(line->line.replace("w:$(w)}","w:$(w),grams:1b}")).toList();
        if(path.equals("catch/score")||path.equals("catch/record")) {
            var result=new ArrayList<String>();
            if(path.equals("catch/score"))result.add("$friends_fishing catch \"$(species)\"");
            for(String line:lines) {
                if(line.startsWith("$tellraw @a"))result.add("$friends_fishing announce \"$(disp)\"");
                else result.add(line.replace("#10 rr.const","#1000 rr.const")
                    .replace("matches 100..","matches 10000..").replace("matches 150..","matches 15000.."));
            }return result;
        }
        if(id.getPath().equals("catch/weigh")) {
            // Validate the pinned source contract before changing any part of the function.
            if(!once(lines,ROLL)||!once(lines,PHYSICAL_TIMES)||!once(lines,PHYSICAL_DIVIDE))return lines;
            var result=new ArrayList<String>();
            for(String line:lines) {
                if(line.equals(ROLL)) {
                    result.add("$friends_fishing weigh $(min) $(max)");
                } else if(!line.equals(PHYSICAL_TIMES)&&!line.equals(PHYSICAL_DIVIDE)) {
                    if(line.equals("function reelrivals:catch/apply_weight with storage reelrivals:tmp"))result.add("friends_fishing format");
                    result.add(line.startsWith("# feeding frenzy bonus:")
                        ?"# Create Friends: Frenzy affects tournament points, not fish weight.":line.replace("#10 rr.const","#1000 rr.const"));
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

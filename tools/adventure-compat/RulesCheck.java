import dev.createfriends.adventure.*;
import java.util.*;
import dev.obscuria.fragmentum.api.v1.common.easing.EasingFunction;

/** Execute real pure helpers, including the original compile-only easing API. */
public final class RulesCheck {
    static int checks;
    static void require(boolean value,String reason){checks++;if(!value)throw new AssertionError(reason);}
    public static void main(String[] args) {
        require(AlchemyPolicy.tier(0,false)==1,"ordinary ingredients");
        require(AlchemyPolicy.tier(1,true)==1,"a boss ingredient alone is not a finished recipe");
        require(AlchemyPolicy.tier(2,false)==2,"two distinct rare ingredients");
        require(AlchemyPolicy.tier(2,true)==3,"late recipe");
        for(int tier=1;tier<=3;tier++) {
            require(AlchemyPolicy.limits("strength",tier).amplifier()==tier-1,"strength progression");
            require(AlchemyPolicy.limits("resistance",tier).amplifier()<4,"no resistance V");
            require(AlchemyPolicy.limits("water_breathing",tier).seconds()>=180,"useful expedition utility");
        }
        require(AlchemyPolicy.limits("strength",3).seconds()<AlchemyPolicy.limits("strength",2).seconds(),"late burst tradeoff");
        require(AlchemyPolicy.limits("health_boost",3).amplifier()==1,"late +8HP, not eight hearts");
        require(AlchemyPolicy.limits("regeneration",3).amplifier()==1,"late regeneration II");
        require(LootPolicy.chance("minecraft:chests/desert_pyramid")==1f,"middle chest shared one-percent budget");
        require(LootPolicy.chance("minecraft:chests/ancient_city")==2.5f,"high chest shared budget");
        for(String forbidden:List.of("minecraft:chests/village/village_weaponsmith","minecraft:chests/ruined_portal","minecraft:entities/zombie","minecraft:blocks/chest","othermod:chests/ancient_city"))
            require(LootPolicy.chance(forbidden)==0,"no substring or namespace bypass");
        for(int ticks:new int[]{1,20,1200})require(LootPolicy.weaponCooldown(ticks,null)==ticks,"weapon cooldown retained");
        for(int max=1;max<=8;max++)for(int allowed=0;allowed<=max;allowed++)for(int sample=0;sample<=1000;sample++) {
            double original=sample/10.0;
            double limited=Math.min(original,AlchemyPolicy.amplifierWeight(max,allowed));
            int level=limited>=100?max:(int)(max*Math.pow(limited/100,2));
            require(level<=allowed,"numeric cap boundary");
            require(limited<=original,"never increase a weak recipe");
        }
        require(AlchemyPolicy.amplifierWeight(2,0)>10,"level I retains discovery quality");
        var callbacks=Legacy.Callbacks.<Runnable>create();var calls=new ArrayList<Integer>();
        var first=callbacks.register(()->calls.add(1));callbacks.register(()->calls.add(2));
        callbacks.broadcast(Runnable::run);first.unregister();callbacks.broadcast(Runnable::run);
        require(calls.equals(List.of(1,2,2)),"callback order and removal");
        for(float split:new float[]{.1f,.25f,.5f,.9f})for(int sample=-100;sample<=1100;sample++) {
            float value=sample/1000f;
            EasingFunction original=x->x*x*x;
            EasingFunction originalOther=x->1-(1-x)*(1-x)*(1-x);
            float expected=original.mergeOut(originalOther,split).compute(value);
            float actual=Legacy.Easing.EASE_IN_CUBIC.mergeOut(Legacy.Easing.EASE_OUT_CUBIC,split).compute(value);
            require(Math.abs(expected-actual)<0.00001,"original easing behavior");
            require(Math.abs(original.reversed().compute(value)-Legacy.Easing.EASE_IN_CUBIC.reversed().compute(value))<0.00001,"reverse easing");
        }
        System.out.println("Passed "+checks+" real helper assertions; no Minecraft/FML/server launch");
    }
}

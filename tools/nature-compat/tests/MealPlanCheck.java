package friends.nature;

import java.util.*;

public final class MealPlanCheck {
    private static final String TOMATO="farmersdelight:tomato", BREAD="minecraft:bread",
        BURGER="farmersdelight:hamburger", SALAD="farmersdelight:mixed_salad";
    private static void require(boolean valid,String message){if(!valid)throw new AssertionError(message);}
    private static void near(float v,float expected){require(Math.abs(v-expected)<.00001,"Expected "+expected+", got "+v);}
    private static void serve(Map<String,Float> values,String id,int hunger){
        values.replaceAll((key,v)->Math.max(0,v-.00060f*hunger));
        MealPlan.gains(id,Map.of(),values).forEach((key,v)->values.merge(key,v,Float::sum));
        for(float v:values.values())require(Float.isFinite(v)&&v>=0&&v<=1.00001,"Outside limits");
    }
    private static void checkNoCycle(String key,Set<String> visiting,Set<String> tested){
        if(tested.contains(key))return;
        require(visiting.add(key),"Food conversion loop "+key);
        var e=MealPlan.BOOK.get(key);
        if(e!=null)for(String dep:e.parts())checkNoCycle(dep,visiting,tested);
        tested.add(key);
        visiting.remove(key);
    }
    public static void main(String[] args){
        var tested=new HashSet<String>();
        for(var id:MealPlan.BOOK.keySet()){
            checkNoCycle(id,new HashSet<>(),tested);
            var gains=MealPlan.gains(id,Map.of(),Map.of());
            require(gains.values().stream().mapToDouble(Float::doubleValue).sum()<=.180001,"Sum cap "+id);
            require(!gains.isEmpty()&&gains.values().stream().allMatch(v->v>0&&v<=.071),"Category cap "+id);
        }
        near(MealPlan.gains(TOMATO,Map.of(),Map.of()).get("vegetables"),.03f);
        near(MealPlan.gains(BREAD,Map.of(),Map.of()).get("grains"),.04f);
        near(MealPlan.gains("minecraft:cooked_beef",Map.of(),Map.of()).get("proteins"),.05f);
        near(MealPlan.gains(SALAD,Map.of(),Map.of()).get("vegetables"),.07f);
        var burger=MealPlan.gains(BURGER,Map.of(),Map.of());
        near(burger.get("proteins"),.06f);near(burger.get("grains"),.05f);near(burger.get("vegetables"),.04f);
        require(burger.size()==3,"Burger composition");
        require(MealPlan.gains("minecraft:cake",Map.of(),Map.of()).keySet().equals(Set.of("grains","proteins","sugars")),"Cake");
        require(MealPlan.gains("farmersdelight:apple_cider",Map.of(),Map.of()).keySet().equals(Set.of("fruits","sugars")),"Cider");
        require(MealPlan.gains("createfood:cheeseburger",Map.of(),Map.of()).keySet().equals(Set.of("proteins","grains")),"Plain burger");
        var state=new TreeMap<String,Float>();
        int tomatoes=0;
        while(state.getOrDefault("vegetables",0f)<1f&&tomatoes<300){serve(state,TOMATO,1);tomatoes++;}
        require(tomatoes>=34&&tomatoes<80,"Simple food cadence "+tomatoes);
        state.clear();
        for(int i=0;i<200;i++){serve(state,TOMATO,1);serve(state,BREAD,5);}
        System.out.println("Tomatoes "+tomatoes+" | tomato + bread "+state);
        require(state.values().stream().allMatch(v->v<.94&&v>.60),"Simple alternation");
        state.clear();
        int burgers=0;
        while(state.getOrDefault("vegetables",0f)<1&&burgers<100){serve(state,BURGER,10);burgers++;}
        System.out.println("Burger x"+burgers+" at 10 hunger/meal "+state);
        require(burgers>=21&&burgers<=35&&state.values().stream().allMatch(v->v>=.9999),"Meal cadence");
        near(MealPlan.retained(.72f),.288f);near(MealPlan.retained(1),.4f);
        near((float)MealPlan.strength(.3f),.09f);near((float)MealPlan.strength(1),1);
        var nativeFood=Map.of(TOMATO,new MealPlan.Portion(1,.4f),BREAD,new MealPlan.Portion(5,6),
            "farmersdelight:beef_patty",new MealPlan.Portion(4,6.4f),
            "minecraft:apple",new MealPlan.Portion(4,2.4f),"minecraft:wheat",new MealPlan.Portion(1,1),
            "minecraft:cooked_beef",new MealPlan.Portion(8,12.8f));
        var portions=MealPlan.portions(nativeFood);
        near(portions.get(BURGER).food(),10);near(portions.get(BURGER).saturation(),12.8f);
        near(portions.get("farmersdelight:apple_cider").food(),8);
        near(portions.get("minecraft:cookie").food(),.25f);
        near(portions.get("minecraft:cooked_beef").saturation(),12.8f);
        System.out.println("Valid "+MealPlan.BOOK.size()+" food and intermediate rows, no cycles");
    }
}

package dev.createfriends.adventure;

import dev.obscuria.elixirum.common.alchemy.PackedEffect;
import dev.obscuria.elixirum.common.alchemy.elixir.ElixirContents;
import dev.obscuria.elixirum.common.alchemy.elixir.ElixirRecipe;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Batch ingredients unlock potency; discoveries never reroll on consumption. */
public final class AlchemyPolicy {
    public static final TagKey<Item> INGREDIENTS=tag("ingredients");
    public static final TagKey<Item> RARE=tag("rare_ingredients");
    public static final TagKey<Item> LEGENDARY=tag("legendary_ingredients");
    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("friends_adventure","alchemy/"+name));
    }
    public static boolean ingredient(boolean original,Item item) {
        return original && item.builtInRegistryHolder().is(INGREDIENTS);
    }
    public static ElixirContents brew(ElixirContents contents,ElixirRecipe recipe) {
        Set<Item> distinct=new HashSet<>(recipe.ingredients());
        int rare=0;boolean legendary=false;
        for(Item item:distinct) {
            if(item.builtInRegistryHolder().is(RARE))rare++;
            if(item.builtInRegistryHolder().is(LEGENDARY))legendary=true;
        }
        int tier=tier(rare,legendary);
        List<PackedEffect> result=new ArrayList<>();int beneficial=0;
        List<PackedEffect> ordered=new ArrayList<>(contents.effects());
        ordered.sort(Comparator.comparingDouble((PackedEffect e)->e.amplifierWeight()+e.durationWeight()).reversed()
            .thenComparing(e->e.essenceHolder().unwrapKey().orElseThrow().location().toString()));
        for(PackedEffect effect:ordered) {
            boolean positive=effect.getEssence().getEffect().isBeneficial();
            if(positive && !effect.isPale() && !effect.isWeak() && ++beneficial>3)continue;
            String id=effect.essenceHolder().unwrapKey().orElseThrow().location().getPath();
            Limits limit=limits(id,tier);
            int nativeMax=effect.getEssence().maxAmplifier();
            int nativeDuration=effect.getEssence().maxDuration();
            double power=Math.min(effect.amplifierWeight(),amplifierWeight(nativeMax,limit.amplifier));
            double duration=effect.durationWeight();
            if(nativeDuration>0 && limit.seconds<nativeDuration)
                duration=Math.min(duration,effect.getEssence().weightForDuration(limit.seconds));
            result.add(new PackedEffect(effect.essenceHolder(),power,duration,effect.ingredients()));
        }
        return new ElixirContents(result,contents.color());
    }
    public static int tier(int distinctRare,boolean legendary) {
        return legendary && distinctRare>=2 ? 3 : distinctRare>=2 ? 2 : 1;
    }
    public record Limits(int amplifier,int seconds) {}
    public static Limits limits(String effect,int tier) {
        int stage=Math.clamp(tier,1,3);
        return switch(effect) {
            case "strength" -> new Limits(stage-1,stage==3?60:stage==2?180:180);
            case "speed","haste","jump_boost" -> new Limits(stage-1,stage==3?180:300);
            case "regeneration" -> new Limits(stage==3?1:0,stage==3?30:stage==2?60:30);
            case "resistance" -> new Limits(stage-1,stage==3?30:stage==2?60:30);
            case "health_boost" -> new Limits(stage==3?1:0,stage==3?90:180);
            case "absorption" -> new Limits(stage==1?0:1,stage==3?180:120);
            case "instant_health","instant_damage" -> new Limits(stage==1?0:1,0);
            case "saturation" -> new Limits(0,1);
            case "grow","shrink" -> new Limits(stage==3?1:0,60);
            case "luck" -> new Limits(stage==3?1:0,180);
            case "water_breathing","fire_resistance","night_vision","invisibility","slow_falling" -> new Limits(0,stage==1?180:stage==2?480:600);
            default -> new Limits(stage==1?0:1,stage==3?90:60);
        };
    }
    public static double amplifierWeight(int nativeMaximum,int allowed) {
        if(nativeMaximum<=0 || allowed>=nativeMaximum)return 100.0;
        // Stay just below the next integer level, retaining quality for level I.
        return Math.max(0,100*Math.sqrt((Math.max(0,allowed)+1.0)/nativeMaximum)-0.0001);
    }
}

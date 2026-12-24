package friends.nature;

import java.util.*;

public final class TableRanksCheck {
    private static void test(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    private static void recentMeals(UUID player){
        var book=new TableRanks.Book();
        String a="minecraft:apple",b="minecraft:bread",c="minecraft:cake";
        book.restore(player,"OldName",3000,List.of(a,b),List.of());
        test(book.favorite(player).empty()&&book.read(player,0).ownServings()==3000,"legacy totals, no invented history");
        book.serve(player,"Baker",a);
        test(book.favorite(player).equals(new TableRanks.Favorite(a,1,1)),"first measured portion");
        for(int i=1;i<125;i++)book.serve(player,"Baker",a);
        for(int i=0;i<124;i++)book.serve(player,"Baker",b);
        book.serve(player,"Baker",c);
        test(book.favorite(player).equals(new TableRanks.Favorite(a,125,250)),"full window");
        var copy=new TableRanks.Book();
        book.each((id,d)->copy.restore(id,d.name,d.count,d.dishes,List.copyOf(d.recent)));
        copy.serve(player,"Cook",c);
        test(copy.favorite(player).equals(new TableRanks.Favorite(b,124,250)),"251st drops oldest and breaks tie by recency");
        test(copy.read(player,0).ownServings()==3251&&copy.read(player,0).ownDishes()==3,"lifetime counters independent");
        for(int i=0;i<248;i++)copy.serve(player,"Cook",c);
        test(copy.favorite(player).equals(new TableRanks.Favorite(c,250,250)),"entirely new diet");
        var rng=new Random(728);
        var timeline=new ArrayList<String>();
        book=new TableRanks.Book();
        for(int i=0;i<2500;i++){
            String id="food"+rng.nextInt(14);
            timeline.add(id);
            book.serve(player,"Baker",id);
            var sample=timeline.subList(Math.max(0,timeline.size()-250),timeline.size());
            Map<String,Long> freq=sample.stream().collect(java.util.stream.Collectors.groupingBy(
                item->item,java.util.stream.Collectors.counting()));
            long high=Collections.max(freq.values());
            String winner=sample.reversed().stream().filter(key->freq.get(key)==high).findFirst().orElseThrow();
            test(new TableRanks.Favorite(winner,(int)high,sample.size()).equals(book.favorite(player)),"reference at "+i);
        }
    }
    public static void main(String[] args){
        var b=new TableRanks.Book();
        UUID x=new UUID(1,1),y=new UUID(1,2),z=new UUID(1,3);
        test(b.read(x,-1).size()==0 && b.read(x,999).pages()==1,"empty");
        test(b.favorite(x).empty()&&b.read(x,0).favorite().empty(),"no history");
        recentMeals(x);
        for(int i=0;i<3;i++)b.serve(x,"Baker","farmersdelight:hamburger");
        b.serve(y,"Farmer","minecraft:bread"); b.serve(y,"Farmer","minecraft:apple");
        var first=b.read(x,0);
        test(first.favorite().equals(new TableRanks.Favorite("farmersdelight:hamburger",3,3))&&
            first.servings().getFirst().favorite().equals(first.favorite()),"personal and shared favorite");
        test(first.dishes().getFirst().favorite().equals(new TableRanks.Favorite("minecraft:apple",1,2)),"most recent of two foods");
        test(first.servings().getFirst().self()&&first.ownServings()==3&&first.ownDishes()==1,"repeat");
        test(first.servingRank()==1&&first.dishRank()==2&&first.dishes().getFirst().name().equals("Farmer"),"independent rankings");
        test(!b.rename(z,"Guest")&&b.rename(x,"Cook")&&!b.rename(x,"Cook"),"rename");
        b.serve(y,"Farmer","minecraft:apple");
        b.serve(z,"Cake","minecraft:cake");
        var tied=b.read(z,0);
        test(tied.servings().get(0).rank()==1&&tied.servings().get(1).rank()==1&&tied.servingRank()==3,"tie");
        test(tied.servings().getFirst().name().equals("Cook")&&tied.dishRank()==2,"tie order");
        for(int i=0;i<12;i++)b.serve(new UUID(2,i),"Diner"+i,"minecraft:cake");
        var last=b.read(x,Integer.MAX_VALUE);
        test(last.pages()==3&&last.page()==2&&last.servings().size()==5&&last.servingRank()==1,"page");
        var refilled=new TableRanks.Book();
        test(last.favorite().equals(first.favorite()),"visible across pages after rename");
        b.each((id,d)->refilled.restore(id,d.name,d.count,d.dishes,List.copyOf(d.recent)));
        test(refilled.read(x,1).equals(b.read(x,1)),"roundtrip");
        refilled.serve(x,"Cook","farmersdelight:hamburger");
        test(refilled.read(x,0).ownDishes()==1&&refilled.read(x,0).ownServings()==4,"after restart");
        for(int i=0;i<5;i++){
            test(Cookbook.groupAt(13,54+i*26)==i,"hover");
            test(Cookbook.recordAt(170,69+i*18)==i,"name");
        }
        test(!Cookbook.PREV.has(255,199)&&Cookbook.DIET.has(149,15)&&Cookbook.STATS.has(209,15),"controls");
        test(Cookbook.FAVORITE.has(23,196)&&Cookbook.FAVORITE.has(276,199)&&!Cookbook.FAVORITE.has(180,181),"favorite strip");
        System.out.println("PASS: totals, legacy saves, 250/251, 2500 rolling checks, ties, UUIDs, reload, pagination, hover targets");
    }
}

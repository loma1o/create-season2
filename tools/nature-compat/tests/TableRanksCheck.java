package friends.nature;

import java.util.*;

public final class TableRanksCheck {
    private static void test(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    public static void main(String[] args){
        var b=new TableRanks.Book();
        UUID x=new UUID(1,1),y=new UUID(1,2),z=new UUID(1,3);
        test(b.read(x,-1).size()==0 && b.read(x,999).pages()==1,"empty");
        for(int i=0;i<3;i++)b.serve(x,"Baker","farmersdelight:hamburger");
        b.serve(y,"Farmer","minecraft:bread"); b.serve(y,"Farmer","minecraft:apple");
        var first=b.read(x,0);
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
        b.each((id,d)->refilled.restore(id,d.name,d.count,d.dishes));
        test(refilled.read(x,1).equals(b.read(x,1)),"roundtrip");
        refilled.serve(x,"Cook","farmersdelight:hamburger");
        test(refilled.read(x,0).ownDishes()==1&&refilled.read(x,0).ownServings()==4,"after restart");
        for(int i=0;i<5;i++){
            test(Cookbook.groupAt(13,54+i*26)==i,"hover");
            test(Cookbook.recordAt(170,69+i*18)==i,"name");
        }
        test(!Cookbook.PREV.has(255,199)&&Cookbook.DIET.has(149,15)&&Cookbook.STATS.has(209,15),"controls");
        System.out.println("PASS: portions, distinct foods, ties, stable UUIDs, reload, pagination, hover targets");
    }
}

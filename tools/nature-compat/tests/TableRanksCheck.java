package friends.nature;

import java.util.*;

public final class TableRanksCheck {
    private static void test(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    private static void recentMeals(UUID player){
        var book=new TableRanks.Book();
        String a="minecraft:apple",b="minecraft:bread",c="minecraft:cake";
        book.restore(player,"OldName",3000,List.of(a,b),List.of());
        test(book.favorite(player).empty()&&book.read(player,0).own().servings()==3000,"legacy totals, no invented history");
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
        test(copy.read(player,0).own().servings()==3251&&copy.read(player,0).own().dishes()==3,"lifetime counters independent");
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
    private static void combinedBoard(){
        var book=new TableRanks.Book();
        UUID viewer=new UUID(5,2);
        test(!Cookbook.paged(null)&&!Cookbook.paged(book.read(viewer,0)),"no page buttons on empty board");
        for(int i=0;i<7;i++){
            UUID id=new UUID(5,i);
            int total=60-i*4;
            for(int j=0;j<total;j++)book.serve(id,"Diner"+i,"item"+i+"_"+Math.min(j,i));
            test(Cookbook.paged(book.read(viewer,0))==(i>=5),"pagination starts with sixth diner");
        }
        var first=book.read(viewer,0);
        var second=book.read(viewer,1);
        test(first.servings().getFirst().name().equals("Diner0")&&first.dishes().getFirst().name().equals("Diner6"),"opposite leaders");
        for(boolean byKinds:new boolean[]{false,true}){
            for(var page:List.of(first,second)){
                var rows=page.rows(byKinds);
                for(int pos=0;pos<rows.size();pos++){
                    int rank=1+TableRanks.PAGE*page.page()+pos;
                    int i=byKinds?7-rank:rank-1;
                    int total=60-i*4;
                    var row=rows.get(pos);
                    test(row.rank(byKinds)==rank&&row.rank(!byKinds)==8-rank&&row.name().equals("Diner"+i),"stable ranks");
                    test(row.dishes()==i+1&&row.servings()==total&&row.self()==(i==2),"joined scores");
                    test(row.favorite().equals(new TableRanks.Favorite("item"+i+"_"+i,total-i,total)),"joined favorite");
                    int y=Cookbook.FIRST_ROW+pos*Cookbook.STEP;
                    for(int x:new int[]{11,73,125,155,190,294,298}){
                        test(Cookbook.hovered(page,byKinds,x,y)==row&&Cookbook.hovered(page,byKinds,x,y+18)==row,"same row in all columns");
                        test(Cookbook.hovered(page,byKinds,x,y+19)==null,"no phantom tooltip in gap");
                    }
                }
                test(Cookbook.hovered(page,byKinds,220,170).equals(first.own()),"personal summary pinned across sort and pages");
            }
            test(Cookbook.hovered(second,byKinds,90,120)==null,"unused space on last page");
        }
        test(first.own().equals(first.dishes().get(4))&&first.own().equals(first.servings().get(2)),"same diner across ranks");
        test(Cookbook.fillWidth(new TableRanks.Favorite("apple",7,18),86)==33,"partial history percentage");
        test(Cookbook.fillWidth(TableRanks.Favorite.NONE,86)==0,"empty favorite");
        for(int sample=1;sample<=250;sample++){
            int prev=0;
            for(int hits=1;hits<=sample;hits++){
                int now=Cookbook.fillWidth(new TableRanks.Favorite("apple",hits,sample),86);
                test(now>0&&now>=prev&&now<=86&&((hits==sample)==(now==86)),"bounded and monotonic");
                prev=now;
            }
        }
    }
    public static void main(String[] args){
        combinedBoard();
        var b=new TableRanks.Book();
        UUID x=new UUID(1,1),y=new UUID(1,2),z=new UUID(1,3);
        test(b.read(x,-1).size()==0 && b.read(x,999).pages()==1,"empty");
        test(b.favorite(x).empty()&&b.read(x,0).own().favorite().empty(),"no history");
        recentMeals(x);
        for(int i=0;i<3;i++)b.serve(x,"Baker","farmersdelight:hamburger");
        b.serve(y,"Farmer","minecraft:bread"); b.serve(y,"Farmer","minecraft:apple");
        var first=b.read(x,0);
        test(first.own().favorite().equals(new TableRanks.Favorite("farmersdelight:hamburger",3,3))&&
            first.servings().getFirst().favorite().equals(first.own().favorite()),"personal and shared favorite");
        test(first.dishes().getFirst().favorite().equals(new TableRanks.Favorite("minecraft:apple",1,2)),"most recent of two foods");
        test(first.servings().getFirst().self()&&first.own().servings()==3&&first.own().dishes()==1,"repeat");
        test(first.own().servingRank()==1&&first.own().dishRank()==2&&first.dishes().getFirst().name().equals("Farmer"),"independent rankings");
        test(!b.rename(z,"Guest")&&b.rename(x,"Cook")&&!b.rename(x,"Cook"),"rename");
        b.serve(y,"Farmer","minecraft:apple");
        b.serve(z,"Cake","minecraft:cake");
        var tied=b.read(z,0);
        test(tied.servings().get(0).rank(false)==1&&tied.servings().get(1).rank(false)==1&&tied.own().servingRank()==3,"tie");
        test(tied.servings().getFirst().name().equals("Cook")&&tied.own().dishRank()==2,"tie order");
        for(int i=0;i<12;i++)b.serve(new UUID(2,i),"Diner"+i,"minecraft:cake");
        var last=b.read(x,Integer.MAX_VALUE);
        test(last.pages()==3&&last.page()==2&&last.servings().size()==5&&last.own().servingRank()==1,"page");
        var refilled=new TableRanks.Book();
        test(last.own().favorite().equals(first.own().favorite()),"visible across pages after rename");
        b.each((id,d)->refilled.restore(id,d.name,d.count,d.dishes,List.copyOf(d.recent)));
        test(refilled.read(x,1).equals(b.read(x,1)),"roundtrip");
        refilled.serve(x,"Cook","farmersdelight:hamburger");
        test(refilled.read(x,0).own().dishes()==1&&refilled.read(x,0).own().servings()==4,"after restart");
        for(int i=0;i<5;i++){
            test(Cookbook.groupAt(13,54+i*26)==i,"hover");
            test(Cookbook.recordAt(170,69+i*20)==i,"name");
        }
        test(!Cookbook.PREV.has(255,199)&&Cookbook.DIET.has(149,15)&&Cookbook.STATS.has(209,15),"controls");
        test(Cookbook.FAVORITE.has(23,196)&&Cookbook.FAVORITE.has(276,199)&&!Cookbook.FAVORITE.has(180,181),"favorite strip");
        System.out.println("PASS: combined rows, 2 sorts, pinned ranks, page 1/2, 31375 shares, legacy saves, 250/251, 2500 rolling checks, ties, UUIDs, reload, hover");
    }
}

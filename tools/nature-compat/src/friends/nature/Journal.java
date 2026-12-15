package friends.nature;

import friends.maritime.FishingLedger.Catch;
import java.util.*;
import net.minecraft.nbt.*;

/** Stored with the existing overworld ledger. One aggregate per player, one best per player and species. */
public final class Journal {
    public interface Source { void friends$read(CompoundTag tag); String friends$snapshot(UUID viewer,int requested); }
    private record Sum(long count,long grams) {
        Sum plus(int grams){return new Sum(count+1,this.grams+grams);}
    }
    private record Season(List<Catch> best,Map<UUID,Sum> totals){}
    private final NavigableMap<Integer,Season> past=new TreeMap<>();
    private final Map<UUID,Sum> current=new HashMap<>(), lifetime=new HashMap<>();
    public void add(UUID id,int grams){
        current.put(id,current.getOrDefault(id,new Sum(0,0)).plus(grams));
        lifetime.put(id,lifetime.getOrDefault(id,new Sum(0,0)).plus(grams));
    }
    public void close(int number,Collection<Catch> records){
        past.put(number,new Season(List.copyOf(records),Map.copyOf(current)));
        current.clear();
    }
    private static ListTag sums(Map<UUID,Sum> map){
        ListTag list=new ListTag();
        map.forEach((id,sum)->{
            CompoundTag t=new CompoundTag();t.putUUID("id",id);t.putLong("n",sum.count);t.putLong("g",sum.grams);list.add(t);
        });
        return list;
    }
    private static void readSums(CompoundTag t,String key,Map<UUID,Sum> map){
        for(Tag item:t.getList(key,Tag.TAG_COMPOUND)){
            var v=(CompoundTag)item;
            if(v.hasUUID("id"))map.put(v.getUUID("id"),new Sum(v.getLong("n"),v.getLong("g")));
        }
    }
    public void save(CompoundTag root){
        CompoundTag j=new CompoundTag();j.put("current",sums(current));j.put("all",sums(lifetime));
        ListTag archive=new ListTag();
        past.forEach((no,s)->{
            CompoundTag t=new CompoundTag();t.putInt("season",no);t.put("sums",sums(s.totals));
            ListTag list=new ListTag();
            for(var c:s.best){
                var v=new CompoundTag();v.putUUID("id",c.player());v.putString("name",c.name());
                v.putString("fish",c.species());v.putInt("g",c.grams());v.putLong("order",c.order());list.add(v);
            }
            t.put("best",list);archive.add(t);
        });
        j.put("past",archive);root.put("friends_journal",j);
    }
    public void load(CompoundTag root){
        var j=root.getCompound("friends_journal");
        readSums(j,"current",current);readSums(j,"all",lifetime);
        for(Tag item:j.getList("past",Tag.TAG_COMPOUND)){
            var t=(CompoundTag)item;var sums=new HashMap<UUID,Sum>();readSums(t,"sums",sums);
            var best=new ArrayList<Catch>();
            for(Tag entry:t.getList("best",Tag.TAG_COMPOUND)){
                var v=(CompoundTag)entry;
                if(v.hasUUID("id"))best.add(new Catch(v.getUUID("id"),v.getString("name"),v.getString("fish"),v.getInt("g"),v.getLong("order")));
            }
            past.put(t.getInt("season"),new Season(best,sums));
        }
    }
    private static final class Angler {
        String name="";long order=-1;
        final long[] points=new long[6];
        Angler(Sum s){if(s!=null){points[0]=s.count;points[1]=s.grams;points[5]=s.grams/Math.max(1,s.count);}}
    }
    private static String clean(String name){
        String value=name.replaceAll("\\p{Cntrl}","");
        return value.substring(0,Math.min(16,value.length()));
    }
    /** RR already counted catches before the introduction of the mass ledger. Never add those totals twice. */
    public static String historicCounts(String snapshot,Map<String,Integer> scores){
        if(!snapshot.startsWith("-1\t")||scores.isEmpty())return snapshot;
        var valid=scores.entrySet().stream().filter(e->e.getValue()>0&&!e.getKey().startsWith("#"))
            .sorted(Map.Entry.<String,Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey)).toList();
        if(valid.isEmpty())return snapshot;
        String[] parts=snapshot.split("\n",2),header=parts[0].split("\t",-1);
        header[3]=Long.toString(valid.stream().mapToLong(e->e.getValue()).sum());
        var result=new StringBuilder(String.join("\t",header)).append("\tRR");
        if(parts.length==2)for(String line:parts[1].split("\n"))if(!line.startsWith("#0\t"))result.append('\n').append(line);
        valid.stream().limit(5).forEach(e->result.append("\n#0\t").append(clean(e.getKey())).append('\t').append(e.getValue()));
        return result.toString();
    }
    public String snapshot(UUID viewer,int requested,int number,Collection<Catch> season,Collection<Catch> all){
        int period=requested==-1?-1:past.containsKey(requested)?requested:number;
        var previous=past.get(period);
        Collection<Catch> best=period==-1?all:previous==null?season:previous.best;
        var totals=period==-1?lifetime:previous==null?current:previous.totals;
        var players=new TreeMap<UUID,Angler>();
        var byFish=new TreeMap<String,List<Catch>>();
        var caught=new TreeSet<String>();
        for(var c:all)if(c.player().equals(viewer))caught.add(c.species());
        for(var c:best){
            var a=players.computeIfAbsent(c.player(),id->new Angler(totals.get(id)));
            if(a.order<c.order()){a.name=clean(c.name());a.order=c.order();}
            a.points[2]++;a.points[4]=Math.max(a.points[4],c.grams());
            byFish.computeIfAbsent(c.species(),k->new ArrayList<>()).add(c);
        }
        var text=new StringBuilder().append(period).append('\t').append(number).append('\t')
            .append(past.isEmpty()?number:past.firstKey()).append('\t')
            .append(totals.values().stream().mapToLong(Sum::count).sum()).append('\t')
            .append(totals.values().stream().mapToLong(Sum::grams).sum()).append('\t')
            .append(players.size()).append('\t').append(byFish.size()).append('\t').append(String.join(",",caught));
        for(var e:byFish.entrySet()){
            var list=e.getValue();
            list.sort(Comparator.comparingInt(Catch::grams).reversed().thenComparingLong(Catch::order).thenComparing(c->c.player().toString()));
            players.get(list.get(0).player()).points[3]++;
            for(var c:list.subList(0,Math.min(3,list.size())))
                text.append('\n').append(e.getKey()).append('\t').append(clean(c.name())).append('\t').append(c.grams());
        }
        for(int i=0;i<6;i++){
            int metric=i;
            players.values().stream().filter(a->a.points[metric]>0)
                .sorted(Comparator.<Angler>comparingLong(a->a.points[metric]).reversed().thenComparing(a->a.name,String.CASE_INSENSITIVE_ORDER))
                .limit(5).forEach(a->text.append("\n#").append(metric).append('\t').append(a.name).append('\t').append(a.points[metric]));
        }
        return text.toString();
    }
}

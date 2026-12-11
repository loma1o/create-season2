package friends.maritime;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-owned records: UUID identity, one personal best per species and period. */
public final class FishingLedger extends SavedData {
    public record Catch(UUID player, String name, String species, int grams, long order) {}
    private final Map<String,Catch> season=new HashMap<>(), alltime=new HashMap<>();
    private final Map<UUID,Long> credit=new HashMap<>();
    private final Map<String,List<Catch>> cachedTop=new HashMap<>();
    public final Map<String,Integer> legacyRecords=new TreeMap<>();
    public int seasonNumber=1;
    public boolean migrated;
    private long sequence;
    public static FishingLedger get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new Factory<>(FishingLedger::new,FishingLedger::load),"friends_fishing");
    }
    public static String kg(int grams) {return String.format(Locale.ROOT,"%d.%03d",grams/1000,grams%1000);}
    public void caught(UUID player,String name,String species,int grams) {
        if(grams<=0||!FishingSpecies.NAMES.containsKey(species))return;
        Catch value=new Catch(player,name,species,grams,++sequence);
        update(season,value);update(alltime,value);
        for(boolean lifetime:List.of(false,true)) {cachedTop.remove(lifetime+":"+species);cachedTop.remove(lifetime+":");}
        setDirty();
    }
    private static void update(Map<String,Catch> map,Catch value) {
        String key=value.player()+":"+value.species();
        var old=map.get(key);
        if(old==null||old.grams()<value.grams())map.put(key,value);
        // Keep the original tie order, but refresh the offline name after a rename.
        else if(!old.name().equals(value.name()))map.put(key,new Catch(old.player(),value.name(),old.species(),old.grams(),old.order()));
    }
    public List<Catch> top(boolean lifetime,String species) {
        String key=lifetime+":"+species;var cached=cachedTop.get(key);if(cached!=null)return cached;
        Map<UUID,Catch> players=new HashMap<>();
        Comparator<Catch> ranking=Comparator.comparingInt(Catch::grams).reversed()
            .thenComparingLong(Catch::order).thenComparing(c->c.player().toString());
        for(var value:(lifetime?alltime:season).values()) {
            if(!species.isEmpty()&&!species.equals(value.species()))continue;
            var old=players.get(value.player());
            if(old==null||ranking.compare(value,old)<0)players.put(value.player(),value);
        }
        var result=players.values().stream().sorted(ranking).limit(3).toList();cachedTop.put(key,result);return result;
    }
    public long addCredit(UUID player,long grams) {
        long total=Math.addExact(credit.getOrDefault(player,0L),grams);
        credit.put(player,total%1000);setDirty();return total/1000;
    }
    public long credit(UUID player) {return credit.getOrDefault(player,0L);}
    public void nextSeason() {season.clear();cachedTop.keySet().removeIf(key->key.startsWith("false:"));seasonNumber++;setDirty();}
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup) {
        tag.putInt("schema",1);tag.putBoolean("migrated",migrated);tag.putInt("season",seasonNumber);tag.putLong("sequence",sequence);
        tag.put("current",write(season));tag.put("alltime",write(alltime));
        CompoundTag legacy=new CompoundTag();legacyRecords.forEach(legacy::putInt);tag.put("legacy",legacy);
        ListTag balances=new ListTag();
        credit.forEach((id,amount)->{CompoundTag n=new CompoundTag();n.putUUID("player",id);n.putLong("grams",amount);balances.add(n);});
        tag.put("credit",balances);return tag;
    }
    private static ListTag write(Map<String,Catch> records) {
        ListTag result=new ListTag();
        records.values().stream().sorted(Comparator.comparing(c->c.player()+":"+c.species())).forEach(c->{
            CompoundTag n=new CompoundTag();n.putUUID("player",c.player());n.putString("name",c.name());n.putString("species",c.species());
            n.putInt("grams",c.grams());n.putLong("order",c.order());result.add(n);
        });return result;
    }
    public static FishingLedger load(CompoundTag tag,HolderLookup.Provider lookup) {
        var result=new FishingLedger();result.migrated=tag.getBoolean("migrated");result.seasonNumber=Math.max(1,tag.getInt("season"));result.sequence=tag.getLong("sequence");
        read(tag.getList("current",Tag.TAG_COMPOUND),result.season);read(tag.getList("alltime",Tag.TAG_COMPOUND),result.alltime);
        var legacy=tag.getCompound("legacy");for(String key:legacy.getAllKeys())if(FishingSpecies.NAMES.containsKey(key))result.legacyRecords.put(key,legacy.getInt(key));
        for(Tag item:tag.getList("credit",Tag.TAG_COMPOUND)) {var n=(CompoundTag)item;if(n.hasUUID("player"))result.credit.put(n.getUUID("player"),Math.floorMod(n.getLong("grams"),1000L));}
        return result;
    }
    private static void read(ListTag list,Map<String,Catch> into) {
        for(Tag item:list) {var n=(CompoundTag)item;
            if(n.hasUUID("player")&&FishingSpecies.NAMES.containsKey(n.getString("species"))&&n.getInt("grams")>0)
                update(into,new Catch(n.getUUID("player"),n.getString("name"),n.getString("species"),n.getInt("grams"),n.getLong("order")));
        }
    }
}

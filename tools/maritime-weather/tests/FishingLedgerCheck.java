import friends.maritime.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;

public class FishingLedgerCheck {
    static int checks;
    static void check(boolean value,String what) {checks++;if(!value)throw new AssertionError(what);}
    static CompoundTag fish(String species,int weight,boolean grams) {
        var result=new CompoundTag();result.putString("species",species);result.putInt("w",weight);result.putBoolean("weighed",true);result.putBoolean("grams",grams);return result;
    }
    public static void main(String[] args) {
        var a=new UUID(0,1);var b=new UUID(0,2);var c=new UUID(0,3);var d=new UUID(0,4);
        var ledger=new FishingLedger();ledger.caught(a,"First","cod",4000);ledger.caught(b,"Second","cod",4000);
        ledger.caught(c,"Third","cod",3999);ledger.caught(d,"Fourth","cod",1000);
        check(ledger.top(false,"cod").stream().map(FishingLedger.Catch::player).toList().equals(List.of(a,b,c)),"ties go to earlier catch; only top3 distinct UUIDs");
        ledger.caught(a,"Renamed","cod",5000);ledger.caught(a,"Renamed","cod",1000);
        check(ledger.top(false,"cod").getFirst().grams()==5000,"smaller catch cannot overwrite personal best");
        ledger.caught(a,"Renamed","salmon",6000);
        check(ledger.top(false,"").size()==3&&ledger.top(false,"").getFirst().grams()==6000,"overall pier board deduplicates player across species");
        ledger.caught(d,"Fourth","not_a_species",999999);
        check(ledger.top(false,"").getFirst().grams()==6000,"unknown species rejected");
        ledger.migrated=true;ledger.legacyRecords.put("cod",6200);ledger.addCredit(a,732);
        var copy=FishingLedger.load(ledger.save(new CompoundTag(),null),null);
        check(copy.top(false,"").equals(ledger.top(false,""))&&copy.top(true,"cod").equals(ledger.top(true,"cod")),"NBT roundtrip retains UUID/name/species/weight/tie order");
        check(copy.migrated&&copy.credit(a)==732,"migration flag and fractional balance persist");
        check(copy.legacyRecords.get("cod")==6200,"frozen historical records survive NBT roundtrip");
        copy.nextSeason();check(copy.top(false,"").isEmpty()&&copy.top(true,"cod").size()==3&&copy.seasonNumber==2,"season reset preserves lifetime records");
        check(copy.credit(a)==732,"season reset preserves money");
        copy.caught(d,"Fourth","cod",100);check(copy.top(false,"cod").getFirst().player().equals(d)&&copy.top(true,"cod").getFirst().player().equals(a),"separate current/alltime rankings");
        for(int grams:new int[]{1,10,99,100,999,1000,1001,1999,25000})check(FishingLedger.kg(grams).matches("[0-9]+\\.[0-9]{3}"),"three decimal formatting");
        check(FishingLedger.kg(1001).equals("1.001"),"leading fractional zeros");
        var bounty=new CompoundTag();var old=fish("cod",37,false);var fresh=fish("cod",3700,true);
        check(FishingService.grams(old)==3700&&FishingService.grams(fresh)==3700,"legacy tenths/new grams same physical weight");
        var root=new CompoundTag();root.putString("another_mod","keep");old.putInt("extra",42);root.put("reelrivals",old);
        var migrated=FishingService.migrateData(root);
        check(migrated.getString("another_mod").equals("keep")&&migrated.getCompound("reelrivals").getInt("extra")==42,"migration preserves unrelated NBT");
        check(migrated.getCompound("reelrivals").getInt("w")==3700&&migrated.getCompound("reelrivals").getBoolean("grams"),"legacy numeric data converted and marked");
        check(FishingService.migrateData(migrated)==null&&root.getCompound("reelrivals").getInt("w")==37,"migration idempotence; input tag not mutated");
        var lore=FishingService.migrateLore(List.of(net.minecraft.network.chat.Component.literal("Keep this lore"),net.minecraft.network.chat.Component.literal("Weight: 3.7 kg")),3700);
        check(lore.getFirst().getString().equals("Keep this lore")&&lore.getLast().getString().equals("Weight: 3.700 kg"),"weight line updated, other lore preserved");
        check(FishingService.saleValue(old,2,bounty)==7400&&FishingService.saleValue(fresh,2,bounty)==7400,"legacy/new sale parity");
        bounty.putBoolean("active",true);bounty.putString("species","cod");
        check(FishingService.saleValue(fresh,2,bounty)==14800,"native bounty premium retained");
        check(FishingService.saleValue(fish("salmon",3700,true),2,bounty)==7400,"premium only for target species");
        check(FishingService.saleValue(fish("unknown",3700,true),2,bounty)==0,"unrelated custom item not sold");
        check(FishingService.saleValue(fish("cod",0,true),2,bounty)==0,"unknown legacy weight not invented");
        var single=new FishingLedger();var bulk=new FishingLedger();long paid=0;
        for(int g:new int[]{1,499,500,700,400,3000,239})paid+=single.addCredit(a,g);
        long bulkPaid=bulk.addCredit(a,5339);
        check(paid==bulkPaid&&single.credit(a)==bulk.credit(a)&&paid==5&&single.credit(a)==339,"separate vs bulk exact payment and remainder");
        for(int min=1;min<=5;min++)for(int max=min;max<=7;max++) {
            int n=max-min+1;int[] counts=new int[n];
            for(int x=0;x<n;x++)for(int y=0;y<n;y++)for(int z=0;z<n;z++) {
                final int[] rolls={x,y,z};final int[] index={0};
                int rolled=FishingService.roll(min,max,bound->{check(bound==n,"inclusive roll bounds");return rolls[index[0]++];});
                check(index[0]==3,"exactly three samples");counts[rolled-min]++;
            }
            for(int i=0;i<n;i++)check(counts[i]==(n-i)*(n-i)*(n-i)-(n-i-1)*(n-i-1)*(n-i-1),"actual shipped min-of3 sampler follows exact distribution");
        }
        check(FishingSpecies.NAMES.size()==31,"31 unique species, including3 UA");
        System.out.println("PASS "+checks+" ledger/identity/period/NBT/grams/legacy-sale/fraction-credit/bounty/actual-sampler assertions; no world launched");
    }
}

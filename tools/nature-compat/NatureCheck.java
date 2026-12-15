import friends.maritime.*;
import friends.nature.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.*;
import java.nio.file.*;
import java.util.*;
public class NatureCheck {
 static int checks;
 static void check(boolean value,String what){checks++;if(!value)throw new AssertionError(what);}
 public static void main(String[] args)throws Exception {
  check(FishingSpecies.NAMES.size()==82,"old and new categories coexist");
  check(new ArrayList<>(FishingSpecies.NAMES.keySet()).get(30).equals("ua_lionfish"),"old stable display order");
  check(FishCatalog.ITEMS.size()==52&&FishCatalog.NAMES.size()==51,"all native HA rod fish covered");
  for(String raw:List.of("{}","{reelrivals:{species:cod,common:1b,unweighed:1b}}"))check(FishRules.replaceable(TagParser.parseTag(raw)),"ordinary fresh fish can become new species");
  for(String raw:List.of("{reelrivals:{species:king_sturgeon,unweighed:1b}}","{reelrivals:{species:cod,common:1b,weighed:1b}}","{reelrivals:{species:ua_pike,unweighed:1b,ua:1b}}"))check(!FishRules.replaceable(TagParser.parseTag(raw)),"rare, prior or foreign trophy never replaced");
  for(var entry:FishCatalog.ITEMS.entrySet()){
   check(FishingCompat.species(ResourceLocation.parse(entry.getKey())).equals(entry.getValue()),"live transformed mapping");
   check(FishingSpecies.NAMES.containsKey(entry.getValue()),"category has a display name");
   var root=new CompoundTag();root.putString("another_mod","retain");FishingCompat.mark(root,entry.getValue());
   check(root.getString("another_mod").equals("retain")&&root.getCompound("reelrivals").getBoolean("unweighed"),"new genuine catch markers preserve components");
   var before=root.copy();FishingCompat.mark(root,"other");check(root.equals(before),"repeat processing never retags");
  }
  for(var id:List.of("hybrid_aquatic:carp_bucket","hybrid_aquatic:cooked_tuna","fintastic:guppy_bucket"))
   check(FishingCompat.species(ResourceLocation.parse(id))==null,"bucket/cooked fish is not a new rod catch");
  for(String prior:List.of("species","weighed","unweighed")){
   var root=new CompoundTag();var reel=new CompoundTag();reel.putString(prior,"existing");root.put("reelrivals",reel);var copy=root.copy();
   FishingCompat.mark(root,"ha_carp");check(root.equals(copy),"existing catch state retained");
  }
  for(var path:Files.walk(Path.of(args[0])).filter(p->p.toString().endsWith(".mcfunction")).toList()){
   for(var line:Files.readAllLines(path)){
    int start=line.indexOf("nbt=");if(start<0)continue;int end=line.indexOf("]",start);TagParser.parseTag(line.substring(start+4,end));checks++;
   }
  }
var ids=new HashSet<String>();
  int candidates=0;
  for(var f:Atlas.ALL){
   check(ids.add(f.id())&&FishingSpecies.NAMES.containsKey(f.id()),"unique UI id "+f.id());
   check(f.min()>0&&f.max()>f.min(),"weight range");
   if(f.id().startsWith("ha_")||f.id().startsWith("ua_")){
    var fn=Files.readString(Path.of(args[0],"species",f.id()+".mcfunction"));
    check(fn.contains("min:"+f.min()+",max:"+f.max()+"}"),"actual weight "+f.id());
   }
   if(f.weight()==0)continue;
   candidates++;
   boolean sea="WBO".contains(f.zone());
   int base=f.chance(sea,!sea,sea,sea,"-",false,false,false);
   check(base>0&&f.chance(sea,!sea,sea,sea,f.season(),false,false,false)>base,"reachable and seasonal");
   check(f.chance(!sea,sea,false,false,"WINTER",true,true,true)==0,"wrong water");
   if(f.bonus().equals("S"))check(f.chance(sea,!sea,sea,sea,"-",false,true,true)==base*3,"storm bonus");
  }
  check(ids.equals(FishingSpecies.NAMES.keySet())&&candidates==52,"complete UI and selection");
  var ledger=new FishingLedger();
  var player=UUID.randomUUID();
  ledger.caught(player,"Alex","ha_carp",15000);
  ledger.caught(player,"Alex","ha_carp",5000);
  check(ledger.top(false,"ha_carp").get(0).grams()==15000&&ledger.top(true,"ha_carp").size()==1,"legacy record above new maximum preserved");
  System.out.println("PASS "+checks+" native transformed catalog, provenance marker and command SNBT checks; no game/world launched");
 }
}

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
  check(CaveRules.creeperPermille(61)==0&&CaveRules.creeperPermille(60)==300&&
    CaveRules.creeperPermille(-40)==400&&CaveRules.creeperPermille(-140)==500&&CaveRules.creeperPermille(-256)==500,"depth curve");
  for(int y=60;y>=-256;y--) {
   int count=0;
   for(int roll=0;roll<1000;roll++)if(roll<CaveRules.creeperPermille(y))count++;
   check(count==Math.min(500,360-y),"creeper odds by height");
  }
  for(String id:new String[]{"centipede_stalker","silverfish_spectre","millipede_marauder","beetle_bulwark","moth_moontracker"})
   check(Arthropods.mob("arphex",id),"ArPhEx coverage");
  check(Arthropods.mob("friends_nature_compat","cave_centipede")&&Arthropods.mob("naturalist","desert_scorpion"),"untagged mobs");
  check(Arthropods.familiar("alexsmobs","leafcutter_ant")&&Arthropods.familiar("naturalist","ant"),"ant exemptions before tags");
  check(!Arthropods.sound("alexsmobs","leafcutter_ant_queen_hurt")&&!Arthropods.sound("naturalist","entity.ant.step"),"ant sounds");
  check(Arthropods.mob("arphex","ant")&&Arthropods.mob("minecraft","spider")&&Arthropods.sound("minecraft","entity.spider.step"),"keep other filters");
  check(!Arthropods.mob("naturalist","mammoth")&&!Arthropods.mob("bookofdragons","skrill"),"not arthropods");
  check(Arthropods.sound("arphex","creepy")&&Arthropods.sound("minecraft","entity.silverfish.step")&&Arthropods.sound("northstar","venus_scorpion_die"),"sounds");
  check(!Arthropods.sound("minecraft","entity.player.hurt")&&!Arthropods.sound("naturalist","entity.mammoth.ambient"),"preserve sounds");
  check(!Arthropods.mob("naturalist","crab")&&!Arthropods.mob("ecologics","coconut_crab")
   &&!Arthropods.mob("mowziesmobs","grottol")&&Arthropods.mob("arphex","crab")
   &&Arthropods.mob("thaumaturge","eldritch_crab"),"gentle crab exceptions");
  check(FishingSpecies.NAMES.size()==126,"old and new categories coexist");
  check(new ArrayList<>(FishingSpecies.NAMES.keySet()).get(30).equals("ua_lionfish"),"old stable display order");
  check(FishCatalog.ITEMS.size()==85&&FishCatalog.NAMES.size()==95&&FishCatalog.LAVA.size()==11,"all native HA rod fish covered");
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
  for(int y:new int[]{111,51,50,1,0,-200}){
   int hits=0;
   for(int roll=0;roll<100;roll++){
    String item=CavernPool.choose(y,roll);
    if(item!=null){hits++;check(FishCatalog.ITEMS.containsKey(item),"cave mapping");}
   }
   check(hits==(y>50?18:y>0?27:30),"depth pool");
  }
  int candidates=0;
  for(int i=-1;i<=4;i++)check(new friends.nature.Tension(0,123,i).radius==9+1.5f*Math.clamp(i,0,3),"rod bonus bounds");
  for(int kind=0;kind<5;kind++)for(int seed=0;seed<32;seed++)for(int rank=1;rank<=3;rank++){
   var line=new friends.nature.Tension(kind,seed,rank);
   var idle=new friends.nature.Tension(kind,seed,rank);
   while(line.age<line.length){
    check(line.center()-line.radius>0&&line.center()+line.radius<100,"zone on bar");
    line.step((line.pos<line.center())!=line.inverted());idle.step(true);
   }
   check(friends.nature.Tension.grade(line.good,line.length)==2,"enchanted perfect");
   check(friends.nature.Tension.grade(idle.good,idle.length)==0,"holding alone must not win");
  }
  for(var f:Atlas.ALL){
   check(ids.add(f.id())&&FishingSpecies.NAMES.containsKey(f.id()),"unique UI id "+f.id());
   check(f.min()>0&&f.max()>f.min(),"weight range");
   if(f.zone().equals("L")){
    check(f.id().equals(FishCatalog.LAVA.get(f.item()))&&f.weight()==0,"lava only");
    check(Guide.matches(f,10,0,"")&&!Guide.matches(f,5,0,"")&&!Guide.matches(f,0,2,""),"lava filters");
    check(FishingCompat.species(ResourceLocation.parse(f.item()))==null,"no vanilla double credit");
   } else check(!Guide.matches(f,10,0,""),"no ordinary fish in lava filter");
   if(f.id().startsWith("aq_")||f.id().equals("cc_koi")||f.zone().equals("C")||f.id().startsWith("nd_")||f.id().startsWith("ha_")||f.id().startsWith("ua_")){
    var fn=Files.readString(Path.of(args[0],"species",f.id()+".mcfunction"));
    check(fn.contains("min:"+f.min()+",max:"+f.max()+"}"),"actual weight "+f.id());
   }
   check(Guide.matches(f,11,0,"")==f.zone().equals("C"),"underground filter");
   if(f.zone().equals("C")){
    check(!Guide.matches(f,1,0,"")&&f.chance(false,false,false,false,"-",false,false,false)==0,"exclusive habitat");
    continue;
   }
   if(f.weight()==0)continue;
   candidates++;
   if(Set.of("ha_golden_dorado","ha_oarfish").contains(f.id())){
    for(String season:List.of("WINTER","AUTUMN","SUMMER","SPRING"))for(int weather=0;weather<3;weather++)for(int zone=0;zone<3;zone++){
     boolean expected=f.id().equals("ha_oarfish")?zone==2&&weather==2:zone==0&&season.equals("AUTUMN")&&weather>0;
     check((f.chance(zone>0,zone==0,false,zone==2,season,false,weather>0,weather==2)>0)==expected,"weather and habitat "+f.id());
    }
    continue;
   }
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
var old=ledger.save(new CompoundTag(),null);
  old.remove("friends_journal");
  var book=FishingLedger.load(old,null);
  var journal=(Journal.Source)(Object)book;
  String first=journal.friends$snapshot(player,0);
  check(first.startsWith("1\t1\t1\t0\t0\t1\t1\tha_carp\n"),"old best, no fabricated totals");
  UUID other=UUID.randomUUID();
  book.caught(player,"Alex","cod",1234);
  book.caught(player,"Alex","cod",200);
  book.caught(other,"Sam","cod",1234);
  book.caught(other,"Sam","absent",500);
  book.caught(other,"Sam","cod",-1);
  String live=journal.friends$snapshot(player,0);
  check(live.startsWith("1\t1\t1\t3\t2668\t2\t2\tcod,ha_carp\n"),"counts include repeat catch, exclude invalid");
  check(live.contains("cod\tAlex\t1234\ncod\tSam\t1234"),"tie order");
  check(live.contains("#0\tAlex\t2")&&live.contains("#1\tAlex\t1434")&&live.contains("#2\tAlex\t2")
    &&live.contains("#3\tAlex\t2")&&live.contains("#4\tAlex\t15000")&&live.contains("#5\tAlex\t717"),"six stats");
  book.nextSeason();
  book.caught(other,"Sam","ha_tuna",5600);
  var copy=FishingLedger.load(book.save(new CompoundTag(),null),null);
  var fresh=(Journal.Source)(Object)copy;
  check(fresh.friends$snapshot(player,1).equals(live.replaceFirst("^1\t1","1\t2")),"archive survives restart");
  check(fresh.friends$snapshot(player,0).startsWith("2\t2\t1\t1\t5600\t1\t1\tcod,ha_carp\n"),"season reset and permanent collection");
  check(fresh.friends$snapshot(other,-1).startsWith("-1\t2\t1\t4\t8268\t2\t3\tcod,ha_tuna\n"),"alltime after restart, private collection");
  for(var f:Atlas.ALL){
   check(Guide.matches(f,0,0,"")&&(Guide.matches(f,0,3,"")!=f.zone().equals("L")),"eligible in storm filter");
   check(Guide.rarity(f)>=0&&Guide.rarity(f)<4,"valid color");
   check(Guide.matches(f,0,1,"")==(!f.zone().equals("L")&&!Set.of("storm_marlin","thunderfin","ha_oarfish","ha_golden_dorado").contains(f.id())),"clear");
   check(Guide.matches(f,0,2,"")==(!f.zone().equals("L")&&!Set.of("thunderfin","ha_oarfish").contains(f.id())),"rain");
  }
  check(Atlas.ALL.stream().filter(f->Guide.matches(f,7,5,"тунец")).anyMatch(f->f.id().equals("ha_tuna")),"combined filter");
  check(Atlas.ALL.stream().noneMatch(f->Guide.matches(f,1,0,"тунец")),"no ocean tuna in rivers");
  var historical=Journal.historicCounts(fresh.friends$snapshot(player,-1),Map.of("Alex",88,"Sam",20,"#sys",99));
  check(historical.startsWith("-1\t2\t1\t108\t8268")&&historical.contains("#0\tAlex\t88")&&!historical.contains("#0\tAlex\t2")&&historical.contains("#1\tSam\t6834"),"RR counts replace partial count without changing grams");
  check(Journal.historicCounts(live,Map.of("Alex",88)).equals(live),"season count untouched");
  for(var entry:FishCatalog.LAVA.entrySet()){
   book.caught(player,"Alex",entry.getValue(),1855);
   check(FishingLedger.load(book.save(new CompoundTag(),null),null).top(false,entry.getValue()).get(0).grams()==1855,"lava reload");
  }
  for(int ticks:new int[]{0,24000,72000,143999,144000,240000,Integer.MAX_VALUE}) for(int roll=0;roll<4;roll++) check(friends.nature.CaveRules.allowNight(ticks,roll)==(ticks>=144000&&roll==0),"phantoms");
  check(friends.nature.CaveRules.defaultChance("mimic_chance",10)==3 && friends.nature.CaveRules.defaultChance("primed_mimic_chance",10)==0,"odds");
  check(friends.nature.CaveRules.eligible("chests/simple_dungeon")&&!friends.nature.CaveRules.eligible("chests/village/village_house")&&!friends.nature.CaveRules.eligible("chests/spawn_bonus_chest"),"chests");
  for(int kind=0;kind<5;kind++) for(int seed=-100;seed<=100;seed++){
   var f=new friends.nature.Tension(kind,seed);
   var still=new friends.nature.Tension(kind,seed);
   while(f.age<f.length){
    f.step((f.pos<f.center())!=f.inverted());still.step(true);
    check(f.center()>=13&&f.center()<=87&&f.pos>=0&&f.pos<=100,"reel bounds");
   }
   check(friends.nature.Tension.grade(f.good,f.length)==2,"reachable perfect "+kind+" "+seed);
   check(friends.nature.Tension.grade(still.good,still.length)==0,"no AFK perfect");
  }
  for(int i=0;i<=100;i++){
   int grade=friends.nature.Tension.grade(i,100);
   check(grade==(i>=67?2:i>=34?1:0),"threshold");
   check(friends.nature.Tension.streak(7,grade)==(i>=67?8:0),"streak reset");
   check(friends.nature.Tension.skin(i)==(i==100?1:0),"cosmetics");
  }
  for(int t=48;t<=76;t++)for(int h=0;h<=t;h++)
   check(friends.nature.Tension.grade(h,t)==(h>=Math.ceil(2*t/3.0)?2:h>=Math.ceil(t/3.0)?1:0),"exact thirds");
  for(int i=0;i<=1001;i++){
   check(friends.nature.Tension.skin(i)==(i>=1000?3:i>=300?2:i>=100?1:0),"gear");
   check(friends.nature.Tension.frame(i)==(i>=100?6:i>=50?5:i>=30?4:i>=20?3:i>=10?2:i>=5?1:0),"frames");
  }
  System.out.println("PASS "+checks+" native transformed catalog, provenance marker and command SNBT checks; no game/world launched");
 }
}

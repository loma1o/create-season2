import friends.nature.CavePolicy;
import java.util.zip.ZipFile;
import static friends.nature.CavePolicy.*;

public final class CaveCheck{
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  check(!ours("vanilla")&&!ours("mod/friends_nature_compat")&&ours("mod/caverns_and_chasms"));
  check(!underground(-1)&&underground(0)&&underground(60)&&!underground(61));
  int kept=0,blocked=0,recipes=0;
  try(var z=new ZipFile(args[0])){
   for(String path:z.stream().map(x->x.getName()).filter(x->x.startsWith("data/")&&x.endsWith(".json")).toList()){
    var p=path.split("/",3);
    boolean keep=allow(p[1],p[2]);
    if(keep)kept++;else blocked++;
    if(p[2].startsWith("recipe/")&&keep){recipes++;check(p[1].equals("caverns_and_chasms"));}
    if(p[2].startsWith("neoforge/biome_modifier/") || p[2].startsWith("worldgen/structure_set/")||
        p[1].equals("minecraft")&&p[2].startsWith("worldgen/"))check(!keep);
    if(p[2].startsWith("loot_table/entities/")&&p[1].equals("caverns_and_chasms"))check(keep);
   }
  }
  check(recipes==3 && blocked>2600 && kept>100);
  int max=0;
  for(int n=0;n<=10000;n++){
   int size=Math.min(n,MAX_BATS);
   int visits=budget(size)*neighbors(size);
   check(visits<=768 && budget(size)*(MAX_HUNTERS+MAX_BLASTS)<=768);
   max=Math.max(max,visits);
   if(size>0){
    boolean[] seen=new boolean[size];
    for(int round=0;round<2;round++)for(int i=0;i<budget(size);i++)seen[(i+round*BATCH)%size]=true;
    for(boolean v:seen)check(v);
   }
  }
  System.out.println("PASS: "+kept+" retained, "+blocked+" filtered CC records, "+recipes+" recipes. 10001 flock sizes. Max "+max+" neighbour checks per "+PERIOD+" ticks.");
 }
}

import friends.maritime.FishingBalance;
import java.util.*;import java.nio.file.*;import java.util.zip.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.commands.*;
import net.minecraft.commands.functions.*;
import net.minecraft.commands.execution.*;
import com.mojang.brigadier.*;import com.mojang.brigadier.arguments.*;import com.mojang.brigadier.exceptions.*;
import static com.mojang.brigadier.builder.LiteralArgumentBuilder.literal;
import static com.mojang.brigadier.builder.RequiredArgumentBuilder.argument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;

public class BalanceCheck {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static List<String> read(ZipFile z,String path)throws Exception{return new String(z.getInputStream(z.getEntry("data/reelrivals/function/"+path+".mcfunction")).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).lines().toList();}
 static List<String> rewrite(String id,List<String> lines){return FishingBalance.rewrite(ResourceLocation.parse(id),lines);}
 static final class Source implements ExecutionCommandSource<Source> {
  final CommandDispatcher<Source> dispatcher=new CommandDispatcher<>();
  Source(){for(String name:List.of("execute","scoreboard","function","data","friends_fishing"))dispatcher.register(LiteralArgumentBuilder.<Source>literal(name).then(RequiredArgumentBuilder.<Source,String>argument("tail",StringArgumentType.greedyString()).executes(c->0)));}
  public boolean hasPermission(int p){return true;}public Source withCallback(CommandResultCallback c){return this;}
  public CommandResultCallback callback(){return CommandResultCallback.EMPTY;}public CommandDispatcher<Source> dispatcher(){return dispatcher;}
  public void handleError(CommandExceptionType t,Message m,boolean b,TraceCallbacks c){throw new AssertionError(m.getString());}
  public boolean isSilent(){return true;}
 }
 static Map<String,Integer> executeScore(List<String> lines,int weight,int mode,int frenzy) {
  var board=new HashMap<String,Integer>();board.put("#last rr.t",weight);board.put("#5 rr.const",5);board.put("#4 rr.const",4);board.put("@s rr.score",10);
  for(String raw:lines){String line=raw.strip();if(line.isEmpty()||line.startsWith("#"))continue;
   if(line.startsWith("execute if score ")){String[] a=line.split(" ");int actual=a[3].equals("#mode")?mode:a[3].equals("#frenzy")?frenzy:-1;check(a[5].equals("matches")&&a[7].equals("run"),line);if(actual!=Integer.parseInt(a[6]))continue;line=String.join(" ",Arrays.copyOfRange(a,8,a.length));}
   String[] p=line.split(" ");check(p[0].equals("scoreboard")&&p[1].equals("players"),line);
   String key=p[3]+" "+p[4];int left=board.getOrDefault(key,0);
   if(p[2].equals("add")){board.put(key,left+Integer.parseInt(p[5]));continue;}
   int right=board.get(p[6]+" "+p[7]);int value=switch(p[5]){case "="->right;case "*="->left*right;case "/="->left/right;case "+="->left+right;case ">"->Math.max(left,right);default->throw new AssertionError(line);};board.put(key,value);
  }return board;
 }
 public static void main(String[] args)throws Exception {
  int cases=0;
  try(var z=new ZipFile(args[0])) {
   var original=read(z,"catch/weigh");var patched=rewrite("reelrivals:catch/weigh",original);
   check(patched!=original,"weigh contract not found");
   check(patched.stream().filter(s->s.equals("$friends_fishing weigh $(min) $(max)")).count()==1,"gram-based min-of-three command");
   check(patched.contains("friends_fishing format")&&patched.stream().anyMatch(s->s.contains("#1000 rr.const")),"gram split and zero-padding formatter");
   check(patched.stream().noneMatch(s->s.contains("#frenzy")),"no physical frenzy multiplier");cases+=3;
   check(rewrite("other:catch/weigh",original)==original,"namespace");
   check(rewrite("reelrivals:catch/weigh_extra",original)==original,"path");
   var drift=new ArrayList<>(original);drift.replaceAll(s->s.replace("@s rr.w *= #5","@s rr.w *= #6"));check(rewrite("reelrivals:catch/weigh",drift)==drift,"no partial drift patch");cases+=3;
   // Exercise vanilla function/macro compilation with stub command roots, not a game/server.
   var source=new Source();var function=CommandFunction.fromLines(ResourceLocation.parse("reelrivals:catch/weigh"),source.dispatcher(),source,patched);
   var values=new CompoundTag();values.putInt("min",10);values.putInt("max",80);values.putString("species","ua_pike");
   var instantiated=function.instantiate(values,source.dispatcher());check(instantiated.entries().size()==patched.stream().filter(s->!s.isBlank()&&!s.startsWith("#")).count(),"macro preserves every executable line");cases++;
   var score=rewrite("reelrivals:tournament/add_score",read(z,"tournament/add_score"));
   for(int weight:new int[]{1,7,10,79,80,149,150,250})for(int mode=1;mode<=3;mode++)for(int frenzy=0;frenzy<=1;frenzy++) {
    var board=executeScore(score,weight,mode,frenzy);int points=frenzy==1?weight*5/4:weight;
    int expected=mode==1?10+points:mode==2?Math.max(10,points):11;
    check(board.get("@s rr.score")==expected,"tournament result");check(board.get("#last rr.t")==weight,"physical record value untouched");cases++;
   }
   var message=rewrite("reelrivals:tournament/frenzy_start",read(z,"tournament/frenzy_start"));
   check(message.stream().filter(s->s.contains("+25% weight-based tournament points")).count()==2,"both game messages updated");cases++;
   Files.write(Path.of(args[1],"patched-weigh.mcfunction"),patched);Files.write(Path.of(args[1],"patched-score.mcfunction"),score);
  }
  System.out.println("PASS: "+cases+" pinned source/scope/drift/macro-shape/tournament-state checks; macro parser uses stub command roots; no game/world/server launched");
 }
}

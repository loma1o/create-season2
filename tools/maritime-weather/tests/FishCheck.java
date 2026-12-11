import friends.maritime.FishingCompat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import java.util.*;
import net.minecraft.commands.*;
import net.minecraft.commands.execution.*;
import net.minecraft.commands.functions.*;
import net.minecraft.util.profiling.InactiveProfiler;
import com.mojang.brigadier.*;
import com.mojang.brigadier.exceptions.*;

public class FishCheck {
 static void require(boolean value,String what){if(!value)throw new AssertionError(what);}
 static final class Source implements ExecutionCommandSource<Source> {
  public boolean hasPermission(int p){return true;}
  public Source withCallback(CommandResultCallback c){return this;}
  public CommandResultCallback callback(){return CommandResultCallback.EMPTY;}
  public CommandDispatcher<Source> dispatcher(){return new CommandDispatcher<>();}
  public void handleError(CommandExceptionType t,Message m,boolean b,TraceCallbacks c){throw new AssertionError(m.getString());}
  public boolean isSilent(){return true;}
 }
 public static void main(String[] args)throws Exception {
  int checks=0;
  for(String fish:List.of("pike","perch","lionfish")) {
   String id=FishingCompat.species(ResourceLocation.parse("upgrade_aquatic:"+fish));
   require(id.equals("ua_"+fish),"mapping");checks++;
   var root=new CompoundTag();root.putString("another_mod","preserve");
   var old=new CompoundTag();old.putInt("extra",42);root.put("reelrivals",old);
   FishingCompat.mark(root,id);var tag=root.getCompound("reelrivals");
   require(root.getString("another_mod").equals("preserve")&&tag.getInt("extra")==42,"preserve other custom data");checks++;
   require(tag.getString("species").equals(id)&&tag.getBoolean("unweighed")&&tag.getBoolean("ua")&&!tag.getBoolean("common"),"fresh marker");checks++;
   var once=root.copy();FishingCompat.mark(root,"other");require(root.equals(once),"do not retag");checks++;
  }
  for(String item:List.of("minecraft:cod","minecraft:pike","upgrade_aquatic:pike_bucket","upgrade_aquatic:cooked_perch")) {
   require(FishingCompat.species(ResourceLocation.parse(item))==null,"unrelated item");checks++;
  }
  for(String key:List.of("weighed","unweighed","species")) {
   var root=new CompoundTag();var reel=new CompoundTag();reel.putString(key,"existing");root.put("reelrivals",reel);
   var before=root.copy();FishingCompat.mark(root,"ua_pike");require(root.equals(before),"preserve prior reel state");checks++;
  }
  require(FishingCompat.processing(ResourceLocation.parse("reelrivals:catch/process")),"exact process");checks++;
  for(String id:List.of("other:catch/process","reelrivals:catch/processing","reelrivals:catch/process/123","friends_fishing:upgrade_aquatic")) {
   require(!FishingCompat.processing(ResourceLocation.parse(id)),"scope");checks++;
  }
  // Replay actual native scheduling used by ServerFunctionManager.execute at CallFunction RETURN.
  var trace=new ArrayList<String>();var source=new Source();
  try(var context=new ExecutionContext<Source>(1000,100,InactiveProfiler.INSTANCE)) {
   var child=new PlainTextFunction<Source>(ResourceLocation.parse("test:adapter"),List.of((s,c,f)->trace.add("adapter1"),(s,c,f)->trace.add("adapter2")));
   var original=new PlainTextFunction<Source>(ResourceLocation.parse("test:upstream"),List.of((s,c,f)->trace.add("native1"),(s,c,f)->trace.add("native2")));
   ExecutionContext.queueInitialFunctionCall(context,original,source,CommandResultCallback.EMPTY);
   ExecutionContext.queueInitialFunctionCall(context,child,source,CommandResultCallback.EMPTY);
   context.runCommandQueue();
  }
  require(trace.equals(List.of("native1","native2","adapter1","adapter2")),"native queue order "+trace);checks++;
  if(args.length==1)for(String fish:List.of("pike","perch","lionfish")) {
   String id="ua_"+fish;
   String file=java.nio.file.Files.readString(java.nio.file.Path.of(args[0],"data/friends_fishing/function/species/"+id+".mcfunction"));
   String line=file.lines().filter(l->l.contains("catch/weigh")).findFirst().orElseThrow();
   String filter=line.substring(line.indexOf("nbt=")+4,line.indexOf("] run function"));
   var expected=net.minecraft.nbt.TagParser.parseTag(filter);
   var data=new CompoundTag();FishingCompat.mark(data,id);
   var components=new CompoundTag();components.put("minecraft:custom_data",data);
   var item=new CompoundTag();item.put("components",components);
   var entity=new CompoundTag();entity.put("Item",item);
   require(net.minecraft.nbt.NbtUtils.compareNbt(expected,entity,true),"shipped selector accepts fresh "+id);checks++;
   data.getCompound("reelrivals").putBoolean("unweighed",false);
   require(!net.minecraft.nbt.NbtUtils.compareNbt(expected,entity,true),"shipped selector rejects weighed "+id);checks++;
  }
  System.out.println("PASS: "+checks+" actual mapping/NBT preservation/scope/native queue checks; no game/world/server launched");
 }
}

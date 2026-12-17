package friends.nature;
import java.util.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import friends.maritime.FishingLedger;

@EventBusSubscriber(modid="friends_nature_compat")
public final class Reel {
 public record View(int id,int kind,int a,int b,int c) implements CustomPacketPayload {
  static final Type<View> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:reel"));
  public Type<View> type(){return ID;}
 }
 public record Move(int id,int action) implements CustomPacketPayload {
  static final Type<Move> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:pull"));
  public Type<Move> type(){return ID;}
 }
 static void register(PayloadRegistrar reg){
  var n=ByteBufCodecs.VAR_INT;
  reg.playToClient(View.ID,StreamCodec.composite(n,View::id,n,View::kind,n,View::a,n,View::b,n,View::c,View::new),
   (v,c)->ReelHud.receive(v));
  reg.playToServer(Move.ID,StreamCodec.composite(n,Move::id,n,Move::action,Move::new),(m,c)->{
   if(!(c.player() instanceof ServerPlayer p))return;
   if(m.id==0 && (m.action==2 || m.action==3)){
    data(p).putBoolean("noPacks",m.action==2);
    packs(p);
    return;
   }
   var r=pending.get(p.getUUID());
   if(r==null||r.id!=m.id||r.fish==null||!r.sent||!p.isAlive())return;

   if(m.action!=0&&m.action!=1)return;

   r.active=true;r.hold=m.action==1;
  });
 }
 static final Map<UUID,Round> pending=new HashMap<>();
 static final ThreadLocal<Round> current=new ThreadLocal<>();
 static int sequence;
 static final class Round {
  final int id=++sequence;
  final ServerPlayer player;
  int xp,age,wait,old,season;
  boolean active,hold,sent;
  ItemStack bait=ItemStack.EMPTY;
  Tension fish;
  int bonus;
  Round(ServerPlayer p){player=p;}
 }
 public static int retrieve(ServerPlayer p,ItemStack rod,java.util.function.IntSupplier run){
  if(current.get()!=null)return run.getAsInt();
  var existing=pending.get(p.getUUID());
  if(existing!=null && existing.fish!=null)return 0;
  var r=new Round(p);
  var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT,
    net.minecraft.resources.ResourceLocation.parse("friends_nature_compat:steady_hand"));
  p.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolder(key)
    .ifPresent(h->r.bonus=rod.getEnchantmentLevel(h));
  current.set(r);
  try{return run.getAsInt();}
  finally{
   current.remove();
   if(r.xp>0||r.fish!=null)pending.put(p.getUUID(),r);
  }
 }
 @SubscribeEvent public static void orb(EntityJoinLevelEvent e){
  var r=current.get();
  if(r!=null&&e.getEntity() instanceof ExperienceOrb o&&o.level()==r.player.level()&&o.distanceToSqr(r.player)<16){
   // Keep real orbs for Mending. Scale each 1..6 roll to 1..4 before computing bonuses.
   o.value=Tension.baseXp(o.getValue());
   r.xp+=o.getValue();
  }
 }
 public static boolean personal(){var r=current.get();return r!=null&&!(r.player instanceof net.neoforged.neoforge.common.util.FakePlayer);}
 public static boolean tracking(ServerPlayer p){return current.get()!=null||pending.containsKey(p.getUUID());}
 public static void spent(ServerPlayer p,ItemStack stack){
  var r=current.get();if(r==null)r=pending.get(p.getUUID());
  if(r!=null&&r.player==p&&!r.sent&&r.bait.isEmpty())r.bait=stack.copyWithCount(1);
 }
 static CompoundTag data(ServerPlayer p){
  var all=p.getPersistentData();
  if(!all.contains(Player.PERSISTED_NBT_TAG))all.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
  var tag=all.getCompound(Player.PERSISTED_NBT_TAG);
  if(!tag.contains("friendsReel"))tag.put("friendsReel",new CompoundTag());
  return tag.getCompound("friendsReel");
 }
 static CompoundTag season(ServerPlayer p,int number){
  var d=data(p);
  if(d.getInt("best")>d.getInt("lifetimeRun"))d.putInt("lifetimeRun",d.getInt("best"));
  if(d.getInt("season")!=number){d.putInt("season",number);d.putInt("run",0);d.putInt("best",0);}
  return d;
 }
 public static void caught(UUID id,String species,int number){
  var r=current.get();if(r==null)r=pending.get(id);
  if(r==null||!r.player.getUUID().equals(id)||r.fish!=null)return;
  var p=r.player;
  r.season=number;
  var d=season(p,number);r.old=d.getInt("run");d.putInt("run",0);
  int kind=switch(species){
   case "cod","lake_perch","mirror_carp"->0;
   case "silver_herring","jungle_piranha"->1;
   case "ha_tuna","sunfin_tuna","king_sturgeon"->2;
   case "midnight_eel"->3;
   default->Math.floorMod(species.hashCode(),5);
  };
  r.fish=new Tension(kind,p.getRandom().nextInt(),r.bonus);
 }
 static void send(ServerPlayer p,View v){PacketDistributor.sendToPlayer(p,v);}
 public static boolean noPacks(Object player){
  return player instanceof ServerPlayer p && data(p).getBoolean("noPacks");
 }
 static void packs(ServerPlayer p){send(p,new View(0,-4,noPacks(p)?0:1,0,0));}
 static void stats(ServerPlayer p){
  var d=season(p,FishingLedger.get(p.server).seasonNumber);
  send(p,new View(0,-3,d.getInt("lifetimeRun"),0,0));
  send(p,new View(d.getInt("season"),-2,d.getInt("run"),d.getInt("best"),d.getInt("total")));
 }
 @SubscribeEvent public static void join(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p){packs(p);stats(p);}}
 @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)pending.remove(p.getUUID());}
 @SubscribeEvent public static void stop(ServerStoppedEvent e){pending.clear();}
 @SubscribeEvent public static void tick(PlayerTickEvent.Post e){
  if(!(e.getEntity() instanceof ServerPlayer p))return;
  var r=pending.get(p.getUUID());if(r==null)return;
  if(p!=r.player||!p.isAlive()){pending.remove(p.getUUID());return;}
  if(r.fish==null){if(++r.age>40)pending.remove(p.getUUID());return;}
  var f=r.fish;
  if(!r.sent){r.sent=true;send(p,new View(r.id,f.kind,f.seed,r.old,r.bonus));return;}
  if(!r.active && ++r.wait<=35)return;
  r.active=true;
  f.step(r.hold);
  if(f.age>=f.length)finish(p,r,Tension.grade(f.good,f.length));
 }
 static void finish(ServerPlayer p,Round r,int grade){
  if(!pending.remove(p.getUUID(),r))return;
  var d=data(p);
  if(grade==2){
   d.putInt("total",d.getInt("total")+1);
   if(r.season==FishingLedger.get(p.server).seasonNumber){
    int run=Tension.streak(r.old,grade);
    d.putInt("lifetimeRun",Math.max(run,d.getInt("lifetimeRun")));
    d.putInt("run",run);d.putInt("best",Math.max(run,d.getInt("best")));
   }
  }
  AnglerPouch.award(p,grade);
  int xp=grade==2?r.xp:grade==1?(r.xp+p.getRandom().nextInt(2))/2:0;
  if(r.fish.won())xp++;
  if(xp>0)p.giveExperiencePoints(xp);
  boolean saved=!r.bait.isEmpty()&&(grade==2||grade==1&&p.getRandom().nextBoolean());
  if(saved&&!p.getInventory().add(r.bait)&&!r.bait.isEmpty())p.drop(r.bait,false);
  send(p,new View(r.id,-1,grade,xp,saved?1:0));stats(p);
 }
}

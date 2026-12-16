package friends.nature;

import java.util.*;
import static friends.nature.CavePolicy.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.*;

@EventBusSubscriber(modid="friends_nature_compat")
public final class Roost{
 static final Map<ServerLevel,Roost> ACTIVE=new WeakHashMap<>();
 private final ArrayList<Bat> bats=new ArrayList<>();
 private final ArrayList<Vec3> threats=new ArrayList<>();
 private final ArrayList<Vec3> blasts=new ArrayList<>();
 private int cursor;
 private static Roost get(ServerLevel l){return ACTIVE.computeIfAbsent(l,k->new Roost());}
 @SubscribeEvent public static void blast(ExplosionEvent.Detonate e){
  if(e.getLevel() instanceof ServerLevel l && l.dimension()==Level.OVERWORLD){
   var b=get(l).blasts;
   if(b.size()<MAX_BLASTS)b.add(e.getExplosion().center());
  }
 }
 @SubscribeEvent public static void gather(EntityTickEvent.Post e){
  var obj=e.getEntity();
  if(!(obj instanceof Bat || obj instanceof DeepHunter)||!(obj.level() instanceof ServerLevel l)||
     l.dimension()!=Level.OVERWORLD||l.getGameTime()%PERIOD!=0 || !obj.isAlive())return;
  Roost r=get(l);
  if(obj instanceof Bat bat){if(r.bats.size()<MAX_BATS)r.bats.add(bat);}
  else if(r.threats.size()<MAX_HUNTERS)r.threats.add(obj.position());
 }
 @SubscribeEvent public static void steer(LevelTickEvent.Post e){
  if(!(e.getLevel() instanceof ServerLevel l)||l.getGameTime()%PERIOD!=0)return;
  var r=ACTIVE.get(l);
  if(r==null)return;
  try{
   r.threats.addAll(r.blasts);
   int n=r.bats.size();
   for(int i=0;i<budget(n);i++)r.guide((i+r.cursor)%n,n);
   r.cursor=n==0?0:(r.cursor+BATCH)%n;
  }finally{r.bats.clear();r.threats.clear();r.blasts.clear();}
 }
 void guide(int i,int n){
  Bat b=bats.get(i);
  if(!b.isAlive()||b.isNoAi()||b.isPassenger())return;
  Vec3 pos=b.position();
  if(b.isResting() && b.getY()<b.level().getSeaLevel()-24){
   var p=b.level().getNearestPlayer(b,5);
   if(p!=null&&!p.isShiftKeyDown()&&p.getDeltaMovement().horizontalDistanceSqr()>.001&&b.hasLineOfSight(p)){
    b.setResting(false);
    b.setDeltaMovement(pos.subtract(p.position()).multiply(1,0,1).normalize().scale(.42).add(0,-.18,0));
    b.hasImpulse=true;return;
   }
  }
  for(Vec3 risk:threats){
   double d=pos.distanceToSqr(risk);
   if(d<100 && d>.01){
    // One short obstruction check at most per bat per batch.
    var here=b.blockPosition();
    if(!b.level().hasChunksAt(here.offset(-10,0,-10),here.offset(10,0,10))||
       b.level().clip(new net.minecraft.world.level.ClipContext(b.getEyePosition(),risk.add(0,.4,0),
         net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,b))
         .getType()!=net.minecraft.world.phys.HitResult.Type.MISS)break;
    b.setResting(false);
    b.setDeltaMovement(pos.subtract(risk).normalize().scale(.62).add(0,.09,0));
    b.hasImpulse=true;return;
   }
  }
  if(b.isResting()||n<2)return;
  double x=0,y=0,z=0;
  int count=0;
  for(int j=1;j<=neighbors(n)&&count<FLOCK;j++){
   var mate=bats.get((i+j)%n);
   if(mate.isResting()||!mate.isAlive())continue;
   double d=b.distanceToSqr(mate);
   if(d>100||d<.01)continue;
   var v=mate.getDeltaMovement();
   double k=d<2?-.12:.023;
   x+=(mate.getX()-b.getX())*k+v.x*.29;
   y+=(mate.getY()-b.getY())*k+v.y*.29;
   z+=(mate.getZ()-b.getZ())*k+v.z*.29;
   count++;
  }
  if(count>0){
   Vec3 v=b.getDeltaMovement().scale(.71).add(x/count,y/count,z/count);
   b.setDeltaMovement(v.lengthSqr()>.25?v.normalize().scale(.5):v);
  }
 }
}

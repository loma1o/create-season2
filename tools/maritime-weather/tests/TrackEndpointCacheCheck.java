package friends.maritime.tests;
import friends.maritime.TrackEndpointCache;import net.minecraft.world.phys.Vec3;import org.joml.Matrix3f;import java.util.*;
public class TrackEndpointCacheCheck {
 public static void main(String[] args)throws Exception {
  var c=new TrackEndpointCache();var b=new Vec3(-1,0,0);var p=Vec3.ZERO;var a=new Vec3(1,0,0);var axis=new Vec3(0,1,0);var m=new Matrix3f();Object info=new Object();
  var result=Arrays.asList(new Vec3(1,2,3),new Vec3(3,2,1),p,a);
  if(c.find(b,p,a,info,axis,m)!=null)throw new AssertionError("Initial hit");c.put(result);
  if(!c.find(new Vec3(-1,0,0),p,a,info,new Vec3(0,1,0),new Matrix3f()).equals(result))throw new AssertionError("Equal values missed");
  if(c.find(b,p,a,new Object(),axis,m)!=null)throw new AssertionError("Render info omitted");
  for(int row=0;row<3;row++)for(int col=0;col<3;col++){
   var changed=new Matrix3f(m);changed.set(col,row,changed.get(col,row)+.01f);
   if(c.find(b,p,a,info,axis,changed)!=null)throw new AssertionError("Matrix field omitted");
  }
  m.rotate(.2f,1,0,0);if(c.find(b,p,a,info,axis,m)!=null)throw new AssertionError("Mutable matrix changed cache key");m.identity();
  if(c.find(b,p,a,info,axis,m)==null)throw new AssertionError("Old matrix snapshot lost");
  for(int v=0;v<4;v++)for(int component=0;component<3;component++){
   Vec3[] values={b,p,a,axis};var old=values[v];values[v]=new Vec3(old.x+(component==0?.01:0),old.y+(component==1?.01:0),old.z+(component==2?.01:0));
   if(c.find(values[0],values[1],values[2],info,values[3],m)!=null)throw new AssertionError("Vector field omitted");
  }
  for(int i=0;i<30000;i++)if(c.find(b,p,a,info,axis,m)==null)throw new AssertionError();
  var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
  long start=bean.getThreadAllocatedBytes(Thread.currentThread().threadId());
  for(int i=0;i<100000;i++)if(c.find(b,p,a,info,axis,m)==null)throw new AssertionError();
  long bytes=bean.getThreadAllocatedBytes(Thread.currentThread().threadId())-start;
  if(bytes>1000000)throw new AssertionError("Allocating hit path: "+bytes);
  for(int i=0;i<2000;i++){var next=new Vec3(i+.1,0,0);c.find(next,p,a,info,axis,m);c.put(result);}
  var field=c.getClass().getDeclaredField("entries");field.setAccessible(true);int size=((Map)field.get(c)).size();if(size>512)throw new AssertionError("Unbounded cache");
  if(TrackEndpointCache.LOCAL.get()==null)throw new AssertionError();var first=TrackEndpointCache.LOCAL.get();
  java.util.concurrent.atomic.AtomicBoolean shared=new java.util.concurrent.atomic.AtomicBoolean();
  Thread t=new Thread(()->shared.set(TrackEndpointCache.LOCAL.get()==first));t.start();t.join();if(shared.get())throw new AssertionError("Shared cache");
  System.out.println("PASS exact vector/info/matrix inputs, matrix snapshots, bounded 512 entries, thread isolation; 100000 hits allocated "+bytes+" bytes (not a game/FPS benchmark)");
 }
}
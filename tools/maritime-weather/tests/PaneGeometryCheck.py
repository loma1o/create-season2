"""Execute the packaged GLSL ray predicates as Java against Minecraft VoxelShape.clip.
Also exercise the actual CPU map encoder with heap staging data; no OpenGL or game.
Usage: python PaneGeometryCheck.py <mod.jar> <compile.txt> <scratch directory>
"""
from pathlib import Path
import re, subprocess, sys, zipfile
jar,classpath,scratch=map(Path,sys.argv[1:])
scratch.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(jar) as archive:
    source=archive.read('friends-ground.glsl').decode()
helpers=[]
for name in ('friendsPaneAxis','friendsPaneBox'):
    start=source.index('bool '+name+'(')
    end=source.index('\n}',start)+2
    code=source[start:end].replace('bool ','static boolean ').replace('inout ','').replace('float ','double ')
    code=re.sub(r'\b(vec[23])\(',r'new \1(',code)
    helpers.append(code)
java=r'''
import static java.lang.Math.*;
import java.nio.FloatBuffer;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import friends.maritime.PaneRoofMap;
public class PaneGeometryRun {
 static class vec2 { double x,y; vec2(double x,double y){this.x=x;this.y=y;} }
 static class vec3 { double x,y,z; vec3(double x,double y,double z){this.x=x;this.y=y;this.z=z;} }
 HELPERS
 public static void main(String[] args) throws Exception {
  int checked=0,maxBoxes=0;
  for(int connections=0;connections<16;connections++) {
   var shape=Shapes.box(.4375,0,.4375,.5625,1,.5625);
   if((connections&1)!=0) shape=Shapes.or(shape,Shapes.box(.4375,0,0,.5625,1,.5));
   if((connections&2)!=0) shape=Shapes.or(shape,Shapes.box(.4375,0,.5,.5625,1,1));
   if((connections&4)!=0) shape=Shapes.or(shape,Shapes.box(0,0,.4375,.5,1,.5625));
   if((connections&8)!=0) shape=Shapes.or(shape,Shapes.box(.5,0,.4375,1,1,.5625));
   var boxes=shape.toAabbs(); maxBoxes=max(maxBoxes,boxes.size());
   if(boxes.size()>4) throw new AssertionError("Pane map capacity: "+connections);
   for(double x:new double[]{.125,.375,.5,.625,.875}) for(double z:new double[]{.125,.375,.5,.625,.875}) {
    for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) {
     if(dx==0 && dz==0) continue;
     double length=sqrt(dx*dx+dz*dz),ux=dx/length,uz=dz/length;
     double exit=min((ux>=0?1-x:x)/max(abs(ux),.000001),(uz>=0?1-z:z)/max(abs(uz),.000001));
     var origin=new vec3(x,.002,z); var direction=new vec3(ux,.5,uz);
     boolean actual=false;
     for(var box:boxes) actual|=friendsPaneBox(origin,direction,new vec3(box.minX,box.minY,box.minZ),new vec3(box.maxX,box.maxY,box.maxZ),exit);
     var start=new Vec3(x,.002,z); var end=start.add(ux*exit,.5*exit,uz*exit);
     boolean expected=shape.clip(start,end,BlockPos.ZERO)!=null;
     if(actual!=expected) throw new AssertionError("Ray mismatch: "+connections+" "+start+" wind "+dx+","+dz);
     checked++;
    }
   }
  }
  // The real map encoder, including signed ring-buffer coordinates and clearing.
  var field=PaneRoofMap.class.getDeclaredField("pixels"); field.setAccessible(true);
  var pixels=FloatBuffer.allocate(1280*256*4); field.set(null,pixels);
  var capture=PaneRoofMap.class.getDeclaredMethod("captureBoxes",List.class,int.class); capture.setAccessible(true);
  var pane=List.of(new AABB(.4375,0,0,.5625,1,1));
  PaneRoofMap.begin(null,-257,512); capture.invoke(null,pane,65); PaneRoofMap.finish();
  int at=255*4;
  if(pixels.get(at)!=-2 || pixels.get(at+1)!=2 || pixels.get(at+2)!=65 || pixels.get(at+3)!=66) throw new AssertionError("Coordinate/meta encoding");
  if(pixels.get(at+1024)!=.4375f || pixels.get(at+1026)!=.5625f) throw new AssertionError("Projection encoding");
  PaneRoofMap.begin(null,-257,512); capture.invoke(null,List.of(new AABB(0,0,0,1,1,1)),65); PaneRoofMap.finish();
  if(pixels.get(at+2)!=0 || pixels.get(at+3)!=0 || pixels.get(at+1026)!=0) throw new AssertionError("Full glass must not enable bypass");
  PaneRoofMap.begin(null,-257,512); capture.invoke(null,pane,65); capture.invoke(null,pane,66); PaneRoofMap.finish();
  if(pixels.get(at+2)!=65 || pixels.get(at+3)!=67 || pixels.get(at+2048)!=0) throw new AssertionError("Stacked pane deduplication");
  PaneRoofMap.begin(null,-257,512); PaneRoofMap.finish();
  if(pixels.get(at+3)!=0 || pixels.get(at+1026)!=0) throw new AssertionError("Removed pane must clear");
  System.out.println("PASS: "+checked+" shipped GLSL rays vs Minecraft shapes; 16 pane connections, max "+maxBoxes+" boxes; real map encoding/clearing/full glass/stacking; no GL/game");
 }
}
'''.replace('HELPERS','\n'.join(helpers))
path=scratch/'PaneGeometryRun.java'
path.write_text(java)
cp=classpath.read_text().strip()+';'+str(jar.resolve())
subprocess.run(['java','-cp',cp,str(path.resolve())],cwd=scratch.resolve(),check=True)

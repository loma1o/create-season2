"""Exercise the shipped distance transform and GLSL weight, without Minecraft/GL.
Usage: python IceEdgeCheck.py <mod.jar> <scratch directory>
"""
from pathlib import Path
import re, subprocess, sys, zipfile
jar=Path(sys.argv[1]).resolve()
scratch=Path(sys.argv[2]).resolve(); scratch.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(jar) as z:
    source=z.read('friends-sea.glsl').decode()
weight=re.search(r'float friendsIceWeight\([^}]+\}',source).group()
java=r'''
import friends.maritime.IceEdges;
import java.util.*;
public class IceEdgeRun {
 static int checks;
 static void check(boolean value,String name) { if(!value) throw new AssertionError(name); checks++; }
 static float smoothstep(double a,double b,double x) { double t=Math.clamp((x-a)/(b-a),0,1); return (float)(t*t*(3-2*t)); }
 static float mix(double a,double b,double t) { return (float)(a+(b-a)*t); }
 static WEIGHT
 static int index(int x,int z) { return (z&127)*128+(x&127); }
 static float vertex(byte[] distance,int x,int z,float cameraDistance) {
  int edge=IceEdges.REACH;
  for(int dz=-1;dz<=0;dz++) for(int dx=-1;dx<=0;dx++) edge=Math.min(edge,distance[(z+dz)*128+x+dx]);
  return friendsIceWeight((edge*255/IceEdges.REACH)/255f,cameraDistance);
 }
 public static void main(String[] args) {
  var rng=new Random(731); var ice=new boolean[128*128]; var out=new byte[ice.length];
  for(int pass=0;pass<8;pass++) {
   Arrays.fill(ice,false); int ox=-277+pass*31,oz=129-pass*17;
   var seeds=new int[20][2];
   for(var seed:seeds) { seed[0]=rng.nextInt(128); seed[1]=rng.nextInt(128); ice[index(ox+seed[0],oz+seed[1])]=true; }
   IceEdges.distances(ice,out,ox,oz);
   for(int z=0;z<128;z++) for(int x=0;x<128;x++) {
    int expected=IceEdges.REACH;
    for(var seed:seeds) expected=Math.min(expected,Math.max(Math.abs(x-seed[0]),Math.abs(z-seed[1])));
    check(out[z*128+x]==expected,"distance versus brute force, including wrapped/negative coordinates");
   }
  }
  Arrays.fill(ice,false); ice[index(0,64)]=true; IceEdges.distances(ice,out,0,0);
  check(out[64*128+127]==IceEdges.REACH,"opposite map edges must not be neighbours");
  Arrays.fill(ice,true); ice[index(64,64)]=false; IceEdges.distances(ice,out,0,0);
  for(int z=64;z<=65;z++) for(int x=64;x<=65;x++) check(vertex(out,x,z,0)==0,"one-block ice hole stays flat");
  for(int z=63;z<=65;z++) for(int x=63;x<=65;x++) ice[index(x,z)]=false;
  IceEdges.distances(ice,out,0,0);
  check(vertex(out,64,64,0)*2<.1,"small hole dampens a two-block crest below one tenth block");
  Arrays.fill(ice,false); IceEdges.distances(ice,out,0,0);
  check(vertex(out,64,64,0)==1,"open ocean amplitude unchanged");
  check(friendsIceWeight(0,32)==0 && friendsIceWeight(0,46)==1,"existing 32 to 46 block fade");
  for(int i=1;i<100;i++) check(friendsIceWeight(i/100f,0)>=friendsIceWeight((i-1)/100f,0),"smooth monotone edge recovery");
  System.out.println("PASS: "+checks+" ice distance, boundary and shipped GLSL checks; no game/GL");
 }
}
'''.replace('WEIGHT',weight)
path=scratch/'IceEdgeRun.java'; path.write_text(java,encoding='utf-8')
subprocess.run(['java','-cp',str(jar),str(path)],check=True,cwd=scratch)

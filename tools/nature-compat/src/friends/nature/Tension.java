package friends.nature;
public final class Tension {
 public int age,good,pos=50;
 public final int kind,seed,length;
 public Tension(int kind,int seed){this.kind=kind;this.seed=seed;length=48+Math.floorMod(seed,29);}
 public int center(){
  double t=age*.105+Math.floorMod(seed,63)*.1;
  double f=switch(kind){
   case 1->.67*Math.sin(t*1.6)+.31*Math.sin(t*2.7);
   case 2->.7*Math.sin(t*.85);
   case 3->Math.tanh(2*Math.sin(t*.94))*.8;
   case 4->.98*Math.sin(t*.65);
   default->.45*Math.sin(t);
  };
  return 50+(int)(f*29);
 }
 public void step(boolean hold){
  pos=Math.max(0,Math.min(100,pos+(hold?5:-4)-(kind==2?2:0)));
  age++;
  if(Math.abs(pos-center())<=13)good++;
 }
 public static int grade(int hits,int ticks){return hits*5>=ticks*4?2:hits*2>=ticks?1:0;}
 public static int streak(int old,int grade){return grade==2?old+1:0;}
 public static int skin(int count){return count>=100?3:count>=30?2:count>=10?1:0;}
}

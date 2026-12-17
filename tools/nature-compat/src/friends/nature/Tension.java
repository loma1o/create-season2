package friends.nature;
public final class Tension {
 public static final int RADIUS=9;
 public static int need(int tier){return switch(tier){case 1->100;case 2->300;case 3->1000;default->0;};}
 public static int frame(int best){return best>=100?6:best>=50?5:best>=30?4:best>=20?3:best>=10?2:best>=5?1:0;}
 public static int baseXp(int xp){return xp<=1?xp:(xp*2+2)/3;}
 public int age,good,pos=50,prevPos=50;
 public float prevCenter;
 public final int kind,seed,length;
 public final float radius;
 public Tension(int kind,int seed){this(kind,seed,0);}
 public Tension(int kind,int seed,int bonus){radius=RADIUS+1.5f*Math.max(0,Math.min(3,bonus));this.kind=kind;this.seed=seed;length=48+Math.floorMod(seed,29);prevCenter=center();}
 // One cue per round, visible for a few ticks before it affects control.
 // The heavy profile uses two alternative visual cues, never a hidden hitbox.
 public boolean reflection(){return kind==2 && (Math.floorMod(seed,10)==1||Math.floorMod(seed,10)==2);}
 public boolean mist(){return kind==2 && (Math.floorMod(seed,10)==3||Math.floorMod(seed,10)==4);}
 // Five of twenty equally likely residues per visual, disjoint from existing cues.
 public boolean fireflies(){return kind==1 && flickerSlot();}
 public boolean ripple(){return kind==4 && flickerSlot();}
 private boolean flickerSlot(){
  return switch(Math.floorMod(seed,20)){case 2,6,11,15,19->true;default->false;};
 }
 public boolean eclipse(){return kind==3 && Math.floorMod(seed,4)==1;}
 public int variation(){
  if(kind==0||bonus()||mirage()||shimmer()||reflection()||mist()||eclipse()||ripple()||fireflies())return 0;
  return 1+Math.floorMod(seed/13,3);
 }
 public float squeeze(){
  if(variation()!=1)return 1;
  return 1-.22f*Math.max(0,1-Math.abs(age-length*.5f)/12f);
 }
 public boolean surge(){return variation()==2 && age>=length/2 && age<length/2+8;}
 public boolean slack(){return variation()==3 && Math.abs(age-length/2)<6;}
 public float center(){
  double t=age*.105+Math.floorMod(seed,63)*.1;
  double f=switch(kind){
   case 1->.67*Math.sin(t*1.6)+.31*Math.sin(t*2.7);
   case 2->.7*Math.sin(t*.85);
   case 3->Math.tanh(2*Math.sin(t*.94))*.8;
   case 4->.98*Math.sin(t*.65);
   default->.45*Math.sin(t);
  };
  if(variation()==3){
   double envelope=Math.max(0,1-Math.abs(age-length*.5)/12);
   f=f*(1-envelope*.85);
  }
  return 50+(radius==RADIUS?(int)(f*29):(float)(f*29));
 }
 // Shared seed keeps optional cues deterministic on client and server.
 public int treasureTicks;
 public boolean bonus(){return Math.floorMod(seed,10)==0;}
 public boolean shimmer(){return !bonus() && (kind==4||kind==1) && (seed&2)==0;}
 public boolean mirage(){return !bonus() && kind==3 && (seed&1)==0;}
 public boolean active(){return age>=9 && age<length-6;}
 public int gold(){return (seed&4)==0?12:88;}
 public boolean won(){return bonus() && treasureTicks>=6;}
 public void step(boolean hold){
  prevPos=pos;prevCenter=center();
  pos=Math.max(0,Math.min(100,pos+(hold?5:-4)-(kind==2?2:0)+(surge()?(kind==2?1:-1):0)));
  age++;
  if(Math.abs(pos-center())<=radius*squeeze())good++;
  if(bonus() && active() && !won() && Math.abs(pos-gold())<=7)treasureTicks++;
 }
 public static int grade(int hits,int ticks){return hits*3>=ticks*2?2:hits*3>=ticks?1:0;}
 public static int streak(int old,int grade){return grade==2?old+1:0;}
 public static int skin(int count){return count>=need(3)?3:count>=need(2)?2:count>=need(1)?1:0;}
}

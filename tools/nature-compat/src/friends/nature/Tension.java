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
 private int cue(){
  int slot=Math.floorMod(seed,20);
  if(kind>=2&&slot==5)return 5;
  if(kind==2&&slot>=1&&slot<=4)return slot<=2?1:2;
  if(kind==3&&(slot&1)==0)return 3;
  if(kind==1&&(slot==2||slot==6||slot==11||slot==15||slot==19))return 4;
  if((kind==1||kind==4)&&(slot&2)==0)return 6;
  return 0;
 }
 public boolean reflection(){return cue()==1;}
 public boolean mist(){return cue()==2;}
 public boolean mirage(){return cue()==3;}
 public boolean fireflies(){return cue()==4;}
 public boolean inverted(){return cue()==5;}
 public boolean shimmer(){return cue()==6;}
 private int pattern(int salt,int count){
  int value=seed ^ salt;
  value=(value^(value>>>16))*0x7feb352d;
  return Math.floorMod(value^(value>>>15),count);
 }
 public int visualPattern(){return pattern(0x735643,4);}
 public int variation(){return kind==0||cue()!=0?0:1+Math.floorMod(seed/13,3);}
 private float pivot(){return length*(0.37f+0.07f*pattern(0x168781,5));}
 private float envelope(){return Math.max(0,1-Math.abs(age-pivot())/(9+2*pattern(0x765611,4)));}
 public float squeeze(){return variation()==1?1-.22f*envelope():1;}
 public boolean surge(){return variation()==2&&age>=pivot()&&age<pivot()+7+pattern(0x482832,5);}
 public float center(){
  double rhythm=switch(pattern(0x213511,4)){case 0->.88;case 1->1;case 2->1.12;default->1.04;};
  double t=age*.105*rhythm+Math.floorMod(seed,63)*.1;
  double f=switch(kind){
   case 1->.67*Math.sin(t*1.6)+.31*Math.sin(t*2.7);
   case 2->.7*Math.sin(t*.85);
   case 3->Math.tanh(2*Math.sin(t*.94))*.8;
   case 4->.98*Math.sin(t*.65);
   default->.45*Math.sin(t);
  };
  if(variation()==3)f*=1-envelope()*.85;
  return 50+(radius==RADIUS?(int)(f*29):(float)(f*29));
 }
 public boolean active(){return age>=9&&age<length-6;}
 public void step(boolean hold){
  prevPos=pos;prevCenter=center();
  int velocity=(hold?5:-4)-(kind==2?2:0)+(surge()?(kind==2?1:-1):0);
  pos=Math.clamp(pos+(inverted()?-velocity:velocity),0,100);
  age++;
  if(Math.abs(pos-center())<=radius*squeeze())good++;
 }
 public static int grade(int hits,int ticks){return hits*3>=ticks*2?2:hits*3>=ticks?1:0;}
 public static int streak(int old,int grade){return grade==2?old+1:0;}
 public static int skin(int count){return count>=need(3)?3:count>=need(2)?2:count>=need(1)?1:0;}
}

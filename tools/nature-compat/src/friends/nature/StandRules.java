package friends.nature;

import java.util.function.IntUnaryOperator;

public final class StandRules {
 private StandRules(){}
 // Vanilla rerolls nonpositive lure waits, NDU clamps to one tick.
 public static int delay(boolean nether,int speed,IntUnaryOperator roll){
  int bonus=Math.min(500,Math.max(0,speed));
  int low=nether?200:Math.max(100,bonus+1);
  int lure=Math.max(1,low+roll.applyAsInt(601-low)-bonus);
  return lure+20+roll.applyAsInt(61);
 }
 public static int elapsed(boolean rain,boolean covered,IntUnaryOperator roll){
  int ticks=5;
  for(int i=0;i<5;i++){
   if(rain&&roll.applyAsInt(4)==0)ticks++;
   if(covered&&roll.applyAsInt(2)==0)ticks--;
  }
  return ticks;
 }
}

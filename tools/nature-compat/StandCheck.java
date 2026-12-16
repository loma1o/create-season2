import friends.nature.StandRules;
import java.util.Random;
public class StandCheck {
 public static void main(String[] args){
  Random rand=new Random(551);
  for(boolean lava:new boolean[]{false,true}){
   if(StandRules.delay(lava,0,x->0)!=(lava?220:120)||StandRules.delay(lava,0,x->x-1)!=680)throw new AssertionError();
   for(int speed:new int[]{0,100,300,500}){
    long total=0;
    for(int i=0;i<100000;i++){
     int ticks=StandRules.delay(lava,speed,rand::nextInt);
     if(ticks<21||ticks>680-speed)throw new AssertionError();
     total+=ticks;
    }
    double mean=total/2000000d;
    if(speed==0&&Math.abs(mean-(lava?22.5:20))>.1)throw new AssertionError();
    System.out.printf("NDU=%s speed=%d mean=%.2fs%n",lava,speed,mean);
   }
  }
  if(StandRules.elapsed(false,false,x->0)!=5||StandRules.elapsed(true,false,x->0)!=10||
     StandRules.elapsed(false,true,x->0)!=0)throw new AssertionError();
 }
}

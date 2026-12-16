import friends.nature.Tension;
import friends.maritime.FishingService;
import java.util.Random;
class Sim {
 public static void main(String[] args) {
  Random rng=new Random(537);
  int high=0,sum=0;
  for(int i=1;i<=6;i++)sum+=Tension.baseXp(i);
  if(sum!=16)throw new AssertionError();
  for(int i=0;i<1000000;i++)if(FishingService.roll(100,1099,rng::nextInt)>=600)high++;
  System.out.println("upper half per million="+high+" xp sum="+sum);
  if(Math.abs(high-125000)>1600)throw new AssertionError();
  for(int k=0;k<5;k++)for(int s=-500;s<500;s++){
   Tension f=new Tension(k,s);
   int pos=f.pos, c=f.center();
   for(int a=0;a<f.length;a++){
    f.step(a>0 && rng.nextBoolean());
    if(f.prevPos!=pos||f.prevCenter!=c)throw new AssertionError();
    pos=f.pos;c=f.center();
   }
   if(Tension.grade(f.good,f.length)!=(3*f.good>=2*f.length?2:3*f.good>=f.length?1:0))throw new AssertionError();
  }
  System.out.println("PASS: 5000 rounds with released input at start");
 }
}

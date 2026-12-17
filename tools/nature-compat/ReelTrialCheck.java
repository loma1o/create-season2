package friends.nature;

public class ReelTrialCheck {
 public static void main(String[] args){
  if(ReelTrial.presets.size()!=12)throw new AssertionError();
  ReelTrial.presets.forEach((name,trial)->{
   Tension f=trial.start();
   String actual=f.bonus()?"gold":f.fireflies()?"fireflies":f.ripple()?"ripple":f.mist()?"mist":
    f.mirage()?"mirage":f.shimmer()?"shimmer":f.reflection()?"reflection":f.eclipse()?"eclipse":
    new String[]{"calm","squeeze","surge","slack"}[f.variation()];
   if(!actual.equals(name))throw new AssertionError(name);
   for(int i=0;i<f.length;i++)f.step(i%2==0);
   Tension replay=trial.start();
   if(replay.age!=0)throw new AssertionError(name);
   for(int i=0;i<replay.length;i++)replay.step(i%2==0);
   if(replay.good!=f.good||replay.pos!=f.pos||replay.treasureTicks!=f.treasureTicks)throw new AssertionError(name);
  });
  System.out.println("PASS: 12 reel presets and repeatability");
 }
}

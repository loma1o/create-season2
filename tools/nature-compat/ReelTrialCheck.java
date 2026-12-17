package friends.nature;

public class ReelTrialCheck {
 public static void main(String[] args){
  if(ReelTrial.presets.size()!=10)throw new AssertionError();
  ReelTrial.presets.forEach((name,trial)->{
   Tension f=trial.start();
   String actual=f.inverted()?"inverted":f.fireflies()?"fireflies":f.mist()?"mist":
    f.mirage()?"mirage":f.shimmer()?"shimmer":f.reflection()?"reflection":
    new String[]{"calm","squeeze","surge","slack"}[f.variation()];
   if(!actual.equals(name))throw new AssertionError(name);
   for(int i=0;i<f.length;i++)f.step(i%2==0);
   Tension replay=trial.start();
   if(replay.age!=0)throw new AssertionError(name);
   for(int i=0;i<replay.length;i++)replay.step(i%2==0);
   if(replay.good!=f.good||replay.pos!=f.pos)throw new AssertionError(name);
  });
  Tension reversed=ReelTrial.presets.get("inverted").start();
  reversed.step(false);
  if(reversed.pos<=50)throw new AssertionError("reverse idle");
  int position=reversed.pos;
  reversed.step(true);
  if(reversed.pos>=position)throw new AssertionError("reverse hold");
  System.out.println("PASS: 10 reel presets and repeatability");
 }
}

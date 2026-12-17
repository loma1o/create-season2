package friends.nature;

// Store the starting parameters only. Every replay gets fresh progress and input.
record ReelTrial(int kind,int seed,int bonus) {
 Tension start(){return new Tension(kind,seed,bonus);}
 String command(){return "/fishtest raw "+kind+" "+seed+" "+bonus;}
 static final java.util.Map<String,ReelTrial> presets=java.util.Map.ofEntries(
  preset("calm",0,28), preset("shimmer",1,24), preset("fireflies",1,26),
  preset("reflection",2,82), preset("mist",2,24), preset("mirage",3,24),
  preset("eclipse",3,25), preset("ripple",4,26), preset("gold",0,140),
  preset("squeeze",1,83), preset("surge",2,25), preset("slack",4,27));
 private static java.util.Map.Entry<String,ReelTrial> preset(String name,int kind,int seed){
  return java.util.Map.entry(name,new ReelTrial(kind,seed,0));
 }
}

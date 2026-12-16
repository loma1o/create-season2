package friends.nature;
public final class CavernPool {
 private CavernPool(){}
 public static String choose(int y,int roll){
  if(roll<18)return "caverns_and_chasms:cavefish";
  if(roll<27&&y<=50)return "friends_nature_compat:opal_loach";
  if(roll>=27&&roll<30&&y<=0)return "friends_nature_compat:echo_eel";
  return null;
 }
}

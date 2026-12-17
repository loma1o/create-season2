package friends.nature;

final class Prizes {
 // Exactly one server roll per completed perfect catch, independent of the HUD.
 static boolean award(int grade,int roll){return grade==2 && roll==0;}
 static int prize(int roll,boolean noPacks){
  if(roll<25)return 0;
  if(roll<40)return 1;
  if(roll<52)return 2;
  if(roll<62)return 3;
  if(roll<72)return 4;
  if(roll<80)return 5;
  if(roll<86)return 6;
  if(roll<91)return 7;
  if(roll<94)return 8;
  if(roll<97)return 9;
  if(roll<99)return noPacks?0:10;
  return 11;
 }
}
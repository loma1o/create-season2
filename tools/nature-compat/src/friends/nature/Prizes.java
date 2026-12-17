package friends.nature;

final class Prizes {
 // Exactly one server roll per completed perfect catch, independent of the HUD.
 static boolean award(int grade,int roll){return grade==2 && roll==0;}
 static int prize(int roll,boolean noPacks){
  if(roll<22)return 1;
  if(roll<40)return 2;
  if(roll<54)return 3;
  if(roll<68)return 4;
  if(roll<78)return 5;
  if(roll<84)return 6;
  if(roll<89)return 7;
  if(roll<92)return 8;
  if(roll<95)return 9;
  if(roll<97)return noPacks?3:10;
  return 11;
 }
}

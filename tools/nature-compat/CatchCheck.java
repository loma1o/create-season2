package friends.nature;
import java.util.Arrays;
public class CatchCheck{
 public static void main(String[] args){
  int[] count=new int[12],mode=new int[4],perfect=new int[4],weak=new int[4];
  for(int roll=0;roll<100;roll++){
   count[Prizes.prize(roll,false)]++;
   if(Prizes.prize(roll,true)==10)throw new Error();
  }
  if(!Arrays.equals(count,new int[]{25,15,12,10,10,8,6,5,3,3,2,1}))throw new Error();
  for(int grade=0;grade<=2;grade++){
   int wins=0;for(int roll=0;roll<5;roll++)if(Prizes.award(grade,roll))wins++;
   if(wins!=(grade==2?1:0))throw new Error();
  }
  for(int seed=-5000;seed<5000;seed++)for(int kind=0;kind<5;kind++){
   var f=new Tension(kind,seed);var g=new Tension(kind,seed);
   int m=f.variation();mode[m]++;
   if(m!=0&&(f.bonus()||f.shimmer()||f.mirage()||kind==0))throw new Error();
   for(int i=0;i<f.length;i++){
    boolean right=f.pos<f.center();
    f.step(right);g.step(right);
    if(f.good!=g.good||f.won()!=g.won()||f.squeeze()<.77||f.center()<f.radius||f.center()>100-f.radius)throw new Error();
   }
   if(Tension.grade(f.good,f.length)==2)perfect[m]++;
   if(Tension.grade(f.good,f.length)==0)weak[m]++;
  }
  for(var v:new int[][]{count,mode,perfect,weak})System.out.println(Arrays.toString(v));
 }
}
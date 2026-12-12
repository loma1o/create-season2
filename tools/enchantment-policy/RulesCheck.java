import friends.enchant.Rules;
import friends.enchant.Stock;
import net.minecraft.nbt.CompoundTag;
import java.util.*;
public final class RulesCheck {
 static int checks;
 static void require(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 public static void main(String[] args) {
  require(Rules.protectedLevel(true,1,1),"rare singleton protected");
  require(!Rules.protectedLevel(false,1,1),"ordinary singleton utility remains printable");
  for(int maximum=2;maximum<=127;maximum++) {
   require(!Rules.protectedLevel(false,maximum,maximum-1),"lower tier stays industrial");
   require(Rules.protectedLevel(false,maximum,maximum),"maximum protected");
   require(Rules.protectedLevel(false,maximum,maximum+1),"above-cap legacy also protected");
   require(!Rules.conserves(maximum,1,new int[]{maximum-1,maximum-1},new int[]{1,1}),"two lower books cannot make maximum");
   require(Rules.conserves(maximum,1,new int[]{0,maximum},new int[]{1,1}),"apply a found book");
   require(Rules.conserves(maximum,1,new int[]{maximum,0},new int[]{1,1}),"repair or rename existing item");
   require(!Rules.conserves(maximum,2,new int[]{maximum,0},new int[]{1,1}),"one template cannot yield two protected outputs");
  }
  Map<Integer,Integer> stock=new HashMap<>(Map.of(8,1,6,2));
  require(Rules.creditLevel(stock,8)==8,"one deposited top book");
  stock.put(8,stock.get(8)-1);
  require(Rules.creditLevel(stock,8)==0,"withdrawal exhausts top credit");
  require(Rules.creditLevel(stock,7)==0,"lower credits cannot be combined into top");
  require(Rules.creditLevel(stock,5)==6,"one stronger rare credit can be downgraded once");
  stock.put(6,0);require(Rules.creditLevel(stock,1)==0,"zero credits cannot mint rare books");
  require(Rules.conserves(3,1,new int[]{4},new int[]{1}),"existing stronger find not deleted on transfer");
  CompoundTag ledger=new CompoundTag();
  Stock.grant(ledger,"minecraft:sharpness",8,1);
  Stock.grant(ledger,"minecraft:sharpness",7,1000);
  require(Stock.spend(ledger,"minecraft:sharpness",8),"withdraw one actually deposited top book");
  require(!Stock.spend(ledger,"minecraft:sharpness",8),"1000 lower books cannot refill top credit");
  CompoundTag restored=ledger.copy();
  require(Stock.available(restored,"minecraft:sharpness",8)==0,"reload does not refresh top credits");
  Stock.grant(restored,"minecraft:mending",1,1);
  require(Stock.spend(restored,"minecraft:mending",1),"rare singleton stored and returned");
  require(!Stock.spend(restored,"minecraft:mending",1),"rare singleton cannot be issued twice");
  Stock.grant(restored,"minecraft:soul_speed",3,1);
  require(Stock.spend(restored,"minecraft:soul_speed",2),"one higher rare can be downgraded");
  require(!Stock.spend(restored,"minecraft:soul_speed",1),"downgrade consumes the whole rare credit");
  System.out.println("PASS: "+checks+" live pure-rule assertions; no Minecraft started");
 }
}

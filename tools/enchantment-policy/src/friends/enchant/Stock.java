package friends.enchant;

import java.util.*;
import net.minecraft.nbt.CompoundTag;

/** Exact protected-book credits, independent of the library's fungible XP points. */
public final class Stock {
    public static void grant(CompoundTag stock,String enchantment,int level,int amount) {
        CompoundTag levels=stock.getCompound(enchantment);String key=Integer.toString(level);
        levels.putInt(key,(int)Math.min(Integer.MAX_VALUE,(long)levels.getInt(key)+Math.max(0,amount)));
        stock.put(enchantment,levels);
    }
    public static int available(CompoundTag stock,String enchantment,int requested) {
        CompoundTag levels=stock.getCompound(enchantment);Map<Integer,Integer> credits=new HashMap<>();
        for(String key:levels.getAllKeys())try{credits.put(Integer.parseInt(key),levels.getInt(key));}catch(NumberFormatException ignored){}
        return Rules.creditLevel(credits,requested);
    }
    public static boolean spend(CompoundTag stock,String enchantment,int requested) {
        int selected=available(stock,enchantment,requested);
        if(selected==0)return false;
        CompoundTag levels=stock.getCompound(enchantment);String key=Integer.toString(selected);
        levels.putInt(key,levels.getInt(key)-1);return true;
    }
}

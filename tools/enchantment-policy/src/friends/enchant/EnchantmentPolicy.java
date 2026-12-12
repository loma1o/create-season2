package friends.enchant;

import com.mojang.serialization.DataResult;
import dev.shadowsoffire.apothic_enchanting.ApothicEnchanting;
import dev.shadowsoffire.apothic_enchanting.library.EnchLibraryTile;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.*;
import plus.dragons.createenchantmentindustry.common.fluids.printer.behaviour.PrintingBehaviour;
import plus.dragons.createenchantmentindustry.common.processing.forger.BlazeForgerInventory;

public final class EnchantmentPolicy {
    private static final String STOCK="friends_enchant_stock";
    public static int maximum(Holder<Enchantment> enchantment) {
        return ApothicEnchanting.ENCHANTMENT_INFO.isEmpty()?enchantment.value().getMaxLevel():ApothicEnchanting.getEnchInfo(enchantment).getMaxLevel();
    }
    public static boolean protectedLevel(Holder<Enchantment> enchantment,int level) {
        boolean rare=enchantment.is(EnchantmentTags.TREASURE) && !enchantment.is(EnchantmentTags.CURSE);
        return Rules.protectedLevel(rare,maximum(enchantment),level);
    }
    private static ItemEnchantments enchants(ItemStack item) {return EnchantmentHelper.getEnchantmentsForCrafting(item);}
    public static boolean printable(ItemStack item) {
        return enchants(item).entrySet().stream().noneMatch(entry->protectedLevel(entry.getKey(),entry.getIntValue()));
    }
    public static Optional<DataResult<PrintingBehaviour>> deniedPrint() {
        return Optional.of(DataResult.error(()->"Редкие и предельные чары нельзя тиражировать. Найденную книгу можно применить на наковальне."));
    }
    public static List<EnchantmentInstance> automatic(List<EnchantmentInstance> available) {
        return new ArrayList<>(available.stream().filter(entry->!protectedLevel(entry.enchantment,entry.level)).toList());
    }
    public static List<Object2IntMap.Entry<Holder<Enchantment>>> template(List<Object2IntMap.Entry<Holder<Enchantment>>> available,ItemStack target) {
        return available.stream().filter(entry->{
            int current=enchants(target).getLevel(entry.getKey()),proposed=entry.getIntValue();
            if(current==proposed)proposed++;
            return !protectedLevel(entry.getKey(),proposed);
        }).toList();
    }
    public static boolean conserves(List<ItemStack> inputs,List<ItemStack> outputs) {
        Set<Holder<Enchantment>> types=new HashSet<>();
        for(ItemStack item:outputs)types.addAll(enchants(item).keySet());
        for(Holder<Enchantment> type:types) {
            Set<Integer> levels=new HashSet<>();
            for(ItemStack item:outputs) {int level=enchants(item).getLevel(type);if(protectedLevel(type,level))levels.add(level);}
            for(int level:levels) {
                int count=outputs.stream().filter(item->enchants(item).getLevel(type)>=level).mapToInt(ItemStack::getCount).sum();
                int[] before=inputs.stream().mapToInt(item->enchants(item).getLevel(type)).toArray();
                int[] amounts=inputs.stream().mapToInt(ItemStack::getCount).toArray();
                if(!Rules.conserves(level,count,before,amounts))return false;
            }
        }
        return true;
    }
    public static void anvil(AnvilMenu menu) {
        if(!conserves(List.of(menu.getSlot(0).getItem(),menu.getSlot(1).getItem()),List.of(menu.getSlot(2).getItem())))
            menu.getSlot(2).set(ItemStack.EMPTY);
    }
    public static boolean forgeAllowed(BlazeForgerInventory inventory) {
        ItemStack a=inventory.getStackInSlot(4),b=inventory.getStackInSlot(5);
        return !(a.isEmpty()&&b.isEmpty()) && conserves(List.of(inventory.getStackInSlot(0),inventory.getStackInSlot(1)),List.of(a,b));
    }
    public static int forgeCost(int cost,BlazeForgerInventory inventory) {return forgeAllowed(inventory)?cost:0;}
    public static ItemStack forgePreview(ItemStack result,BlazeForgerInventory inventory) {return forgeAllowed(inventory)?result:ItemStack.EMPTY;}

    private static String key(Holder<Enchantment> type) {return type.unwrapKey().orElseThrow().location().toString();}
    private static CompoundTag stock(EnchLibraryTile library) {
        CompoundTag persistent=library.getPersistentData();
        if(!persistent.contains(STOCK)) {
            CompoundTag stock=new CompoundTag();
            // One-time preservation of legacy balances, never refreshed from
            // newly deposited low-level books after this marker is stored.
            library.getLevelsMap().forEach((type,level)->{
                int known=Math.min(level,library.getEnchantmentCap(type));
                if(protectedLevel(type,known)) {
                    int count=library.getPointsMap().getInt(type)/EnchLibraryTile.levelToPoints(known);
                    if(count>0){CompoundTag levels=new CompoundTag();levels.putInt(Integer.toString(known),count);stock.put(key(type),levels);}
                }
            });
            persistent.put(STOCK,stock);library.setChanged();
        }
        return persistent.getCompound(STOCK);
    }
    public static void deposit(EnchLibraryTile library,ItemStack book) {
        if(!book.is(net.minecraft.world.item.Items.ENCHANTED_BOOK))return;
        stock(library);
        for(var entry:enchants(book).entrySet())if(protectedLevel(entry.getKey(),entry.getIntValue())) {
            Stock.grant(stock(library),key(entry.getKey()),entry.getIntValue(),1);library.setChanged();
        }
    }
    public static boolean canExtract(boolean nativeResult,EnchLibraryTile library,Holder<Enchantment> type,int level,int current) {
        return nativeResult && (!protectedLevel(type,level) || level<=current || Stock.available(stock(library),key(type),level)>0);
    }
    public static boolean authorizeExtraction(EnchLibraryTile library,Holder<Enchantment> type,int level,int current) {
        if(!library.canExtract(type,level,current))return false;
        if(level>current && protectedLevel(type,level)) {
            if(!Stock.spend(stock(library),key(type),level))return false;
            library.setChanged();
        }
        return true;
    }
    public static void save(EnchLibraryTile library,CompoundTag tag) {tag.put(STOCK,stock(library).copy());}
    public static void load(EnchLibraryTile library,CompoundTag tag) {
        if(tag.contains(STOCK))library.getPersistentData().put(STOCK,tag.getCompound(STOCK).copy());
        // Legacy migration waits until native points/levels are fully restored.
        else library.getPersistentData().remove(STOCK);
    }
}

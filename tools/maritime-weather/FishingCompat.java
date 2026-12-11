package friends.maritime;

import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class FishingCompat {
    private static final ResourceLocation PROCESS=ResourceLocation.parse("reelrivals:catch/process");
    private static final ResourceLocation ADAPTER=ResourceLocation.parse("friends_fishing:upgrade_aquatic");
    private FishingCompat() {}
    public static String species(ResourceLocation item) {
        if(!item.getNamespace().equals("upgrade_aquatic"))return null;
        return switch(item.getPath()) {
            case "pike" -> "ua_pike";
            case "perch" -> "ua_perch";
            case "lionfish" -> "ua_lionfish";
            default -> null;
        };
    }
    public static void mark(CompoundTag data,String species) {
        var reel=data.getCompound("reelrivals");
        if(reel.contains("species")||reel.contains("weighed")||reel.contains("unweighed"))return;
        reel.putString("species",species);
        reel.putBoolean("unweighed",true);
        reel.putBoolean("common",false);
        reel.putBoolean("ua",true);
        data.put("reelrivals",reel);
    }
    public static void caught(MinecraftServer server,List<ItemStack> loot) {
        // Do not create unhandled fresh-fish markers when either datapack is absent.
        if(server==null)return;
        var functions=server.getFunctions();
        if(functions.get(PROCESS).isEmpty()||functions.get(ADAPTER).isEmpty())return;
        for(var fish:loot) {
            String species=species(BuiltInRegistries.ITEM.getKey(fish.getItem()));
            if(species!=null)CustomData.update(DataComponents.CUSTOM_DATA,fish,data->mark(data,species));
        }
    }
    public static boolean processing(ResourceLocation id) { return PROCESS.equals(id); }
    public static void after(ResourceLocation id,CommandSourceStack source) {
        if(!processing(id)||!(source.getEntity() instanceof ServerPlayer))return;
        var functions=source.getServer().getFunctions();
        // Native function scheduling retains the original reeling player's source and fish position.
        functions.get(ADAPTER).ifPresent(function->functions.execute(function,source));
    }
}

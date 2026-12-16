package friends.nature;

import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.*;
import net.minecraft.world.item.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.antopfr.advancedweather.api.AdvancedWeatherAPI;
import net.antopfr.advancedweather.weather.*;
import sereneseasons.api.season.SeasonHelper;
import friends.maritime.Wind;

public final class Atlas {
    public record Fish(String id,String item,int model,int min,int max,String place,String zone,int weight,String season,String bonus) {
        public int chance(boolean sea,boolean river,boolean warm,boolean deep,String now,boolean night,boolean rain,boolean storm) {
            if(id.equals("ha_oarfish")&&!storm)return 0;
            if(id.equals("ha_golden_dorado")&&(!"AUTUMN".equals(now)||!rain))return 0;
            if(!switch(zone) {
                case "F" -> !sea;
                case "R" -> river;
                case "W" -> warm;
                case "B" -> deep;
                case "O" -> sea;
                default -> false;
            }) return 0;
            int extra=switch(bonus) {
                case "N" -> night?50:0;
                case "D" -> !night?50:0;
                case "R" -> rain?75:0;
                case "S" -> storm?200:0;
                default -> 0;
            };
            return weight*(100+(season.equals(now)?60:0)+extra);
        }
    }
    public static final List<Fish> ALL;
    static {
        var list=new ArrayList<Fish>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(Atlas.class.getResourceAsStream("/atlas.tsv")),StandardCharsets.UTF_8))) {
            for(String line;(line=in.readLine())!=null;) {
                var t=line.split("\t");
                list.add(new Fish(t[0],t[1],Integer.parseInt(t[2]),Integer.parseInt(t[3]),Integer.parseInt(t[4]),t[5],t[6],Integer.parseInt(t[7]),t[8],t[9]));
            }
        } catch(IOException e) {throw new UncheckedIOException(e);}
        ALL=List.copyOf(list);
    }
    public static boolean rain(net.minecraft.server.level.ServerLevel level) {
        return level.isRaining() || (Wind.active(level) && !Weatherless.in(level)
            && AdvancedWeatherAPI.getCurrentWeather(level).precipitation()==Biome.Precipitation.RAIN);
    }
    public static ItemStack underground(LootContext context){
        var level=context.getLevel();
        var pos=context.getParamOrNull(LootContextParams.ORIGIN);
        if(level.dimension()!=Level.OVERWORLD||pos==null)return ItemStack.EMPTY;
        var at=BlockPos.containing(pos);
        if(at.getY()>level.getSeaLevel()-33||!level.hasChunkAt(at)||level.canSeeSky(at.above()))return ItemStack.EMPTY;
        if(!level.getFluidState(at).is(FluidTags.WATER)&&!level.getFluidState(at.below()).is(FluidTags.WATER))return ItemStack.EMPTY;
        int roof=0;
        for(int i=1;i<=64&&roof<6;i++)if(level.getBlockState(at.above(i)).is(BlockTags.BASE_STONE_OVERWORLD))roof++;
        if(roof<6)return ItemStack.EMPTY;
        int roll=context.getRandom().nextInt(100);
        String id=CavernPool.choose(at.getY(),roll);
        if(id==null)return ItemStack.EMPTY;
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }
    public static ItemStack select(LootContext context,ItemStack original) {
        var l=context.getLevel();
        var pos=context.getParamOrNull(LootContextParams.ORIGIN);
        if(l.dimension()!=Level.OVERWORLD||pos==null)return original;
        var block=BlockPos.containing(pos);
        if(!l.hasChunkAt(block))return original;
        var biome=l.getBiome(block);
        boolean sea=biome.is(BiomeTags.IS_OCEAN),river=biome.is(BiomeTags.IS_RIVER);
        boolean warm=biome.is(TagKey.create(Registries.BIOME,ResourceLocation.parse("reelrivals:warm_ocean")));
        boolean deep=biome.is(BiomeTags.IS_DEEP_OCEAN);
        var season=SeasonHelper.getSeasonState(l).getSeason().name();
        long t=l.getDayTime()%24000;
        boolean night=t>=13000&&t<=23000;
        boolean storm=l.isThundering()||(Wind.active(l)&&!Weatherless.in(l)&&AdvancedWeatherAPI.getCurrentWeather(l)==WeatherTypes.THUNDERSTORM);
        boolean wet=rain(l)||storm;
        int[] chances=new int[ALL.size()];
        int sum=0;
        for(int i=0;i<ALL.size();i++)sum+=chances[i]=ALL.get(i).chance(sea,river,warm,deep,season,night,wet,storm);
        if(sum==0)return original;
        int pick=context.getRandom().nextInt(sum);
        for(int i=0;i<ALL.size();i++)if((pick-=chances[i])<0) {
            String id=ALL.get(i).id().equals("ua_lionfish")?"hybrid_aquatic:lionfish":ALL.get(i).item();
            return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).map(ItemStack::new).orElse(original);
        }
        return original;
    }
}

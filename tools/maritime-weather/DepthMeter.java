package friends.maritime;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

public final class DepthMeter {
    private DepthMeter(){}
    private record Band(int min,int max){}
    private record Ore(String key,List<Band> bands){}
    private static final List<Ore> ores=guide();

    private static List<Ore> guide(){
        var entries=new ArrayList<Ore>();
        try(var in=new InputStreamReader(Objects.requireNonNull(DepthMeter.class.getResourceAsStream("/friends-depth.json")),StandardCharsets.UTF_8)){
            for(var page:JsonParser.parseReader(in).getAsJsonArray()){
                var data=page.getAsJsonObject();
                var id=ResourceLocation.parse(data.getAsJsonArray("items").get(0).getAsString());
                var bands=new ArrayList<Band>();
                for(var entry:data.getAsJsonArray("bands")){
                    var row=entry.getAsJsonArray();
                    bands.add(new Band(row.get(0).getAsInt(),row.get(1).getAsInt()));
                }
                entries.add(new Ore("friends.depth."+id.getPath(),List.copyOf(bands)));
            }
        }catch(Exception e){
            com.mojang.logging.LogUtils.getLogger().warn("Could not read the ore chart for depth gauges",e);
        }
        return List.copyOf(entries);
    }

    /** The original predicate divides (clamped Y - 1 + 64) by 8 before its normal animation. */
    public static double needle(Entity holder){
        Level level=holder.level();
        if(level.dimension()!=Level.OVERWORLD)return holder.getY();
        int y=Wind.measurementBlock(level,holder.blockPosition()).getY();
        int frame=DepthScale.frame(y,level.getMinBuildHeight(),level.getSeaLevel(),level.getMaxBuildHeight());
        return frame*8-63;
    }

    // Only read one already loaded column. Ignore water, roofs and foliage above the terrain.
    private static int ground(Level level,BlockPos pos){
        var chunk=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        if(chunk==null)return -1;
        int roof=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,pos.getX()&15,pos.getZ()&15);
        var cursor=pos.mutable();
        for(int y=roof;y>=pos.getY() && y>=level.getMinBuildHeight();y--){
            var state=chunk.getBlockState(cursor.setY(y));
            if(RockCover.terrain(state) || state.is(net.minecraft.world.level.block.Blocks.GRAVEL) ||
               state.is(net.minecraft.world.level.block.Blocks.BEDROCK))return DepthScale.cover(pos.getY(),y);
        }
        return 0;
    }

    public static Component summary(Entity player){
        Level level=player.level();
        var pos=Wind.measurementBlock(level,player.blockPosition());
        int y=pos.getY(),height=y-level.getSeaLevel(),depth=ground(level,pos);
        var text=Component.literal("Y "+y).withStyle(ChatFormatting.GOLD);
        text.append(Component.translatable("friends.depth.sea",height>0?"+"+height:String.valueOf(height)).withStyle(ChatFormatting.AQUA));
        if(depth>=0)text.append(Component.translatable("friends.depth.ground",depth).withStyle(ChatFormatting.GRAY));
        return text;
    }

    public static void addOres(List<Component> lines,Entity player){
        int y=Wind.measurementBlock(player.level(),player.blockPosition()).getY();
        var mc=Minecraft.getInstance();
        int width=Math.clamp(mc.getWindow().getGuiScaledWidth()-64,120,240);
        var row=Component.empty();
        boolean header=false;
        for(var ore:ores){
            boolean possible=false;
            for(var band:ore.bands)if(y>=band.min && y<=band.max){possible=true;break;}
            if(!possible)continue;
            if(!header){
                lines.add(Component.translatable("friends.depth.chart",y).withStyle(ChatFormatting.DARK_AQUA));
                header=true;
            }
            var name=Component.translatable(ore.key);
            if(!row.getSiblings().isEmpty()){
                if(mc.font.width(row)+mc.font.width(" · ")+mc.font.width(name)>width){
                    lines.add(row.withStyle(ChatFormatting.GRAY));
                    row=Component.empty();
                }else row.append(" · ");
            }
            row.append(name);
        }
        if(!row.getSiblings().isEmpty())lines.add(row.withStyle(ChatFormatting.GRAY));
    }
}

package friends.maritime.mixin;

import java.util.*;
import friends.maritime.ShipMaterials;
import com.maxenonyme.createsubmarine.submarine.config.HullStrengthConfig;
import com.maxenonyme.createsubmarine.submarine.config.HullStrengthConfig.HullProperty;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=HullStrengthConfig.class,remap=false)
abstract class DepthGradesMixin {
    @Shadow @Final private static Map<Block,HullProperty> resolvedCache;
    @Shadow private static volatile Map<String,HullProperty> values;
    @Shadow private static void buildStaticDefaults(Map<String,HullProperty> map){throw new AssertionError();}
    @Shadow private static HullProperty autoCompute(BlockState state,ResourceLocation id){throw new AssertionError();}
    @Shadow private static int globalCap(){throw new AssertionError();}

    @Inject(method="load",at=@At("RETURN"))
    private static void friends$grades(CallbackInfo ci){
        Map<String,HullProperty> defaults=new HashMap<>();
        buildStaticDefaults(defaults);
        int cap=globalCap();
        ShipMaterials.each((block,grade)->{
            ResourceLocation id=BuiltInRegistries.BLOCK.getKey(block);
            String key=id.toString();
            var old=values.get(key);
            if(old==null)return;
            var original=defaults.get(key);
            if(original==null)original=autoCompute(block.defaultBlockState(),id);
            // Preserve explicit server edits. Ship the same values through the normal hull sync.
            if(!original.equals(old))return;
            var prop=new HullProperty(Math.min(cap,grade.depth()),old.implosionChance());
            values.put(key,prop);
            resolvedCache.put(block,prop);
        });
    }
}

package friends.maritime.mixin;

import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.dataObjects.render.columnViews.ColumnRenderView;
import com.seibel.distanthorizons.core.pos.blockPos.DhBlockPosMutable;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IClientLevelWrapper;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets="com.seibel.distanthorizons.core.dataObjects.transformers.FullDataToRenderDataTransformer",remap=false)
abstract class DhSnowDataMixin {
    @ModifyVariable(method="setRenderColumnView",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private static LongArrayList friends$snow(LongArrayList value,IClientLevelWrapper level,FullDataSourceV2 source,
            int x,int z,ColumnRenderView render,LongArrayList original,DhBlockPosMutable pos) {
        if(!net.neoforged.fml.ModList.get().isLoaded("iris")) return value;
        return friends.maritime.DhSnowBridge.prepare(level,source,x,z,value);
    }
}

package friends.maritime;

import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinition;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import friends.maritime.HullGrades.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Compiled once after registries freeze, never classify materials in a physics tick. */
public final class ShipMaterials {
    private ShipMaterials(){}
    private static volatile List<Entry> compiled;
    private static final ResourceLocation MASS=ResourceLocation.parse("sable:mass");
    private static final ResourceLocation VOLUME=ResourceLocation.parse("sable:volume");
    private static final class CopyParts {
        private record Fill(BlockState state,PhysicsBlockPropertiesDefinition properties) {}
        private static final List<Fill> FILLS=build();
        private static List<Fill> build(){
            var fills=new ArrayList<Fill>();
            for(String part:CopycatVolume.PARTS){
                var id=ResourceLocation.fromNamespaceAndPath("copycats",part);
                var block=BuiltInRegistries.BLOCK.getOptional(id);
                if(block.isEmpty())continue;
                var bySize=new HashMap<Integer,PhysicsBlockPropertiesDefinition>();
                var names=new HashMap<String,Object>();
                for(var state:block.get().getStateDefinition().getPossibleStates()){
                    names.clear();
                    state.getValues().forEach((key,value)->names.put(key.getName(),value));
                    int count=CopycatVolume.cells(part,names);
                    var props=bySize.computeIfAbsent(count, size->{
                        double fill=size/4096.0;
                        return new PhysicsBlockPropertiesDefinition(new ExtraCodecs.TagOrElementLocation(id,false),
                            1100,Map.of(MASS,(Object)fill,VOLUME,(Object)fill),Optional.empty());
                    });
                    fills.add(new Fill(state,props));
                }
            }
            return List.copyOf(fills);
        }
        static void install(){
            for(var fill:FILLS){
                var ext=(BlockStateExtension)(Object)fill.state;
                ext.sable$loadProperties(fill.state.getBlock().getStateDefinition(),fill.properties);
            }
        }
    }
    private record Entry(Block block,Grade grade,Grade whole,PhysicsBlockPropertiesDefinition partial,
                         PhysicsBlockPropertiesDefinition full) {}
    private static PhysicsBlockPropertiesDefinition definition(ResourceLocation id,Grade grade){
        return new PhysicsBlockPropertiesDefinition(new ExtraCodecs.TagOrElementLocation(id,false),
                1100,Map.of(MASS,(Object)grade.mass()),Optional.empty());
    }
    private static Family family(BlockState s){
        SoundType t;
        try { t=s.getSoundType(); } catch(RuntimeException ignored){return Family.OTHER;}
        if(t==SoundType.WOOD || t==SoundType.CHERRY_WOOD || t==SoundType.BAMBOO_WOOD || t==SoundType.NETHER_WOOD)return Family.WOOD;
        if(t==SoundType.STONE || t==SoundType.DEEPSLATE || t==SoundType.DEEPSLATE_BRICKS
            || t==SoundType.POLISHED_DEEPSLATE || t==SoundType.NETHER_BRICKS || t==SoundType.TUFF)return Family.ROCK;
        if(t==SoundType.METAL || t==SoundType.COPPER || t==SoundType.NETHERITE_BLOCK)return Family.METAL;
        if(t==SoundType.GLASS)return Family.GLASS;
        if(t==SoundType.GRAVEL || t==SoundType.SAND)return Family.EARTH;
        if(t==SoundType.WOOL)return Family.SOFT;
        return Family.OTHER;
    }
    private static Form form(Block b,String path){
        if(b instanceof SlabBlock || path.endsWith("_slab"))return Form.SLAB;
        if(b instanceof StairBlock || path.endsWith("_stairs"))return Form.STAIR;
        if(b instanceof DoorBlock || path.endsWith("_door"))return Form.DOOR;
        if(b instanceof TrapDoorBlock || path.endsWith("_trapdoor"))return Form.HATCH;
        if(b instanceof IronBarsBlock || path.endsWith("_pane"))return path.contains("glass") ? Form.PANE : Form.FENCE;
        if(b instanceof FenceBlock || b instanceof FenceGateBlock || b instanceof WallBlock || path.endsWith("_fence"))return Form.FENCE;
        if(b instanceof CarpetBlock || b instanceof ButtonBlock || b instanceof BasePressurePlateBlock
            || path.endsWith("_carpet") || path.endsWith("_sign"))return Form.THIN;
        if(path.endsWith("_sheet_metal") || path.endsWith("_catwalk") || path.endsWith("_railing"))return Form.PLATE;
        if(path.endsWith("_table") || path.endsWith("_chair") || path.endsWith("_shelf") || path.endsWith("_desk")
                || path.endsWith("_stool") || path.endsWith("_cabinet") || path.endsWith("_drawer")
                || path.endsWith("_bed") || path.endsWith("_counter") || path.endsWith("_bench"))return Form.FURNITURE;
        return Form.FULL;
    }
    private static List<Entry> compile(){
        var rules=new ArrayList<Entry>();
        for(var block:BuiltInRegistries.BLOCK){
            BlockState s=block.defaultBlockState();
            if(s.isAir() || block instanceof LiquidBlock || block instanceof BushBlock)continue;
            var id=BuiltInRegistries.BLOCK.getKey(block);
            var shape=form(block,id.getPath());
            var family=family(s);
            var grade=HullGrades.grade(id.getNamespace(),id.getPath(),family,shape);
            if(grade==null)continue;
            var whole=shape==Form.SLAB && s.hasProperty(BlockStateProperties.SLAB_TYPE)
                ? HullGrades.grade(id.getNamespace(),id.getPath(),family,Form.FULL) : null;
            // Where a slab is the only name carrying material information, undo its half-volume factor.
            if(whole==null && shape==Form.SLAB && s.hasProperty(BlockStateProperties.SLAB_TYPE))
                whole=grade.part(2,1.0/.65);
            rules.add(new Entry(block,grade,whole,definition(id,grade),whole==null?null:definition(id,whole)));
        }
        return List.copyOf(rules);
    }
    private static List<Entry> table(){
        var rows=compiled;
        if(rows!=null)return rows;
        synchronized(ShipMaterials.class){
            if(compiled==null)compiled=compile();
            return compiled;
        }
    }
    public static void each(java.util.function.BiConsumer<Block,Grade> action){
        for(var row:table())action.accept(row.block,row.grade);
    }
    public static synchronized void installMass(){
        CopyParts.install();
        var mass=PhysicsBlockPropertyTypes.MASS.get();
        for(var row:table()){
            var states=row.block.getStateDefinition();
            for(var state:states.getPossibleStates()){
                var extension=(BlockStateExtension)(Object)state;
                double before=extension.sable$getProperty(mass);
                if(before<=0 || before>=20)continue;
                boolean full=row.full!=null && state.getValue(BlockStateProperties.SLAB_TYPE)==SlabType.DOUBLE;
                if(before==(full?row.whole:row.grade).mass())continue;
                extension.sable$loadProperties(states,full?row.full:row.partial);
            }
        }
    }
}

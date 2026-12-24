package friends.maritime;

import static friends.maritime.HullGrades.*;
import static friends.maritime.HullGrades.Family.*;
import static friends.maritime.HullGrades.Form.*;
import static friends.maritime.RockClimate.*;

/** JDK 21, no game. Tests only the policies and conservative dry-cell margins. */
public final class HullClimateCheck {
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    private static double reserve(Grade grade,int length,int beam,int height,int dryGear){
        int inside=(length-2)*(beam-2)*(height-2);
        // High Seas alone, fully submerged dry air. No credit for the solid shell's own displacement.
        return (inside-dryGear)*1.5-(length*beam*height-inside)*grade.mass()-dryGear;
    }
    public static void main(String[] args) {
        Object[] original={1013.2f,"rising"};
        check(FaceUnits.bar("%.1f hPa (%s)",original).replace(',','.').equals("1.0132 bar (rising)"),"bar");
        check(FaceUnits.bar("%.0f mb",new Object[]{999.0}).replace(',','.').equals("0.9990 bar"),"barometer");
        check(FaceUnits.bar("%.0f%%",new Object[]{72f}).equals("72%") &&
            original[0].equals(1013.2f),"non-pressure and native units untouched");
        check(FaceUnits.kmh(10)==36 && FaceUnits.velocity(new Object[]{-2.5f})[0].equals(-9d),"speed");
        check(cover(5,0,3)==0 && cover(50,0,0)==0 && cover(50,15,3)==0,"outdoors/ordinary roof");
        check(cover(24,0,3)==1 && cover(24,0,1)<.34,"rock samples");
        int[] heights={100,0,-100,-200,-256};
        double[] targets={14,17,21,26,29};
        for(int i=0;i<heights.length;i++){
            double base=baseline(heights[i],"minecraft:dripstone_caves");
            check(Math.abs(base-targets[i])<.001,"depth "+heights[i]);
            check(Math.abs(at(80,base,1)-base)<=1.61 && Math.abs(at(-40,base,1)-base)<=1.61,"insulation");
            check(at(42,base,0)==42,"surface");
        }
        check(baseline(-150,"terralith:cave/mantle_caves")>40 &&
              baseline(-150,"yungscavebiomes:frosted_caves")<4,"special caves");
        var wood=grade("minecraft","oak_planks",WOOD,FULL);
        var half=grade("minecraft","oak_slab",WOOD,SLAB);
        var stone=grade("minecraft","stone",ROCK,FULL);
        var iron=grade("minecraft","iron_block",METAL,FULL);
        var steel=grade("createbigcannons","steel_block",METAL,FULL);
        var gold=grade("minecraft","gold_block",METAL,FULL);
        var plate=grade("createdeco","industrial_iron_hull",METAL,FULL);
        check(wood.mass()==2*half.mass() && half.depth()<wood.depth(),"slab");
        check(stone.mass()>wood.mass() && stone.depth()>wood.depth(),"stone");
        check(iron.mass()>stone.mass() && steel.mass()>iron.mass() && gold.mass()>steel.mass(),"steel");
        check(iron.depth()<steel.depth() && plate.mass()<iron.mass() && plate.depth()>iron.depth(),"hulls");
        check(grade("aeroengineering","engine_combustor",METAL,FULL)==null &&
              grade("create_submarine","ballast_tank",METAL,FULL)==null &&
              grade("copycats","copycat_slab",OTHER,SLAB)==null,"native machinery");
        check(reserve(iron,25,17,17,300)>0 && reserve(iron,5,5,5,0)<0,"iron volume");
        check(reserve(plate,17,11,11,100)>0,"plated hull margin");
        var cell=new java.util.HashMap<String,Object>();
        check(CopycatVolume.cells("copycat_half_panel",cell)==16*8*3,"half panel");
        cell.put("waterlogged",true);
        cell.put("top_right",true);
        cell.put("bottom_left",true);
        check(CopycatVolume.cells("copycat_byte_panel",cell)==2*8*8*3,"panel pieces");
        cell.clear();
        for(int i=1;i<=8;i++){
            cell.put("top_"+i,true);
            check(CopycatVolume.cells("copycat_byte",cell)==i*512,"byte "+i);
        }
        cell.clear();
        cell.put("east",true);cell.put("north",true);
        check(CopycatVolume.cells("copycat_board",cell)==496,"overlapping boards");
        cell.put("type","double");
        check(CopycatVolume.cells("copycat_slab",cell)==4096,"double copycat");
        for(int a=0;a<=8;a++)for(int b=0;b<=8;b++){
            cell.put("positive_layers",a);cell.put("negative_layers",b);
            for(String part:CopycatVolume.PARTS)if(part.endsWith("half_layer"))
                check(CopycatVolume.cells(part,cell)==256*Math.max(1,a+b),"layers "+a+" "+b);
        }
        System.out.printf(java.util.Locale.ROOT,"PASS climate, hull, conservative single-source reserves %.1f / %.1f kpg%n",
                reserve(iron,25,17,17,300),reserve(plate,17,11,11,100));
    }
}

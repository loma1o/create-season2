package friends.nature;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.client.event.ModelEvent;
import com.teammetallurgy.aquaculture.item.AquaFishingRodItem;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3d;

@EventBusSubscriber(value=Dist.CLIENT,modid="friends_nature_compat")
public final class StandRenderer implements BlockEntityRenderer<StandData>{
 private static final java.util.Map<ResourceLocation,ModelResourceLocation> CAST=new java.util.HashMap<>();
 @SubscribeEvent public static void registerCastModels(ModelEvent.RegisterAdditional e){
  for(String name:new String[]{"minecraft:fishing_rod","netherdepthsupgrade:lava_fishing_rod",
    "aquaculture:iron_fishing_rod","aquaculture:gold_fishing_rod","aquaculture:diamond_fishing_rod","aquaculture:neptunium_fishing_rod"}){
   var id=ResourceLocation.parse(name);
   var key=ModelResourceLocation.standalone(id.withPath("item/"+id.getPath()+"_cast"));
   e.register(key);CAST.put(id,key);
  }
 }
 private static final RenderType FLOAT=RenderType.entityCutout(ResourceLocation.withDefaultNamespace("textures/entity/fishing_hook.png"));
 private static void corner(VertexConsumer out,PoseStack.Pose pose,int light,int x,int y){
  out.addVertex(pose,x-.5f,y-.5f,0).setColor(-1).setUv(x,1-y)
   .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose,0,1,0);
 }
 @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
  e.registerBlockEntityRenderer(RodStand.TYPE.get(),ctx->new StandRenderer());
 }
 @Override public AABB getRenderBoundingBox(StandData be){return new AABB(be.getBlockPos()).inflate(15);}
 @Override public int getViewDistance(){return 48;}
 @Override public void render(StandData be,float dt,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
  var level=be.getLevel();
  if(be.rod.isEmpty()||level==null)return;
  var dir=be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
  var mc=Minecraft.getInstance();
  float bend=be.bite?(float)(.11+.065*Math.sin((level.getGameTime()+dt)*.9)):0;
  pose.pushPose();
  // Tilt around the grip, keeping the lowest opaque texel above the 12/16 saddle.
  float tilt=-.22f-bend;
  pose.translate(.5,.765,.5);
  pose.mulPose(Axis.YP.rotationDegrees(-dir.toYRot()-90));
  pose.mulPose(Axis.ZP.rotation(tilt));
  // Aquaculture extends its grip one pixel below the vanilla texture.
  double grip=be.rod.getItem() instanceof AquaFishingRodItem?.691:.604;
  pose.translate(.345,grip,0);
  pose.scale(1.38f,1.38f,1.38f);
  var key=be.water==null?null:CAST.get(BuiltInRegistries.ITEM.getKey(be.rod.getItem()));
  var model=key==null?null:mc.getModelManager().getModel(key);
  if(model==null||model==mc.getModelManager().getMissingModel())
   mc.getItemRenderer().renderStatic(be.rod,ItemDisplayContext.NONE,light,overlay,pose,buffers,level,0);
  else mc.getItemRenderer().render(be.rod,ItemDisplayContext.NONE,false,pose,buffers,light,overlay,model);
  pose.popPose();
  if(be.water==null)return;
  var end=new Vector3d(be.water.x,be.water.y,be.water.z);
  // Sample once in world space before converting to the moving stand's local frame.
  if(level.dimension()==net.minecraft.world.level.Level.OVERWORLD&&Math.abs(end.y-level.getSeaLevel())<.65){
   var ocean=dev.ashok.sablewaves.client.WaveOverlayRenderer.activeOcean();
   if(ocean!=null&&ocean.config().wavesEnabled){
    double height=ocean.waveElevation(end.x,end.z);
    if(Double.isFinite(height))end.y+=Math.clamp(height*friends.maritime.BiomeWaves.gain(level,end.x,end.z),-1.1,1.1);
   }
  }
  var ship=SableCompanion.INSTANCE.getContaining(level,be.getBlockPos());
  if(ship instanceof ClientSubLevel client)client.renderPose().transformPositionInverse(end);
  var pos=be.getBlockPos();
  end.sub(pos.getX(),pos.getY(),pos.getZ());
  if(end.lengthSquared()>256)return;
  end.y+=be.bite?-.10+.07*Math.sin((level.getGameTime()+dt)*.95):.045+.015*Math.sin((level.getGameTime()+dt)*.18);
  var line=buffers.getBuffer(RenderType.lines());
  double reach=.905*Math.cos(tilt)-(grip+.560)*Math.sin(tilt);
  var start=new Vector3d(.5+dir.getStepX()*reach,.765+.905*Math.sin(tilt)+(grip+.560)*Math.cos(tilt),.5+dir.getStepZ()*reach);
  var step=new Vector3d(end).sub(start).normalize();
  for(int i=0;i<12;i++)for(int j=0;j<2;j++){
   double f=(i+j)/12.0;
   var point=new Vector3d(start).lerp(end,f);
   line.addVertex(pose.last(),(float)point.x,(float)(point.y-.44*f*(1-f)),(float)point.z)
       .setColor(218,232,224,220).setNormal(pose.last(),(float)step.x,(float)step.y,(float)step.z);
  }
  pose.pushPose();
  pose.translate(end.x,end.y,end.z);
  pose.scale(.5f,.5f,.5f);
  if(ship instanceof ClientSubLevel client)
   pose.mulPose(new org.joml.Quaternionf(client.renderPose().orientation()).conjugate());
  pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
  var out=buffers.getBuffer(FLOAT);
  var face=pose.last();
  corner(out,face,light,0,0);corner(out,face,light,1,0);
  corner(out,face,light,1,1);corner(out,face,light,0,1);
  pose.popPose();
 }
}

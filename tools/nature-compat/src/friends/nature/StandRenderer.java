package friends.nature;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3d;

@EventBusSubscriber(value=Dist.CLIENT,modid="friends_nature_compat")
public final class StandRenderer implements BlockEntityRenderer<StandData>{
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
  pose.translate(.5+dir.getStepX()*.26,1.08-bend*.3,.5+dir.getStepZ()*.26);
  pose.mulPose(Axis.YP.rotationDegrees(-dir.toYRot()-90));
  pose.mulPose(Axis.ZP.rotation(-bend));
  pose.scale(1.38f,1.38f,1.38f);
  mc.getItemRenderer().renderStatic(be.rod,ItemDisplayContext.NONE,light,overlay,pose,buffers,level,0);
  pose.popPose();
  if(be.water==null)return;
  var end=new Vector3d(be.water.x,be.water.y,be.water.z);
  var ship=SableCompanion.INSTANCE.getContaining(level,be.getBlockPos());
  if(ship instanceof ClientSubLevel client)client.renderPose().transformPositionInverse(end);
  var pos=be.getBlockPos();
  end.sub(pos.getX(),pos.getY(),pos.getZ());
  if(end.lengthSquared()>256)return;
  end.y+=be.bite?-.10+.07*Math.sin((level.getGameTime()+dt)*.95):.045+.015*Math.sin((level.getGameTime()+dt)*.18);
  var line=buffers.getBuffer(RenderType.lines());
  var start=new Vector3d(.5+dir.getStepX()*.82,1.63-bend,.5+dir.getStepZ()*.82);
  var step=new Vector3d(end).sub(start).normalize();
  for(int i=0;i<12;i++)for(int j=0;j<2;j++){
   double f=(i+j)/12.0;
   var point=new Vector3d(start).lerp(end,f);
   line.addVertex(pose.last(),(float)point.x,(float)(point.y-.44*f*(1-f)),(float)point.z)
       .setColor(218,232,224,220).setNormal(pose.last(),(float)step.x,(float)step.y,(float)step.z);
  }
  pose.pushPose();
  pose.translate(end.x-.07,end.y-.06,end.z-.07);
  pose.scale(.14f,.10f,.14f);
  mc.getBlockRenderer().renderSingleBlock(Blocks.WHITE_WOOL.defaultBlockState(),pose,buffers,light,overlay);
  pose.translate(0,1,0);
  mc.getBlockRenderer().renderSingleBlock(Blocks.RED_WOOL.defaultBlockState(),pose,buffers,light,overlay);
  pose.popPose();
 }
}

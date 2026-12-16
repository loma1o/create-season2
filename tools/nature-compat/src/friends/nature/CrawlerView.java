package friends.nature;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ambient.Bat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;


final class CrawlerView extends MobRenderer<Crawler,CrawlerView.Shell>{
 private static final ResourceLocation HIDE=ResourceLocation.withDefaultNamespace("textures/block/polished_blackstone.png");
 private static final ResourceLocation COPPER=ResourceLocation.withDefaultNamespace("textures/block/cut_copper.png");
 CrawlerView(EntityRendererProvider.Context ctx){super(ctx,new Shell(),.46f);addLayer(new Trim(this));}
 @Override public ResourceLocation getTextureLocation(Crawler e){return HIDE;}
 static class Trim extends RenderLayer<Crawler,Shell>{
  Trim(CrawlerView view){super(view);}
  @Override public void render(PoseStack pose,MultiBufferSource out,int light,Crawler c,float a,float l,float dt,float t,float yaw,float pitch){
   if(c.isInvisible())return;
   var model=getParentModel();
   pose.pushPose();model.trunk.translateAndRotate(pose);
   var pixels=out.getBuffer(RenderType.entityCutoutNoCull(COPPER));
   for(var s:model.rings){
    pose.pushPose();s.translateAndRotate(pose);
    var band=s.getChild("band");
    band.visible=true;band.render(pose,pixels,light,OverlayTexture.NO_OVERLAY);band.visible=false;
    pose.popPose();
   }
   pose.popPose();
  }
 }
 static class Shell extends HierarchicalModel<Crawler>{
  final ModelPart trunk;
  final ModelPart[] rings=new ModelPart[11];
  Shell(){
   var mesh=new MeshDefinition();
   var root=mesh.getRoot();
   for(int i=0;i<rings.length;i++){
    int width=i==0?8:i>8?4:6;
    float half=width*.5f;
    var s=root.addOrReplaceChild("ring"+i,CubeListBuilder.create().texOffs(0,0).addBox(-half,-2,-2.1f,width,4,4),
      PartPose.offset(0,0,(i-5)*3.25f));
    s.addOrReplaceChild("band",CubeListBuilder.create().addBox(-half-.08f,-2.07f,.6f,width+.16f,3.8f,.72f),PartPose.ZERO);
    for(int side:new int[]{-1,1}){
     var leg=s.addOrReplaceChild("leg"+side,CubeListBuilder.create().texOffs(0,9).addBox(side<0?-4:0,-.55f,-.5f,4,1,1),
      PartPose.offset(side*(half-.4f),0,0));
     leg.addOrReplaceChild("point",CubeListBuilder.create().addBox(-.42f,0,-.42f,.84f,4,.84f),PartPose.offsetAndRotation(side*3.65f,0,0,.38f,0,-.38f*side));
     if(i==0){
      s.addOrReplaceChild("fang"+side,CubeListBuilder.create().addBox(-.65f,-.5f,-3.6f,1.3f,1.6f,4),PartPose.offsetAndRotation(2.6f*side,.6f,-1.7f,.23f,.42f*side,0));
      s.addOrReplaceChild("feel"+side,CubeListBuilder.create().addBox(-.27f,-.27f,-7,.54f,.54f,7),PartPose.offset(side*2,-1.6f,-1.5f));
     }
    }
   }
   trunk=LayerDefinition.create(mesh,32,16).bakeRoot();
   for(int i=0;i<rings.length;i++){rings[i]=trunk.getChild("ring"+i);rings[i].getChild("band").visible=false;}
  }
  @Override public ModelPart root(){return trunk;}
  @Override public void setupAnim(Crawler c,float stride,float amount,float time,float yaw,float pitch){
   boolean climbing=c.onClimbable()&&!c.onGround();
   trunk.y=climbing?19:20;trunk.xRot=climbing?-1.42f:0;
   float t=stride*.93f+time*(climbing?.55f:.11f);
   for(int i=0;i<rings.length;i++){
    var s=rings[i];float u=t-i*.69f;
    s.x=Mth.sin(u)*(.44f+1.24f*amount);s.yRot=Mth.cos(u)*(.09f+.23f*amount);
    s.y=.28f*Mth.sin(u*2);
    for(int side=-1;side<=1;side+=2){
     var leg=s.getChild("leg"+side);
     leg.yRot=-.35f*side+Mth.sin(u*1.6f)*.65f;
     leg.zRot=-.13f*side+.18f*Mth.cos(u*1.6f);
     if(i==0){
      var feel=s.getChild("feel"+side);
      feel.yRot=-side*(.57f+.19f*Mth.sin(time*.28f+side));feel.xRot=-.32f+.14f*Mth.sin(u);
     }
    }
   }
  }
 }
}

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

@EventBusSubscriber(value=Dist.CLIENT,modid="friends_nature_compat")
public final class HunterView {
 static final ResourceLocation HIDE=ResourceLocation.fromNamespaceAndPath("friends_nature_compat","textures/entity/hunter.png");
 static final ResourceLocation DOT=ResourceLocation.fromNamespaceAndPath("friends_nature_compat","textures/entity/amber.png");
 @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
  e.registerEntityRenderer(Crawler.TYPE.get(),CrawlerView::new);
  e.registerEntityRenderer(Colossus.TYPE.get(),GiantView::new);
  e.registerEntityRenderer(DeepHunter.TYPE.get(),Renderer::new);
 }
 @SubscribeEvent public static void eyes(EntityRenderersEvent.AddLayers e){
  if(e.getRenderer(EntityType.BAT) instanceof BatRenderer r)r.addLayer(new Amber(r));
 }
 static class Amber extends RenderLayer<Bat,BatModel>{
  private final ModelPart eyes;
  Amber(BatRenderer r){
   super(r);
   MeshDefinition mesh=new MeshDefinition();
   mesh.getRoot().addOrReplaceChild("eyes",CubeListBuilder.create().addBox(-1.48f,-1.7f,-1.028f,.53f,.43f,.04f)
    .addBox(.95f,-1.7f,-1.028f,.53f,.43f,.04f),PartPose.ZERO);
   eyes=LayerDefinition.create(mesh,4,4).bakeRoot().getChild("eyes");
  }
  @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,Bat b,float a,float l,float dt,float t,float yaw,float pitch){
   var p=Minecraft.getInstance().player;
   if(p==null||b.isInvisible()||b.distanceToSqr(p)>324||b.level().getMaxLocalRawBrightness(b.blockPosition())>7)return;
   pose.pushPose();
   var root=getParentModel().root();
   root.translateAndRotate(pose);root.getChild("head").translateAndRotate(pose);
   eyes.render(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(DOT)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
   pose.popPose();
  }
 }
 static class Renderer extends MobRenderer<DeepHunter,Body>{
  Renderer(EntityRendererProvider.Context ctx){super(ctx,new Body(),.57f);addLayer(new Gaze(this));}
  public ResourceLocation getTextureLocation(DeepHunter e){return HIDE;}
 }
 static class Gaze extends RenderLayer<DeepHunter,Body>{
  Gaze(Renderer parent){super(parent);}
  public void render(PoseStack pose,MultiBufferSource out,int light,DeepHunter h,float a,float l,float dt,float t,float yaw,float pitch){
   if(h.isInvisible())return;
   var model=getParentModel();
   pose.pushPose();
   model.root().translateAndRotate(pose);
   model.torso.translateAndRotate(pose);
   model.head.translateAndRotate(pose);
   pose.translate(0,0,-.002);
   var pixels=out.getBuffer(RenderType.eyes(HIDE));
   for(int side=-1;side<=1;side+=2)
    model.head.getChild("eye"+side).render(pose,pixels,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
   pose.popPose();
  }
 }
 static class Body extends HierarchicalModel<DeepHunter>{
  final ModelPart base,torso,head,tail;
  final ModelPart[] legs=new ModelPart[4];
  static PartDefinition part(PartDefinition parent,String name,int u,int v,float x,float y,float z,float w,float h,float d,float a,float b,float c){
   return parent.addOrReplaceChild(name,CubeListBuilder.create().texOffs(u,v).addBox(x,y,z,w,h,d),PartPose.offset(a,b,c));
  }
  Body(){
   MeshDefinition mesh=new MeshDefinition();
   var root=mesh.getRoot();
   var body=part(root,"torso",0,0,-6,-5,-9,12,9,18,0,14,0);
   part(body,"ridge",62,0,-3,-6,-7,6,2,13,0,0,0);
   var skull=part(body,"head",0,30,-5,-4,-7,10,7,8,0,-1,-8);
   part(skull,"snout",40,31,-3,-1,-11,6,4,5,0,0,0);
   part(skull,"crestL",84,32,-1,-3,0,2,4,6,-5.35f,-2.5f,-3);
   part(skull,"crestR",84,32,-1,-3,0,2,4,6,5.35f,-2.5f,-3);
   for(int s:new int[]{-1,1}){
    part(skull,"eye"+s,72,48,-1,-.5f,-.5f,2,1,1,s*3,-1.5f,-6.8f);
    part(skull,"tooth"+s,86,48,-.5f,0,-.5f,1,2,1,s*2,2,-10);
   }
   var tailBase=part(body,"tail",0,51,-2,-2,0,4,4,12,0,-1,8);
   part(tailBase,"tip",40,51,-1,-1,0,2,2,10,0,0,11);
   for(int i=0;i<4;i++){
    var limb=part(root,"leg"+i,0,74,-2,-1,-2,4,7,5,(i%2==0?1:-1)*5,14,i<2?-6:6);
    part(limb,"paw",23,74,-1.5f,0,-3,3,5,5,0,5,0);
   }
   base=LayerDefinition.create(mesh,128,128).bakeRoot();
   torso=base.getChild("torso");head=torso.getChild("head");tail=torso.getChild("tail");
   for(int i=0;i<4;i++)legs[i]=base.getChild("leg"+i);
  }
  public ModelPart root(){return base;}
  public void setupAnim(DeepHunter e,float stride,float amount,float time,float yaw,float pitch){
   float crouch=e.crouchFrames>0?1:0;
   torso.y=14+2.7f*crouch+.24f*Mth.sin(time*.09f);
   torso.xRot=e.onGround()?0:-.14f;
   head.yRot=yaw*Mth.DEG_TO_RAD*.7f;head.xRot=pitch*Mth.DEG_TO_RAD-.12f*crouch;
   tail.yRot=Mth.sin(time*.11f)*.38f;tail.xRot=.18f-.25f*crouch;
   tail.getChild("tip").yRot=Mth.sin(time*.11f-.85f)*.44f;
   for(int i=0;i<4;i++){
    var leg=legs[i];
    leg.xRot=e.onGround()?Mth.cos(stride*.65f+(i==0||i==3?0:Mth.PI))*amount*.8f+(i<2?.65f:-.65f)*crouch:(i<2?-.88f:.9f);
    leg.y=14+2*crouch;
    leg.getChild("paw").xRot=-.65f*leg.xRot;
   }
  }
 }
}

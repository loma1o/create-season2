package friends.nature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.*;

final class GiantView extends EntityRenderer<Colossus>{
 GiantView(EntityRendererProvider.Context c){super(c);shadowRadius=.9f;}
 @Override public ResourceLocation getTextureLocation(Colossus e){return net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS;}
 private static void piece(Block b,PoseStack p,MultiBufferSource out,int light,float x,float y,float z,float w,float h,float d){
  // Split long stone slabs into courses with near-square texels.
  if(b!=Blocks.AMETHYST_BLOCK && h>1.5f*Math.max(w,d)){
   piece(b,p,out,light,x,y,z,w,h*.5f,d);
   piece(b,p,out,light,x,y+h*.5f,z,w*.98f,h*.5f,d*.98f);return;
  }
  p.pushPose();p.translate(x-w/2,y,z-d/2);p.scale(w,h,d);
  Minecraft.getInstance().getBlockRenderer().renderSingleBlock(b.defaultBlockState(),p,out,light,OverlayTexture.NO_OVERLAY);
  p.popPose();
 }
 @Override public void render(Colossus e,float yaw,float dt,PoseStack p,MultiBufferSource out,int light){
  if(e.isInvisible())return;
  p.pushPose();
  float t=e.tickCount+dt;
  int phase=e.state();
  boolean deep=e.getY()<0;
  Block base=deep?Blocks.DEEPSLATE:Blocks.STONE;
  Block cap=deep?Blocks.COBBLED_DEEPSLATE:Blocks.ANDESITE;
  if(e.dormant()){
   piece(base,p,out,light,0,0,0,1.94f,1.45f,1.94f);
   piece(Blocks.TUFF,p,out,light,-.14f,1.45f,0,1.63f,.83f,1.82f);
   piece(base,p,out,light,.12f,2.28f,.09f,1.32f,.92f,1.33f);
   piece(cap,p,out,light,.67f,1.45f,-.5f,.56f,1.14f,.77f);
  }else{
   p.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(dt,e.yHeadRotO,e.yHeadRot)));
   float lift=phase==Colossus.RAISE?1.07f:phase==Colossus.REST?-.33f:0;
   float gait=Mth.sin(e.walkAnimation.position(dt)*.55f)*e.walkAnimation.speed(dt)*.48f;
   for(int side:new int[]{-1,1}){
    piece(cap,p,out,light,side*.44f,0,gait*side,.71f,1.05f,.81f);
    piece(Blocks.TUFF,p,out,light,side*.44f,.02f,gait*side+.13f,.78f,.57f,.89f);
    p.pushPose();p.translate(.89*side,2.25,0);
    p.mulPose(Axis.XP.rotation(-lift*2.15f+gait*side));
    piece(base,p,out,light,0,-1.34f,0,.54f,1.51f,.72f);
    piece(cap,p,out,light,0,-1.58f,.08f,.72f,.7f,.82f);
    piece(Blocks.TUFF,p,out,light,0,-.06f,0,.73f,.59f,.88f);
    p.popPose();
   }
   piece(base,p,out,light,0,.97f,0,1.35f,1.61f,1.04f);
   piece(cap,p,out,light,0,1.78f,0,1.52f,.81f,1.16f);
   piece(base,p,out,light,0,2.58f,.16f,.99f,.77f,.88f);
   piece(Blocks.TUFF,p,out,light,0,2.96f,.23f,1.08f,.48f,.94f);
   int glow=phase==Colossus.WARN&&Mth.sin(t*.36f)<0?light:LightTexture.FULL_BRIGHT;
   piece(Blocks.AMETHYST_BLOCK,p,out,glow,-.21f,2.80f,.61f,.18f,.15f,.12f);
   piece(Blocks.AMETHYST_BLOCK,p,out,glow,.21f,2.80f,.61f,.18f,.15f,.12f);
   piece(Blocks.AMETHYST_BLOCK,p,out,glow,0,1.54f,.53f,.31f,.33f,.07f);
  }
  p.popPose();super.render(e,yaw,dt,p,out,light);
 }
}

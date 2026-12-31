package friends.maritime.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ashok.sablewaves.util.LongMap;
import friends.maritime.WaveColumns;
import friends.maritime.WaterView;
import friends.maritime.WaveBatch;
import com.mojang.blaze3d.vertex.*;
import org.joml.Matrix4f;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.multiplayer.ClientLevel;
import dev.ashok.sablewaves.client.WaveOverlayRenderer;
import dev.ashok.sablewaves.WavesConfig;
import dev.ashok.sablewaves.ocean.OceanConditions;
import friends.maritime.ShaderSea;
import friends.maritime.WaveFootprint;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WaveOverlayRenderer.class, remap = false)
abstract class SeaOverlayMixin {
    @org.spongepowered.asm.mixin.Shadow private double smoothTime;
    @Unique private final WaveBatch friends$batch = new WaveBatch();

    @Redirect(method={"render","drawOverlayPass"},require=2,allow=2,
        at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/Tesselator;begin(Lcom/mojang/blaze3d/vertex/VertexFormat$Mode;Lcom/mojang/blaze3d/vertex/VertexFormat;)Lcom/mojang/blaze3d/vertex/BufferBuilder;"))
    private BufferBuilder friends$begin(Tesselator tess,VertexFormat.Mode mode,VertexFormat format){
        BufferBuilder target=tess.begin(mode,format);
        friends$batch.begin(target,format,mode==VertexFormat.Mode.QUADS && ModList.get().isLoaded("sodium")
            && (!ModList.get().isLoaded("iris") || !net.irisshaders.iris.api.v0.IrisApi.getInstance().isShaderPackInUse()));
        return target;
    }

    @Redirect(method={"waterVertex","floodVertex","drawOverlayPass"},require=3,allow=3,
        at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/BufferBuilder;addVertex(Lorg/joml/Matrix4f;FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer friends$vertex(BufferBuilder target,Matrix4f matrix,float x,float y,float z){
        return friends$batch.vertex(target,matrix,x,y,z);
    }

    @Redirect(method={"render","drawOverlayPass"},require=2,allow=2,
        at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/BufferBuilder;build()Lcom/mojang/blaze3d/vertex/MeshData;"))
    private MeshData friends$finish(BufferBuilder target){
        friends$batch.finish();
        return target.build();
    }

    @Shadow private float spriteU(double u){throw new AssertionError();}
    @Shadow private float spriteV(double v){throw new AssertionError();}
    @Shadow private int waterVertex(BufferBuilder b,Matrix4f pose,Vec3 eye,double x,double y,double z,
            float u,float v,double height,int ix,int iz,int width,double spacing,double amplitude,
            int opacity,int tint,boolean foam,double shore,boolean texture,double light,double fade,double memory){
        throw new AssertionError();
    }

    // Width, spacing, amplitude, lighting, texture mode, foam mode, pose and eye are
    // fixed for this draw. Include variable shore and fade inputs at shared edges.
    @Redirect(method="render",require=4,allow=4,
        at=@At(value="INVOKE",target="Ldev/ashok/sablewaves/client/WaveOverlayRenderer;waterVertex(Lcom/mojang/blaze3d/vertex/BufferBuilder;Lorg/joml/Matrix4f;Lnet/minecraft/world/phys/Vec3;DDDFFDIIIDDIIZDZDDD)I"))
    private int friends$corner(WaveOverlayRenderer self,BufferBuilder b,Matrix4f pose,Vec3 eye,
            double x,double y,double z,float u,float v,double height,int ix,int iz,int width,
            double spacing,double amplitude,int opacity,int tint,boolean foam,double shore,
            boolean texture,double light,double fade,double memory){
        WaveBatch.Corner c=friends$batch.find(ix,iz,x,y,z,height,shore,fade,memory,tint,opacity);
        if(c!=null && !friends$batch.verify()){
            VertexConsumer out=friends$batch.vertex(b,pose,(float)(x-eye.x),(float)(y-eye.y),(float)(z-eye.z));
            if(texture)out.setUv(spriteU(u),spriteV(v));
            out.setColor(c.rgba>>>24,c.rgba>>>16&255,c.rgba>>>8&255,c.rgba&255);
            return c.foam;
        }
        int result=waterVertex(b,pose,eye,x,y,z,u,v,height,ix,iz,width,spacing,amplitude,opacity,tint,
                               foam,shore,texture,light,fade,memory);
        friends$batch.remember(ix,iz,result,c);
        return result;
    }

    @Unique private final WaveColumns friends$window = new WaveColumns();
    @Unique private final WaterView friends$view = new WaterView();
    @Unique private boolean friends$hidden;
    @Unique private boolean friends$reuse;
    @Shadow private int patchX;
    @Shadow private static long columnTtl(int x, int z) { throw new AssertionError(); }
    @Shadow private void patchAt(ClientLevel level, int x, int z, int y, long tick, WavesConfig config) { throw new AssertionError(); }
    @Shadow private int patchColour(int a, int b, int fallback) { throw new AssertionError(); }
    @Shadow private double patchCorner(int a, int b, int type, double fallback) { throw new AssertionError(); }

    // These are wet cells in render() only. Beach swash uses a different set of
    // ground heights and must always run its own neighbourhood calculation.
    @Redirect(method="render",require=1,allow=1,at=@At(value="INVOKE",
        target="Ldev/ashok/sablewaves/client/WaveOverlayRenderer;patchAt(Lnet/minecraft/client/multiplayer/ClientLevel;IIIJLdev/ashok/sablewaves/WavesConfig;)V"))
    private void friends$neighbours(WaveOverlayRenderer self, ClientLevel level, int x, int z, int y, long tick, WavesConfig config) {
        friends$reuse = friends$window.reuse(x,z,tick);
        // A single visible cell can be the last and first across frames.
        // The native one-entry cache keys only on x/z and ignores refreshes.
        patchX = Integer.MIN_VALUE;
        if (!friends$reuse) {
            patchAt(level,x,z,y,tick,config);
            friends$window.capture(x,z,tick);
        }
    }

    @Redirect(method="render",require=4,allow=4,at=@At(value="INVOKE",
        target="Ldev/ashok/sablewaves/client/WaveOverlayRenderer;patchColour(III)I"))
    private int friends$colour(WaveOverlayRenderer self,int a,int b,int center) {
        return friends$reuse ? friends$window.colour(a,b)
                : friends$window.saveColour(a,b,patchColour(a,b,center));
    }

    @Redirect(method="render",require=8,allow=8,at=@At(value="INVOKE",
        target="Ldev/ashok/sablewaves/client/WaveOverlayRenderer;patchCorner(IIID)D"))
    private double friends$depthOrShore(WaveOverlayRenderer self,int a,int b,int type,double center) {
        return friends$reuse ? friends$window.corner(a,b,type)
                : friends$window.saveCorner(a,b,type,patchCorner(a,b,type,center));
    }

    @Redirect(method = {"columnSurface", "borrowNeighbor"}, require = 2, allow = 2,
        at = @At(value = "INVOKE", target = "Ldev/ashok/sablewaves/util/LongMap;get(J)Ljava/lang/Object;"))
    private Object friends$columnRead(LongMap<?> source, long key) {
        return friends$window.read(source, key);
    }

    @Redirect(method = "columnSurface", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Ldev/ashok/sablewaves/util/LongMap;put(JLjava/lang/Object;)V"))
    private void friends$columnWrite(LongMap<Object> source, long key, Object value,
            @Local(argsOnly=true) long tick) {
        long expiry = tick + columnTtl((int)(key >>> 32), (int)key);
        friends$window.write(source, key, value, expiry);
    }

    @Redirect(method = {"render", "columnSurface"}, require = 2, allow = 2,
        at = @At(value = "INVOKE", target = "Ldev/ashok/sablewaves/util/LongMap;clear()V"))
    private void friends$clearColumns(LongMap<?> source) {
        source.clear();
        friends$window.clear();
    }

    @Shadow private double frameAmp;

    // Ocean time and wind have already advanced. Skip only the drawing work,
    // before acquiring a sprite, filling the height grid or opening a buffer.
    @Inject(method="render",at=@At(value="INVOKE",
        target="Ldev/ashok/sablewaves/client/WaveOverlayRenderer;acquireSprite()Z"),cancellable=true,require=1,allow=1)
    private void friends$waterView(RenderLevelStageEvent event, WavesConfig display, WavesConfig ocean, CallbackInfo ci) {
        // The extra foam mesh sits above the water surface. Drawing it from
        // below is both incorrect and expensive, particularly with open ocean in view.
        if (event.getCamera().getFluidInCamera() == net.minecraft.world.level.material.FogType.WATER) {
            ci.cancel();
            return;
        }
        friends$view.begin(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix(),
                com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix(),
                event.getPoseStack().last().pose(), event.getCamera().getPosition().y);
        ClientLevel level=net.minecraft.client.Minecraft.getInstance().level;
        if (level == null || (display.wakesEnabled && !dev.ashok.sablewaves.net.WakeStore.sources().isEmpty())) return;
        int sea = level.getSeaLevel();
        if (friends$view.belowView(sea, level.getMinBuildHeight(), display.waveOverlayRange, frameAmp)
                || WaveFootprint.dry(level, event.getCamera().getPosition(), sea, display.waveOverlayRange)) ci.cancel();
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "FIELD",
        target = "Ldev/ashok/sablewaves/WavesConfig;waveOverlayCullBehind:Z"))
    private boolean friends$cullBehind(boolean enabled, @Local(argsOnly = true) RenderLevelStageEvent event) {
        return WaveColumns.cullBehind(enabled, event.getCamera().getXRot());
    }

    // Keep column probes and their refresh order intact. Use the existing early exit
    // before patch/foam work, never mark a culled water column as a beach.
    @ModifyExpressionValue(method="render",require=1,allow=1,
        at=@At(value="INVOKE",target="Ldev/ashok/sablewaves/client/WaveOverlayRenderer$Column;surfaceY()F"))
    private float friends$outside(float surface,
            @Local(index=83) double x,@Local(index=85) double z,@Local(index=30) int radius,
            @Local(index=6) double amplitude) {
        friends$hidden = !Float.isNaN(surface) && friends$view.outside(x,z,surface,radius,amplitude);
        return friends$hidden ? Float.NaN : surface;
    }

    // Pinned 2.31.0 local 87 is (cell centre - camera).horizontalDistanceSquared.
    // Dry land alone takes this branch. Leave a block of slack for subdivided cells.
    @ModifyExpressionValue(method = "render", require = 1, allow = 1, at = @At(value = "FIELD",
        target = "Ldev/ashok/sablewaves/WavesConfig;waveOverlayBeachFoam:Z"))
    private boolean friends$nearbyBeach(boolean enabled, @Local(index = 87) double distanceSquared) {
        return !friends$hidden && WaveColumns.visibleSwash(enabled, distanceSquared);
    }

    @ModifyVariable(method = "beachSwash", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private double friends$swashFadeStart(double start) { return Math.min(27.0, start); }

    @ModifyVariable(method = "beachSwash", at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private double friends$swashFadeLength(double length) { return Math.min(9.0, length); }

    @org.spongepowered.asm.mixin.injection.Redirect(method = "render", require = 2,
        at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
            target = "Ldev/ashok/sablewaves/client/WaveOverlayRenderer;smoothTime:D"))
    private void friends$visualTime(WaveOverlayRenderer renderer, double ignored) {
        smoothTime = friends.maritime.WeatherClock.seconds();
    }

    // Anchor the native renderer's bounded water-column scan to sea level from a high shore.
    @ModifyVariable(method = "columnSurface", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int friends$coastalScan(int cameraY, @Local(argsOnly = true) ClientLevel level) {
        return WaveFootprint.probeY(cameraY, level.getSeaLevel());
    }

    // Beach swash uses the first solid top as its launch height. Ice is a lid, not a beach.
    @ModifyArg(method = "columnSurface", index = 4, at = @At(value = "INVOKE",
        target = "Ldev/ashok/sablewaves/client/WaveOverlayRenderer$Column;<init>(FIFFFJ)V"))
    private float friends$excludeFrozenSurface(float groundY, @Local(argsOnly = true) ClientLevel level,
            @Local(argsOnly = true, ordinal = 0) int x, @Local(argsOnly = true, ordinal = 1) int z) {
        if (!Float.isFinite(groundY)) return groundY;
        BlockPos top = new BlockPos(x, (int) groundY - 1, z);
        BlockState state = level.getBlockState(top);
        if (state.is(Blocks.SNOW)) state = level.getBlockState(top.below());
        if(Math.abs(groundY-level.getSeaLevel())<=1 && state.blocksMotion()
                && !state.is(BlockTags.SAND) && !state.is(Blocks.GRAVEL))return Float.NaN;
        return state.is(BlockTags.ICE) || state.is(Blocks.FROSTED_ICE) ? Float.NaN : groundY;
    }

    @ModifyReturnValue(method = "shape", at = @At("RETURN"))
    private static double friends$visualAmplitude(double height) {
        return height * 0.85;
    }

    // The local vanilla boat controller consumes this via ClientBoatOwner.
    @Inject(method = "activeOcean", at = @At("HEAD"), cancellable = true)
    private static void friends$physicalSurface(CallbackInfoReturnable<OceanConditions> ci) {
        if (ModList.get().isLoaded("iris") && ShaderSea.replacesOverlay()) ci.setReturnValue(ShaderSea.activeOcean());
    }

    @Inject(method = "onRenderStage", at = @At("HEAD"), cancellable = true)
    private void friends$oneSurface(RenderLevelStageEvent event, CallbackInfo ci) {
        if (ModList.get().isLoaded("iris") && ShaderSea.replacesOverlay()) ci.cancel();
    }
}

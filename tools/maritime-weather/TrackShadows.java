package friends.maritime;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import net.irisshaders.iris.shadows.ShadowRenderer;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class TrackShadows {
    public static boolean track(BlockEntity be) {
        return BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).getNamespace().equals("bits_n_tracks");
    }

    public static void render(RenderBuffers buffers, Vec3 camera) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || ShadowRenderer.MODELVIEW == null) return;
        float partialTick = CapturedRenderingState.INSTANCE.getTickDelta();
        var dispatcher = mc.getBlockEntityRenderDispatcher();
        var extension = (BlockEntityRenderDispatcherExtension) dispatcher;
        var poses = new PoseStack();
        poses.mulPose(ShadowRenderer.MODELVIEW);
        // Iris collects ordinary world block entities. Plot addresses need the ship transform.
        if (ShadowRenderer.visibleBlockEntities != null) {
            ShadowRenderer.visibleBlockEntities.removeIf(be -> track(be)
                && dev.ryanhcode.sable.Sable.HELPER.getContainingClient(be) != null);
        }
        for (var ship : SubLevelContainer.getContainer(mc.level).getAllSubLevels()) {
            var data = ship.getRenderData();
            if (data == null) continue;
            var transform = data.getTransformation(camera.x, camera.y, camera.z);
            var origin = ship.renderPose().rotationPoint();
            var localCamera = transform.invert(new Matrix4f()).transformPosition(new Vector3f());
            extension.sable$setCameraPosition(new Vec3(localCamera.x + origin.x(),
                localCamera.y + origin.y(), localCamera.z + origin.z()));
            poses.pushPose();
            poses.mulPose(transform);
            try {
                for (var holder : ship.getPlot().getLoadedChunks()) {
                    for (var be : holder.getChunk().getBlockEntities().values()) {
                        if (!track(be) || be.isRemoved()) continue;
                        var pos = be.getBlockPos();
                        var world = new org.joml.Vector3d(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
                        ship.renderPose().transformPosition(world);
                        double range = ShadowRenderer.renderDistance * 16.0 + 32.0;
                        if (world.distanceSquared(camera.x, camera.y, camera.z) > range * range) continue;
                        poses.pushPose();
                        try {
                            poses.translate(pos.getX() - origin.x(), pos.getY() - origin.y(), pos.getZ() - origin.z());
                            dispatcher.render(be, partialTick, poses, buffers.bufferSource());
                        } finally {
                            poses.popPose();
                        }
                    }
                }
            } finally {
                poses.popPose();
                extension.sable$setCameraPosition(null);
            }
        }
    }
}

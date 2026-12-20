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
        // Iris collects ordinary world block entities. Plot addresses need the ship transform.
        if (ShadowRenderer.visibleBlockEntities != null) {
            ShadowRenderer.visibleBlockEntities.removeIf(be -> track(be)
                && dev.ryanhcode.sable.Sable.HELPER.getContainingClient(be) != null);
        }
        var ships = SubLevelContainer.getContainer(mc.level);
        if (ships == null || ships.getAllSubLevels().isEmpty()) return;
        var poses = new PoseStack();
        poses.mulPose(ShadowRenderer.MODELVIEW);
        double range = Math.min(64.0, ShadowRenderer.renderDistance * 16.0 + 32.0);
        double padded = range + 16.0; // logical bounds can lead the interpolated render pose
        var world = new org.joml.Vector3d();
        var inverse = new Matrix4f();
        var eye = new Vector3f();
        for (var ship : ships.getAllSubLevels()) {
            var data = ship.getRenderData();
            if (data == null) continue;
            var box = ship.boundingBox();
            if (box.maxX() < camera.x - padded || box.minX() > camera.x + padded
                    || box.maxZ() < camera.z - padded || box.minZ() > camera.z + padded
                    || box.maxY() < camera.y - padded || box.minY() > camera.y + padded) continue;
            var transform = data.getTransformation(camera.x, camera.y, camera.z);
            var pose = ship.renderPose();
            var origin = pose.rotationPoint();
            var localCamera = transform.invert(inverse).transformPosition(eye.zero());
            extension.sable$setCameraPosition(new Vec3(localCamera.x + origin.x(),
                localCamera.y + origin.y(), localCamera.z + origin.z()));
            poses.pushPose();
            poses.mulPose(transform);
            try {
                for (var holder : ship.getPlot().getLoadedChunks()) {
                    for (var be : holder.getChunk().getBlockEntities().values()) {
                        if (!track(be) || be.isRemoved()) continue;
                        var pos = be.getBlockPos();
                        world.set(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
                        pose.transformPosition(world);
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

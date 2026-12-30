package friends.maritime;

import dev.ashok.sablewaves.SableWavesMod;
import dev.ashok.sablewaves.WavesConfig;
import dev.ashok.sablewaves.net.SeaSync;
import dev.ashok.sablewaves.ocean.OceanConditions;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import org.joml.Vector4f;

public final class ShaderSea {
    private static final ShoreMap shore = new ShoreMap();
    // Four long crests for the block mesh. Vessel physics keeps the full SW3 spectrum.
    private static final Vector4f[] waves = new Vector4f[4];
    private static final SeaEnvelope envelope = new SeaEnvelope();
    private static final Vector4f frame = new Vector4f();
    private static final Vector4f pattern = new Vector4f();
    private static final Vector4f waveClock = new Vector4f();
    private static final Vector4f region = new Vector4f();
    private static final Vector4f appearance = new Vector4f();
    private static final Vector4f surfaceDetail = new Vector4f();
    private static String lastPack;
    private static int lastFlags = -1;
    private static OceanConditions ocean;
    private static ClientLevel lastLevel;
    private static int localRevision, remoteRevision;
    private static boolean replacing;

    static {
        for (int i = 0; i < waves.length; i++) waves[i] = new Vector4f();
    }

    public static boolean replacesOverlay() { return replacing; }
    public static OceanConditions activeOcean() { return ocean; }
    public static int textureId() { return shore.textureId(); }

    public static void clear() {
        replacing = false;
        frame.set(0, -1.0e9f, 0, 0);
        surfaceDetail.zero();
        shore.reset();
        envelope.reset();
        ocean = null;
        lastLevel = null;
    }

    public static void register(UniformHolder holder) {
        var perFrame = UniformUpdateFrequency.PER_FRAME;
        holder.uniform4f(perFrame, "friendsSeaFrame", () -> frame);
        holder.uniform4f(perFrame, "friendsSeaAppearance", () -> appearance);
        holder.uniform4f(perFrame, "friendsSeaDetail", () -> surfaceDetail);
        holder.uniform4f(perFrame, "friendsSeaRegion", () -> region);
        holder.uniform4f(perFrame, "friendsSeaPattern", () -> pattern);
        holder.uniform4f(perFrame, "friendsWaveClock", () -> waveClock);
        for (int i = 0; i < waves.length; i++) {
            final int index = i;
            holder.uniform4f(perFrame, "friendsWave" + i, () -> waves[index]);
        }
    }

    public static void update(DeltaTracker tracker) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        String pack = level == null ? null : Iris.getCurrentPackName();
        boolean enabled = level != null && SeaVisualConfig.SHADER_WAVES.get();
        replacing = Wind.active(level) && enabled
                && (SeaShaderSource.PACK.equals(pack) ? SeaShaderSource.supported && SeaShaderSource.projectedMaterialSupported : ShaderVariants.active(pack)) && IrisApi.getInstance().isShaderPackInUse();
        if (level != null) {
            boolean overlay = SableWavesMod.config().waveOverlayEnabled;
            int flags = (replacing ? 1 : 0) | (SeaShaderSource.supported ? 2 : 0)
                    | (SeaShaderSource.distantSupported ? 4 : 0) | (SeaShaderSource.terrainSupported ? 8 : 0)
                    | (enabled ? 16 : 0) | (overlay ? 32 : 0) | (SeaShaderSource.projectedMaterialSupported ? 64 : 0);
            if (flags != lastFlags || !java.util.Objects.equals(pack, lastPack)) {
                com.mojang.logging.LogUtils.getLogger().info("Friends shader sea: active={}, shader={}, supportedSource={}, distantSource={}, groundSource={}, projectedMaterial={}, enabled={}, nativeOverlay={}",
                        replacing, pack, SeaShaderSource.supported, SeaShaderSource.distantSupported,
                        SeaShaderSource.terrainSupported, SeaShaderSource.projectedMaterialSupported, enabled, overlay);
                lastFlags = flags;
                lastPack = pack;
            }
        }
        if (!replacing) {
            if (ocean != null) clear();
            return;
        }
        if (level != lastLevel || localRevision != WavesConfig.revision() || remoteRevision != SeaSync.revision() || ocean == null) {
            var config = SableWavesMod.config();
            if (!mc.hasSingleplayerServer() && SeaSync.shape() != null) {
                config = new WavesConfig();
                SeaSync.shape().applyTo(config);
            }
            ocean = new OceanConditions(config);
            if (level != lastLevel) envelope.reset();
            lastLevel = level;
            localRevision = WavesConfig.revision();
            remoteRevision = SeaSync.revision();
        }
        if (!ocean.config().wavesEnabled) {
            frame.set(0, -1.0e9f, 0, 0);
            return;
        }
        var camera = mc.gameRenderer.getMainCamera().getPosition();
        int bx = Mth.floor(camera.x), bz = Mth.floor(camera.z);
        shore.update(level, bx >> 4, bz >> 4, ocean.config().wavesOnlyInOceans);
        double time = WeatherClock.seconds();
        LocalSea.weather(level, ocean, camera.x, camera.z);
        ocean.updateAt(level, time);
        envelope.begin(time, ocean.tideOffset(), BiomeWaves.gain(level,camera.x,camera.z));
        float meshEnd=Math.clamp((mc.options.getEffectiveRenderDistance()-2)*16.0f,16.0f,224.0f);
        float detail=(SeaVisualConfig.PROJECTED_COAST_FADE.get()?1:0)+(SeaVisualConfig.PROJECTED_RIPPLE.get()?2:0);
        appearance.set(SeaVisualConfig.CREST_FOAM.get().floatValue(),meshEnd,detail,envelope.region());
        float rain = switch (LocalSea.currentWeather(level)) {
            case DRIZZLE -> 0.35f;
            case LIGHT_RAIN -> 0.65f;
            case FREEZING_RAIN -> 0.5f;
            case HEAVY_RAIN, HAIL, THUNDERSTORM -> 1.0f;
            default -> 0.0f;
        };
        double dropClock=time*0.8;
        surfaceDetail.set(rain,(float)(dropClock-Math.floor(dropClock/256.0)*256.0),0,0);
        int patternX=Math.floorDiv(bx,64),patternZ=Math.floorDiv(bz,64);
        pattern.set(patternX,patternZ,(float)(camera.x-patternX*64.0),(float)(camera.z-patternZ*64.0));
        // Keep coordinates and phases small even far from spawn. Shader vertices are camera-relative.
        frame.set((float)((bx & 127) + camera.x - bx), (float)(level.getSeaLevel() - camera.y),
                  (float)((bz & 127) + camera.z - bz), envelope.tide());
        region.set((float)((Math.floorDiv(bx,8)&127)+(camera.x-Math.floorDiv(bx,8)*8.0)/8.0),
                   (float)((Math.floorDiv(bz,8)&127)+(camera.z-Math.floorDiv(bz,8)*8.0)/8.0),
                   (float)(((bx>>4)-32)*16.0-camera.x), (float)(((bz>>4)-32)*16.0-camera.z));
        var components = ocean.components();
        for (int i = 0; i < waves.length; i++) {
            var w = components[i];
            double kx = w.dirX * w.k, kz = w.dirZ * w.k;
            double phase = Math.IEEEremainder(kx * camera.x + kz * camera.z - w.omega * time + w.seed, 2 * Math.PI);
            waves[i].set((float)kx, (float)kz, (float)phase, envelope.amplitude(i, w.amplitude));
            waveClock.setComponent(i,(float)Math.IEEEremainder(-w.omega*time+w.seed,2*Math.PI));
        }
    }
}

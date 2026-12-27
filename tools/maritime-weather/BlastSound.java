package friends.maritime;

import com.sonicether.soundphysics.EfxResourceManager;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.EXTEfx;

/**
 * One state per Minecraft Channel. Only the sound executor writes the acoustic data.
 * The client tick publishes a single level. No master gain changes or new AL filters.
 */
public final class BlastSound {
    private static final ConcurrentHashMap<Integer, BlastSound> WORLD = new ConcurrentHashMap<>();
    static volatile float level;
    private boolean positional;
    private float baseVolume = 1, applied;
    private int filter;
    private EfxResourceManager manager;
    private float cutoff, directGain;

    public void relative(int id, boolean relative) {
        if (positional == !relative) return;
        if (relative) {
            apply(id, 0);
            close(id);
        } else {
            positional = true;
            WORLD.put(id, this);
        }
    }

    public void close(int id) {
        if (positional) WORLD.remove(id, this);
        positional = false;
        filter = 0;
        manager = null;
        applied = 0;
    }

    // Dynamic sounds and category sliders can change volume during the fade.
    public float volume(float dry) {
        baseVolume = dry;
        return gain();
    }

    private float gain() {
        return baseVolume * (1 - 0.55f * applied);
    }

    public void update(int id) {
        if (positional) apply(id, level);
    }

    private void apply(int id, float amount) {
        if (applied == amount) return;
        applied = amount;
        AL10.alSourcef(id, AL10.AL_GAIN, gain());
        if (filter != 0) setCutoff(id);
    }

    // Called after Sound Physics binds its filter. Store the unmodified parameters,
    // including the obstruction of this source. Never feed an attenuated value back.
    public static void environment(int id, EfxResourceManager manager, int filterId, float hf, float gain) {
        BlastSound sound = WORLD.get(id);
        if (sound == null || filterId <= 0) return;
        sound.manager = manager;
        sound.filter = filterId;
        sound.cutoff = hf;
        sound.directGain = gain;
        if (sound.applied > 0) sound.setCutoff(id);
    }

    private void setCutoff(int id) {
        // A device change or quality transition may have released the filter
        // while the same Minecraft channel is still alive.
        if (manager == null || manager.directFilterFor(id) != filter) {
            filter = 0;
            manager = null;
            return;
        }
        EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, directGain);
        EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, cutoff * (1 - 0.90f * applied));
        AL10.alSourcei(id, EXTEfx.AL_DIRECT_FILTER, filter);
    }
}

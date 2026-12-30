package friends.maritime;

import java.lang.ref.WeakReference;

public final class EchoFogFrameState {
    private WeakReference<Object> pipeline = new WeakReference<>(null);
    private WeakReference<Object> level = new WeakReference<>(null);
    private boolean previousNative;

    public void begin(Object nextPipeline, Object nextLevel, boolean previousApplied) {
        previousNative = previousApplied && matches(nextPipeline, nextLevel);
        pipeline = new WeakReference<>(nextPipeline);
        level = new WeakReference<>(nextLevel);
    }

    private boolean matches(Object currentPipeline, Object currentLevel) {
        return currentPipeline != null && currentLevel != null
                && pipeline.get() == currentPipeline && level.get() == currentLevel;
    }

    public boolean available(Object currentPipeline, Object currentLevel, boolean applied, boolean hasBounds) {
        return hasBounds && matches(currentPipeline, currentLevel) && (applied || previousNative);
    }
}

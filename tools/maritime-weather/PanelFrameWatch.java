package friends.maritime;

import com.mojang.logging.LogUtils;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;

public final class PanelFrameWatch {
    private static final Logger LOG = LogUtils.getLogger();
    private static final long LIMIT = TimeUnit.SECONDS.toNanos(1);
    private static volatile Thread renderThread;
    private static volatile long frameStart;
    private static long reportedStart;

    static {
        var timer = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "Camera Monitoring panel diagnostic");
            thread.setDaemon(true);
            return thread;
        });
        timer.scheduleWithFixedDelay(PanelFrameWatch::sample, 1, 1, TimeUnit.SECONDS);
    }

    public static boolean heapCritical() {
        Runtime vm = Runtime.getRuntime();
        return vm.totalMemory() - vm.freeMemory() >= 0.90 * vm.maxMemory();
    }

    public static void reportLowHeap() {
        LOG.warn("Camera Monitoring wall feeds suspended: Java heap usage at or above 90 percent");
    }

    public static long begin() {
        renderThread = Thread.currentThread();
        frameStart = System.nanoTime();
        return frameStart;
    }

    public static void end() {
        frameStart = 0;
    }

    public static boolean tooSlow(long started) {
        long elapsed = System.nanoTime() - started;
        if (elapsed < LIMIT) return false;
        LOG.warn("Camera Monitoring wall feeds suspended after a {} ms panel frame", TimeUnit.NANOSECONDS.toMillis(elapsed));
        return true;
    }

    private static void sample() {
        long started = frameStart;
        if (started == 0 || started == reportedStart || System.nanoTime() - started < LIMIT) return;
        StackTraceElement[] frames = renderThread.getStackTrace();
        if (started != frameStart) return;
        reportedStart = started;
        StringBuilder trace = new StringBuilder("Camera Monitoring slow panel frame, render thread:");
        for (StackTraceElement frame : frames) trace.append("\n    at ").append(frame);
        LOG.warn("{}", trace);
    }
}

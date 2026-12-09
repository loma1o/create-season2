package friends.maritime;

import java.util.ArrayDeque;

public final class CameraFeedPass {
    // All camera and terrain drawing runs on the render thread.
    private static ArrayDeque<Runnable> cleanup;

    public static boolean active() { return cleanup != null; }

    public static void onExit(Runnable restore) { cleanup.push(restore); }

    public static void run(Runnable draw) {
        var parent = cleanup;
        cleanup = new ArrayDeque<>();
        try {
            draw.run();
        } finally {
            try {
                while (!cleanup.isEmpty()) cleanup.pop().run();
            } finally {
                cleanup = parent;
            }
        }
    }
}

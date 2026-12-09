package friends.maritime;

public final class CameraFeedPass {
    // All camera and terrain drawing runs on the render thread.
    private static int depth;

    public static boolean active() { return depth > 0; }

    public static void run(Runnable draw) {
        depth++;
        try {
            draw.run();
        } finally {
            depth--;
        }
    }
}

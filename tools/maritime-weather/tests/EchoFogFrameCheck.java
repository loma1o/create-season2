import friends.maritime.EchoFogFrameState;

public class EchoFogFrameCheck {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        var state = new EchoFogFrameState();
        var pipeline = new Object();
        var world = new Object();
        var next = new Object();

        check(!state.available(pipeline, world, true, true), "uninitialized context");
        state.begin(pipeline, world, false);
        check(!state.available(pipeline, world, false, true), "first frame needs fallback");
        check(state.available(pipeline, world, true, true), "native completed");
        state.begin(pipeline, world, true);
        check(state.available(pipeline, world, false, true), "native available before current composite");
        check(!state.available(pipeline, world, true, false), "no sealed bounds");
        check(!state.available(next, world, true, true), "shader pipeline changed");
        check(!state.available(pipeline, next, true, true), "world changed");
        state.begin(pipeline, world, false);
        check(!state.available(pipeline, world, false, true), "missed native frame falls back");
        state.begin(next, world, true);
        check(!state.available(next, world, false, true), "stale native application after reload");
        check(state.available(next, world, true, true), "new pipeline confirmed");
        state.begin(next, null, true);
        check(!state.available(next, null, true, true), "no world");
        System.out.println("PASS: native confirmation, recovery, world/pipeline invalidation and sealed bounds");
    }
}

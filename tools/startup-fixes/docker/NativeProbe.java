package org.patryk3211.powergrid.electricity.sim.solver;

/** JNI ABI smoke test only, without Minecraft/NeoForge. */
public final class NativeMNA {
    private static native int verifySupport();
    public static void main(String[] args) {
        System.load(args[0]);
        int result = verifySupport();
        if (result != 0) throw new IllegalStateException("PowerGrid native7 CPU/ABI verification failed: " + result);
        System.out.println("PowerGrid native7 JNI verification passed; no Minecraft started.");
    }
}

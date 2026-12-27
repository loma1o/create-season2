package friends.nature;

/** Eight chronological button states per packet. The server owns the target, score and timer. */
final class ReelInput {
    static final int GRACE = 100;
    private static final int SIZE = 8;
    private final int[] groups;
    private int mask;

    ReelInput(Tension fish) {
        groups = new int[(fish.length + SIZE - 1) / SIZE];
    }

    // Called exactly once per simulated client tick. Zero means no packet yet.
    int step(Tension fish, boolean down) {
        int tick = fish.age;
        if (tick >= fish.length) return 0;
        if (down) mask |= 1 << (tick % SIZE);
        fish.step(down);
        if (fish.age % SIZE != 0 && fish.age != fish.length) return 0;
        int packet = ((1 + tick / SIZE) << SIZE) | mask;
        mask = 0;
        return packet;
    }

    // A group is write-once. Reject old edge messages, high bits and padding in the last byte.
    boolean accept(Tension fish, int packet) {
        int group = (packet >>> SIZE) - 1;
        if (group < 0 || group >= groups.length || groups[group] != 0) return false;
        int count = Math.min(SIZE, fish.length - group * SIZE);
        if ((packet & 255) >>> count != 0) return false;
        groups[group] = packet;
        return true;
    }

    // Process only contiguous input and never run ahead of the server clock.
    // Abandoning a round costs its bonus, never the catch itself.
    int grade(Tension fish, int elapsed) {
        while (fish.age < Math.min(elapsed, fish.length)) {
            int packet = groups[fish.age / SIZE];
            if (packet == 0) return elapsed >= fish.length + GRACE ? 0 : -1;
            fish.step((packet & (1 << (fish.age % SIZE))) != 0);
        }
        return fish.age == fish.length ? Tension.grade(fish.good, fish.length) : -1;
    }

    // NeoForge moves the action bar up when extra rows of hearts / armour are visible.
    static int panelY(int height, int occupied) {
        int center = height / 2;
        int action = height - Math.max(68, occupied + 9);
        return center + 17 + 40 <= action - 10 ? center + 17
                : Math.max(14, Math.min(center - 57, action - 50));
    }
}

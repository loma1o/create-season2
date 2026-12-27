package friends.nature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import java.util.Arrays;

/** Java-only checks, no game classes or network needed. */
public final class ReelInputCheck {
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }

    static int[] replay(int kind, int seed, int bonus, int mode, Random random) {
        Tension client = new Tension(kind, seed, bonus);
        Tension server = new Tension(kind, seed, bonus);
        ReelInput writer = new ReelInput(client), reader = new ReelInput(server);
        ArrayList<Integer> packets = new ArrayList<>();
        for (int i = 0; i < client.length; i++) {
            boolean hold = switch (mode) {
                case 0 -> (client.pos < client.center()) != client.inverted();
                case 1 -> false;
                case 2 -> true;
                default -> random.nextBoolean();
            };
            int packet = writer.step(client, hold);
            if (packet != 0) packets.add(packet);
        }
        check(writer.step(client, true) == 0 && packets.size() == (client.length + 7) / 8);
        for (int bad : new int[]{-1, 0, 1, 2, 3, 255, Integer.MAX_VALUE, Integer.MIN_VALUE, (packets.size()+1)<<8})
            check(!reader.accept(server, bad));
        if (client.length % 8 != 0)
            check(!reader.accept(server, packets.getLast() | 128));
        Collections.shuffle(packets, random);
        int elapsed = 0;
        for (int packet : packets) {
            check(reader.accept(server, packet) && !reader.accept(server, packet ^ 1));
            elapsed = Math.min(client.length - 1, elapsed + random.nextInt(10));
            check(reader.grade(server, elapsed) == -1 && server.age <= elapsed);
        }
        check(reader.grade(server, client.length - 1) == -1);
        int grade = reader.grade(server, client.length + random.nextInt(ReelInput.GRACE));
        check(server.pos == client.pos && server.good == client.good && server.age == client.length);
        check(grade == Tension.grade(client.good, client.length));
        Tension lost = new Tension(kind, seed, bonus);
        ReelInput partial = new ReelInput(lost);
        packets.remove(random.nextInt(packets.size()));
        for (int packet : packets) check(partial.accept(lost, packet));
        check(partial.grade(lost, lost.length + ReelInput.GRACE - 1) == -1);
        check(partial.grade(lost, lost.length + ReelInput.GRACE) == 0);
        return new int[]{server.good,grade};
    }

    public static void main(String[] args) {
        Random random = new Random(758);
        int[] grades = new int[3];
        for (int seed = -1000; seed < 1000; seed++) for (int kind = 0; kind < 5; kind++)
            for (int bonus = 0; bonus < 4; bonus++)
                grades[replay(kind, seed, bonus, random.nextInt(5), random)[1]]++;
        for (int h = 240; h <= 1440; h++) for (int occupied = 32; occupied <= 130; occupied++) {
            int y = ReelInput.panelY(h, occupied);
            check(y >= 14 && y + 40 <= h - Math.max(68, occupied + 9) - 10);
            check(y + 40 < h/2 - 7 || y - 3 > h/2 + 7);
        }
        System.out.println("Replayed with jitter, duplicates, omissions and invalid inputs. Grades " + Arrays.toString(grades));
    }
}

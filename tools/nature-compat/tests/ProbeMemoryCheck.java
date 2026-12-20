package friends.nature;

public final class ProbeMemoryCheck {
    public static void main(String[] args) {
        Runtime rt = Runtime.getRuntime();
        int expected = ProbeMemory.COLUMNS.split(",").length;
        ProbeMemory memory = new ProbeMemory();
        for (int i = 0; i < 3; i++) {
            StringBuilder row = new StringBuilder("prefix");
            memory.append(row,rt);
            String[] fields = row.toString().split(",");
            assert fields.length == expected && expected == 7 : row;
            assert Long.parseLong(fields[1]) > 0;
            assert Long.parseLong(fields[2]) == (rt.maxMemory() >> 20);
            boolean win = System.getProperty("os.name").startsWith("Windows") && args.length == 0;
            for (int j = 3; j < expected; j++) {
                long n = Long.parseLong(fields[j]);
                assert win ? n > 0 : n == -1 : row;
            }
            if (i == 0) System.out.println(row);
        }
    }
}

package friends.nature;

import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinBase.MEMORYSTATUSEX;
import com.sun.jna.platform.win32.WinNT.HANDLE;
import com.sun.jna.win32.StdCallLibrary;

/** Samples only this client, once per diagnostic interval. No polling outside a user-initiated probe. */
final class ProbeMemory {
    static final String COLUMNS = ",heap_committed_mib,heap_max_mib,process_private_mib,process_rss_mib,commit_available_mib,ram_available_mib";
    private Windows windows;

    ProbeMemory() {
        try {
            if (System.getProperty("os.name", "").startsWith("Windows")) windows = new Windows();
        } catch (RuntimeException | LinkageError unavailable) {
            windows = null;
        }
    }

    void append(StringBuilder row, Runtime runtime) {
        row.append(',').append(runtime.totalMemory() >> 20).append(',').append(runtime.maxMemory() >> 20);
        if (windows != null) {
            try {
                windows.sample(row);
                return;
            } catch (RuntimeException | LinkageError unavailable) {
                windows = null;
            }
        }
        row.append(",-1,-1,-1,-1");
    }

    // Only the Windows x64/ARM64 ABI has nine 64-bit SIZE_T fields after the two DWORDs.
    @Structure.FieldOrder({"cb","faults","peakRss","rss","quotaPagedPeak","quotaPaged",
        "quotaNonPagedPeak","quotaNonPaged","pageFile","peakPageFile","privateUsage"})
    public static final class Counters extends Structure {
        public int cb, faults;
        public long peakRss, rss, quotaPagedPeak, quotaPaged, quotaNonPagedPeak, quotaNonPaged;
        public long pageFile, peakPageFile, privateUsage;
    }

    public interface ProcessInfo extends StdCallLibrary {
        boolean K32GetProcessMemoryInfo(HANDLE process, Counters counters, int size);
    }

    private static final class Windows {
        private final Counters process = new Counters();
        private final MEMORYSTATUSEX system = new MEMORYSTATUSEX();
        private final ProcessInfo api;
        private final HANDLE current;

        Windows() {
            if (Native.SIZE_T_SIZE != Long.BYTES || process.size() != 80)
                throw new IllegalStateException("Unsupported memory counter layout");
            process.cb = process.size();
            api = Native.load("kernel32", ProcessInfo.class);
            current = Kernel32.INSTANCE.GetCurrentProcess();
        }

        void sample(StringBuilder row) {
            boolean procOk = api.K32GetProcessMemoryInfo(current, process, process.cb);
            boolean sysOk = Kernel32.INSTANCE.GlobalMemoryStatusEx(system);
            long available = sysOk ? system.ullAvailPageFile.longValue() >> 20 : -1;
            long ram = sysOk ? system.ullAvailPhys.longValue() >> 20 : -1;
            row.append(',').append(procOk ? process.privateUsage >> 20 : -1)
                .append(',').append(procOk ? process.rss >> 20 : -1)
                .append(',').append(available).append(',').append(ram);
        }
    }
}

package friends.check;

import io.github.zekerzhayard.forgewrapper.installer.Bootstrap;
import io.github.zekerzhayard.forgewrapper.installer.detector.DetectorLoader;
import io.github.zekerzhayard.forgewrapper.installer.detector.IFileDetector;
import io.github.zekerzhayard.forgewrapper.installer.util.ModuleUtil;
import java.io.*;
import java.net.*;
import java.lang.module.ModuleFinder;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Exercise the real service, module setup and installer. Never call the game entry point. */
public final class Probe {
    // BootstrapLauncher rejects a module when the legacy classpath has a different file for it.
    private static void verifyModules(Path dir) {
        var boot = ModuleLayer.boot().configuration();
        int checked = 0;
        var conflicts = new ArrayList<String>();
        String legacy = System.getProperty("legacyClassPath", System.getProperty("java.class.path"));
        for (String item : legacy.split(File.pathSeparator)) {
            Path file = Path.of(item);
            if (!file.getParent().equals(dir) || file.getFileName().toString().startsWith("ForgeWrapper-")) continue;
            for (var module : ModuleFinder.of(file).findAll()) {
                var name = module.descriptor().name();
                if (boot.findModule(name).isPresent()) conflicts.add(name);
            }
        }
        for (var module : boot.modules()) {
            var uri = module.reference().location();
            if (uri.isPresent() && uri.get().getScheme().equals("file") && Path.of(uri.get()).startsWith(dir)) checked++;
        }
        if (!conflicts.isEmpty() || checked != 8)
            throw new AssertionError("Local boot modules " + checked + ", duplicate modules " + conflicts);
        System.out.println("OK: 8 local boot modules, no duplicate paths.");
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Throwable {
        boolean fresh = args.length != 0 && args[0].equals("fresh");
        boolean download = args.length != 0 && args[0].equals("download");
        var requests = new ConcurrentLinkedQueue<String>();
        ProxySelector.setDefault(new ProxySelector() {
            public List<Proxy> select(URI uri) {
                if (download && "maven.neoforged.net".equals(uri.getHost()) &&
                        (("https".equals(uri.getScheme()) && uri.getPath().equals(
                         "/releases/net/neoforged/neoform/1.21.1-20240808.144430/neoform-1.21.1-20240808.144430.zip"))
                         || ("socket".equals(uri.getScheme()) && uri.getPort() == 443))) {
                    return List.of(Proxy.NO_PROXY);
                }
                if (fresh && ("https".equals(uri.getScheme()) ||
                        ("socket".equals(uri.getScheme()) && uri.getPort() == 443)) && Set.of("launchermeta.mojang.com",
                        "piston-meta.mojang.com", "launcher.mojang.com", "piston-data.mojang.com").contains(uri.getHost())) {
                    System.out.println("Vanilla metadata: " + uri.getHost());
                    return List.of(Proxy.NO_PROXY);
                }
                requests.add(String.valueOf(uri.getHost()));
                throw new IllegalStateException("Unexpected network access: " + uri.getScheme() + " " + uri.getHost() + " " + uri.getPort());
            }
            public void connectFailed(URI uri, SocketAddress address, IOException failure) {
                throw new AssertionError(uri.getHost(), failure);
            }
        });
        var d = DetectorLoader.loadDetector();
        if (!d.name().equals("Create Friends")) throw new AssertionError(d.name());
        Path dir = d.getLibraryDir();
        Path mc = d.getMinecraftJar("1.21.1");
        Path installer = d.getInstallerJar("net.neoforged", "neoforge", "21.1.268");
        if (!dir.equals(Path.of("../libraries").toRealPath()) || !installer.startsWith(dir)
                || mc.startsWith(dir)) throw new AssertionError("Unexpected library directory");
        if (download || (args.length != 0 && args[0].equals("paths"))) return;
        var urls = new URL[] { IFileDetector.class.getProtectionDomain().getCodeSource().getLocation(),
                               installer.toUri().toURL() };
        try (var cl = URLClassLoader.newInstance(urls, ModuleUtil.getPlatformClassLoader())) {
            var c = cl.loadClass("io.github.zekerzhayard.forgewrapper.installer.Installer");
            var data = (Map<String, Object>) c.getMethod("getData", File.class).invoke(null, dir.toFile());
            Bootstrap.bootstrap((String[]) data.get("jvmArgs"), mc.getFileName().toString(), dir.toString());
            verifyModules(dir);
            if (!Files.isSameFile(Path.of(System.getProperty("libraryDirectory")), dir))
                throw new AssertionError("Wrong FML library directory");
            if (!(boolean)c.getMethod("install", File.class, File.class, File.class)
                    .invoke(null, dir.toFile(), mc.toFile(), installer.toFile())) throw new AssertionError("Installer failed");
            ModuleUtil.setupClassPath(dir, (List<String>) data.get("extraLibraries"));
            Class<?> next = Class.forName((String) data.get("mainClass"), false, Probe.class.getClassLoader());
            if (!next.getName().equals("cpw.mods.bootstraplauncher.BootstrapLauncher") || !requests.isEmpty())
                throw new AssertionError(next + " " + requests);
            System.out.println("OK: bootstrap resolved, zero NeoForge requests. No game launched.");
        }
    }
}

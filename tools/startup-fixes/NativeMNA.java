package org.patryk3211.powergrid.electricity.sim.solver;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.HexFormat;
import java.util.zip.ZipFile;

// Standalone verification JVM only. Never put this helper or the source archive in mods/.
public final class NativeMNA {
    static final String LIB = "libpowergridNative7.so";
    static final String ABI = "org/patryk3211/powergrid/electricity/sim/solver/NativeMNA.class";
    static final String ABI_HASH = "29725904ce75b0354346e3e81b6b62ace145db0a6422a5628f47f3549dc2ef3a";
    static final String LIB_HASH = "c90e98869ed32ed8bff68aa5a856f4507ca09025a6152d9df718115637c8e837";
    static final String ARCHIVE_HASH = "d5d7075b1977b449f196468963cdf24910844823ea0c67d7a3698ac4702e399978337b38aaf60b6cf7ebb089f712cb8b2dc0c2920e6bf39273bae608de5c13c4";
    private static native int verifySupport();

    static void check(byte[] data,String hash) throws Exception {
        var alg = MessageDigest.getInstance(hash.length()==64?"SHA-256":"SHA-512");
        if (!HexFormat.of().formatHex(alg.digest(data)).equals(hash)) throw new IOException("Unexpected PowerGrid file hash");
    }
    static byte[] read(ZipFile jar,String key,int limit) throws IOException {
        var entry=jar.getEntry(key);
        if(entry==null||entry.getSize()<0||entry.getSize()>limit)throw new IOException("Invalid entry "+key);
        try(var in=jar.getInputStream(entry)){return in.readNBytes(limit+1);}
    }
    public static void main(String[] args) throws Exception {
        boolean audit=args.length==1&&args[0].equals("--audit");
        if(!audit&&(!System.getProperty("os.name").equals("Linux")||!System.getProperty("os.arch").equals("amd64"))){
            System.out.println("[Friends native7] Skipped outside Linux amd64");return;
        }
        Path src=Path.of("config/friends/powergrid-native7.bin");
        Path mod=Path.of("mods/powergrid-mc1.21.1-0.6.2.jar");
        if(Files.size(src)!=7965088)throw new IOException("Unexpected archive length");
        check(Files.readAllBytes(src),ARCHIVE_HASH);
        byte[] lib;
        try(var current=new ZipFile(mod.toFile());var previous=new ZipFile(src.toFile())){
            check(read(current,ABI,50000),ABI_HASH);
            check(read(previous,ABI,50000),ABI_HASH);
            lib=read(previous,"native/linux/"+LIB,4_000_000);
            check(lib,LIB_HASH);
        }
        if(audit){System.out.println("[Friends native7] Archive, library and both JNI classes verified");return;}
        Path dir=Path.of(".pg-native");
        if(Files.isSymbolicLink(dir))throw new IOException("Refusing symlink directory");
        Files.createDirectories(dir);
        Path out=dir.resolve(LIB);
        if(Files.exists(out,LinkOption.NOFOLLOW_LINKS)){
            if(!Files.isRegularFile(out,LinkOption.NOFOLLOW_LINKS)||Files.size(out)!=lib.length)
                throw new IOException("Leaving existing native file untouched");
            check(Files.readAllBytes(out),LIB_HASH);
            System.out.println("[Friends native7] Verified existing Linux library");return;
        }
        Path tmp=Files.createTempFile(dir,"pg7-",".so");
        try {
            Files.write(tmp,lib);
            check(Files.readAllBytes(tmp),LIB_HASH);
            System.load(tmp.toAbsolutePath().toString());
            if(verifySupport()!=0)throw new IOException("CPU does not support native7");
            Files.move(tmp,out);
            System.out.println("[Friends native7] Linux JNI check passed and native7 installed");
        } finally {Files.deleteIfExists(tmp);}
    }
}

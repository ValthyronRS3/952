package com.rs.tools;

import com.rs.cache.Cache;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;

/**
 * Confirms the files the 950 lobby and login still address are present in cache 2779.
 * Byte hashes are allowed to differ; a missing file means that id is gone and login cannot proceed.
 */
public final class Cache952ContentCheck {
    private static final int[][] FILES = {
        { 3, 906, 0 },
        { 3, 1473, 0 },
        { 12, 1362, 0 },
        { 12, 1558, 0 },
        { 12, 8491, 0 },
        { 12, 8492, 0 },
        { 12, 84, 0 },
        { 12, 8546, 0 },
        { 12, 655, 0 },
        { 12, 8508, 0 }
    };

    private Cache952ContentCheck() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Cache952ContentCheck <flat-cache>");
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        int missing = 0;
        for (int[] file : FILES) {
            byte[] data = Cache.STORE.getIndexes()[file[0]].getFile(file[1], file[2]);
            String where = file[0] + "/" + file[1] + "/" + file[2];
            if (data == null) {
                missing++;
                System.out.println("MISSING " + where);
            } else {
                System.out.println("present " + where + " sha256=" + sha256(data) + " bytes=" + data.length);
            }
        }
        if (missing > 0) {
            System.out.println(missing + " critical 952 cache file(s) are missing.");
            System.exit(1);
        }
        System.out.println("952 content check: " + FILES.length + " critical files present.");
    }

    private static String sha256(byte[] data) throws Exception {
        StringBuilder out = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(data))
            out.append(String.format("%02x", b & 255));
        return out.toString();
    }
}

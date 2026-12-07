package com.rs.tools;

import com.moandjiezana.toml.Toml;
import com.opennxt.model.files.ClientConfig;
import com.opennxt.tools.impl.ClientPatcher;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.zip.CRC32;

/** Writes patched jav_config.ws for the RSA-patched 952 clients already on disk. */
public final class Write952ClientConfig {
    private Write952ClientConfig() { }

    public static void main(String[] args) throws Exception {
        Path root = args.length > 0 ? Paths.get(args[0]) : Paths.get(".");
        Toml launcher = new Toml().read(root.resolve("OpenNXT/data/config/rsa.toml").toFile()).getTable("launcher");
        BigInteger exponent = new BigInteger(launcher.getString("exponent"), 16);
        BigInteger modulus = new BigInteger(launcher.getString("modulus"), 16);
        for (String type : new String[] { "win64", "bt10" }) {
            Path original = root.resolve("OpenNXT/data/clients/952/" + type + "/original/jav_config.ws");
            Path patchedDir = root.resolve("OpenNXT/data/clients/952/" + type + "/patched");
            // The downloaded config is ISO-8859-1 (Français, Português). OpenNXT reads UTF-8.
            String text = new String(Files.readAllBytes(original), StandardCharsets.ISO_8859_1);
            ClientConfig config = new ClientConfig(readConfig(text));
            int download = 0;
            while (config.get("download_name_" + download) != null) {
                String name = config.get("download_name_" + download);
                byte[] data = Files.readAllBytes(patchedDir.resolve(name));
                CRC32 crc = new CRC32();
                crc.update(data);
                config.set("download_crc_" + download, Long.toString(crc.getValue()));
                config.set("download_hash_" + download,
                    ClientPatcher.Companion.generateFileHash(data, modulus, exponent));
                download++;
            }
            Path patchedConfig = patchedDir.resolve("jav_config.ws");
            ClientConfig.Companion.save(config, patchedConfig);
            Path compressed = root.resolve("OpenNXT/data/clients/952/" + type + "/compressed/jav_config.ws");
            Files.createDirectories(compressed.getParent());
            Files.copy(patchedConfig, compressed, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Wrote " + patchedConfig);
        }
    }

    /** Same key split as ClientConfig, without requiring the source file to already be UTF-8. */
    private static LinkedHashMap<String, String> readConfig(String text) {
        LinkedHashMap<String, String> entries = new LinkedHashMap<String, String>();
        for (String raw : text.split("\n")) {
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            if (line.isEmpty()) continue;
            String[] bits = line.split("=", 2);
            String key = bits[0];
            String value = bits.length > 1 ? bits[1] : "";
            if (key.equals("msg") || key.equals("param")) {
                String[] three = line.split("=", 3);
                key = three[0] + "=" + three[1];
                value = three.length > 2 ? three[2] : "";
            }
            entries.put(key, value);
        }
        return entries;
    }
}

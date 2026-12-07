package com.rs.tools;

import java.lang.classfile.*;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Makes the 950 cache fingerprints advisory: every String.equals / equalsIgnoreCase and MessageDigest.isEqual call of
 * the native client package goes through Lenient952.pin / pinIgnoreCase / digest. Run after Rewrite952Verifiers, with the
 * same arguments: the engine jar, patches952/classes (read first, written to) and patches/classes.
 */
public final class Rewrite952Pins {
    static final ClassDesc LENIENT = ClassDesc.of("com.rs.game.player.client.Lenient952");
    static final ClassDesc STRING = ConstantDescs.CD_String, BYTES = ConstantDescs.CD_byte.arrayType();

    public static void main(String[] args) throws Exception {
        Path jarPath = Paths.get(args[0]), out = Paths.get(args[1]), mid = Paths.get(args[2]);
        Set<String> names = new TreeSet<String>();
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            for (Enumeration<JarEntry> e = jar.entries(); e.hasMoreElements();) names.add(e.nextElement().getName());
            for (Path root : new Path[]{out, mid}) {
                Path dir = root.resolve("com/rs/game/player/client");
                if (Files.isDirectory(dir)) try (java.util.stream.Stream<Path> s = Files.list(dir)) {
                    s.forEach(p -> names.add("com/rs/game/player/client/" + p.getFileName()));
                }
            }
            int classes = 0, sites = 0;
            for (String n : names) {
                if (!n.startsWith("com/rs/game/player/client/") || !n.endsWith(".class") || n.endsWith("/Lenient952.class") || n.contains("Lenient952$")) continue;
                byte[] bytes;
                if (Files.exists(out.resolve(n))) bytes = Files.readAllBytes(out.resolve(n));
                else if (Files.exists(mid.resolve(n))) bytes = Files.readAllBytes(mid.resolve(n));
                else { JarEntry entry = jar.getJarEntry(n); if (entry == null) continue; try (java.io.InputStream in = jar.getInputStream(entry)) { bytes = in.readAllBytes(); } }
                final int[] count = {0};
                ClassFile cf = ClassFile.of();
                byte[] result = cf.transformClass(cf.parse(bytes), ClassTransform.transformingMethodBodies((cb, el) -> {
                    if (el instanceof InvokeInstruction i) {
                        String owner = i.owner().asInternalName(), name = i.name().stringValue(), type = i.type().stringValue();
                        if (owner.equals("java/lang/String") && name.equals("equals") && type.equals("(Ljava/lang/Object;)Z")) {
                            cb.invokestatic(LENIENT, "pin", MethodTypeDesc.of(ConstantDescs.CD_boolean, STRING, ConstantDescs.CD_Object)); count[0]++; return;
                        }
                        if (owner.equals("java/lang/String") && name.equals("equalsIgnoreCase")) {
                            cb.invokestatic(LENIENT, "pinIgnoreCase", MethodTypeDesc.of(ConstantDescs.CD_boolean, STRING, STRING)); count[0]++; return;
                        }
                        if (owner.equals("java/security/MessageDigest") && name.equals("isEqual")) {
                            cb.invokestatic(LENIENT, "digest", MethodTypeDesc.of(ConstantDescs.CD_boolean, BYTES, BYTES)); count[0]++; return;
                        }
                    }
                    cb.with(el);
                }));
                if (count[0] == 0) continue;
                Path dst = out.resolve(n);
                Files.createDirectories(dst.getParent());
                Files.write(dst, result);
                classes++; sites += count[0];
            }
            System.out.println("PINS advisory: classes=" + classes + " call sites=" + sites);
        }
    }
}

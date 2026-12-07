package com.rs.tools;

import java.lang.classfile.*;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** Wraps every static void no-argument verify* method of the native client package so a failure is reported, not thrown. */
public final class Rewrite952Verifiers {
    static final ClassDesc LENIENT = ClassDesc.of("com.rs.game.player.client.Lenient952");
    static final String SUFFIX = "$strict952";

    static boolean target(MethodModel m) {
        String n = m.methodName().stringValue();
        return (m.flags().flagsMask() & ClassFile.ACC_STATIC) != 0 && n.startsWith("verify") && !n.endsWith(SUFFIX)
            && m.methodType().stringValue().equals("()V") && m.code().isPresent();
    }

    public static void main(String[] args) throws Exception {
        Path jarPath = Paths.get(args[0]), out = Paths.get(args[1]), mid = Paths.get(args[2]);
        int rewritten = 0, methods = 0, already = 0;
        List<String> others = new ArrayList<String>();
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            for (Enumeration<JarEntry> e = jar.entries(); e.hasMoreElements();) {
                JarEntry entry = e.nextElement();
                String n = entry.getName();
                if (!n.startsWith("com/rs/game/player/client/") || !n.endsWith(".class")) continue;
                byte[] bytes;
                if (Files.exists(out.resolve(n))) bytes = Files.readAllBytes(out.resolve(n));
                else if (Files.exists(mid.resolve(n))) bytes = Files.readAllBytes(mid.resolve(n));
                else try (java.io.InputStream in = jar.getInputStream(entry)) { bytes = in.readAllBytes(); }
                ClassFile cf = ClassFile.of();
                ClassModel cm = cf.parse(bytes);
                boolean done = false; int count = 0;
                for (MethodModel m : cm.methods()) {
                    String mn = m.methodName().stringValue();
                    if (mn.endsWith(SUFFIX)) done = true;
                    if (target(m)) count++;
                    else if ((m.flags().flagsMask() & ClassFile.ACC_STATIC) != 0 && mn.startsWith("verify") && !mn.endsWith(SUFFIX))
                        others.add(n.substring(26, n.length() - 6) + "." + mn + m.methodType().stringValue());
                }
                if (done) { already++; continue; }
                if (count == 0) continue;
                final ClassDesc self = cm.thisClass().asSymbol();
                final boolean itf = (cm.flags().flagsMask() & ClassFile.ACC_INTERFACE) != 0;
                final String simple = n.substring(26, n.length() - 6);
                byte[] result = cf.transformClass(cm, (cb, ce) -> {
                    if (!(ce instanceof MethodModel mm) || !target(mm)) { cb.with(ce); return; }
                    final String name = mm.methodName().stringValue();
                    final MethodTypeDesc desc = mm.methodTypeSymbol();
                    final int flags = mm.flags().flagsMask();
                    cb.withMethod(name + SUFFIX, desc, flags | ClassFile.ACC_SYNTHETIC, mb -> {
                        for (MethodElement me : mm) if (!(me instanceof AccessFlags)) mb.with(me);
                    });
                    final String key = simple + "." + name;
                    cb.withMethod(name, desc, flags, mb -> mb.withCode(code -> {
                        Label go = code.newLabel();
                        code.ldc(key);
                        code.invokestatic(LENIENT, "skip", MethodTypeDesc.of(ConstantDescs.CD_boolean, ConstantDescs.CD_String));
                        code.ifeq(go);
                        code.return_();
                        code.labelBinding(go);
                        code.trying(b -> b.invokestatic(self, name + SUFFIX, desc, itf),
                            c -> c.catching(ConstantDescs.CD_Throwable, h -> {
                                int slot = h.allocateLocal(TypeKind.REFERENCE);
                                h.astore(slot);
                                h.ldc(key);
                                h.aload(slot);
                                h.invokestatic(LENIENT, "failed", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_String, ConstantDescs.CD_Throwable));
                            }));
                        code.return_();
                    }));
                });
                Path dst = out.resolve(n);
                Files.createDirectories(dst.getParent());
                Files.write(dst, result);
                rewritten++; methods += count;
            }
        }
        System.out.println("REWRITTEN classes=" + rewritten + " methods=" + methods + " alreadyDone=" + already);
        System.out.println("OTHER static verify* not wrapped: " + others.size());
        for (String o : others) System.out.println("  " + o);
    }
}
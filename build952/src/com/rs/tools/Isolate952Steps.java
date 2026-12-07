package com.rs.tools;

import java.lang.classfile.*;
import java.lang.classfile.instruction.ExceptionCatch;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.lang.constant.ClassDesc;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;

/** Makes each void call inside the named methods of one class report a failure and carry on (952 start-up sequences). */
public final class Isolate952Steps {
    static final ClassDesc LENIENT = ClassDesc.of("com.rs.game.player.client.Lenient952");

    public static void main(String[] args) throws Exception {
        Path jarPath = Paths.get(args[0]), out = Paths.get(args[1]), mid = Paths.get(args[2]);
        String n = args[3].replace('.', '/') + ".class";
        Set<String> names = new HashSet<String>(Arrays.asList(args).subList(4, args.length));
        Path original = out.resolve(n + ".orig952");
        byte[] bytes;
        if (Files.exists(original)) bytes = Files.readAllBytes(original);
        else {
            if (Files.exists(out.resolve(n))) bytes = Files.readAllBytes(out.resolve(n));
            else if (Files.exists(mid.resolve(n))) bytes = Files.readAllBytes(mid.resolve(n));
            else try (JarFile jar = new JarFile(jarPath.toFile()); java.io.InputStream in = jar.getInputStream(jar.getEntry(n))) { bytes = in.readAllBytes(); }
            Files.createDirectories(original.getParent());
            Files.write(original, bytes);
        }
        ClassFile cf = ClassFile.of();
        ClassModel cm = cf.parse(bytes);
        final String simple = n.substring(n.lastIndexOf('/') + 1, n.length() - 6);
        final int[] wrapped = {0};
        byte[] result = cf.transformClass(cm, (cb, ce) -> {
            if (!(ce instanceof MethodModel mm) || !names.contains(mm.methodName().stringValue()) || mm.code().isEmpty()) { cb.with(ce); return; }
            final String method = mm.methodName().stringValue();
            // The method's own handlers (a finally, for instance) must come after the new ones in the
            // exception table or they would catch first, so they are held back to the end.
            final List<CodeElement> outer = new ArrayList<CodeElement>();
            CodeTransform transform = new CodeTransform() {
                @Override public void accept(CodeBuilder cob, CodeElement el) {
                    if (el instanceof ExceptionCatch) { outer.add(el); return; }
                    if (el instanceof InvokeInstruction inv && !inv.name().equalsString("<init>")
                            && inv.typeSymbol().returnType().equals(ConstantDescs.CD_void)
                            && !inv.owner().asSymbol().equals(LENIENT)) {
                        final String key = simple + "." + method + " -> " + inv.owner().asSymbol().displayName() + "." + inv.name().stringValue();
                        wrapped[0]++;
                        cob.trying(b -> b.with(el), c -> c.catching(ConstantDescs.CD_Throwable, h -> {
                            int slot = h.allocateLocal(TypeKind.REFERENCE);
                            h.astore(slot);
                            h.ldc(key);
                            h.aload(slot);
                            h.invokestatic(LENIENT, "stepFailed", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_String, ConstantDescs.CD_Throwable));
                        }));
                    } else cob.with(el);
                }
                @Override public void atEnd(CodeBuilder cob) { for (CodeElement e : outer) cob.with(e); outer.clear(); }
            };
            cb.transformMethod(mm, MethodTransform.transformingCode(transform));
        });
        Files.write(out.resolve(n), result);
        System.out.println("ISOLATED " + simple + " " + names + ": " + wrapped[0] + " calls");
    }
}
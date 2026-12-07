package com.rs.tools;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** Runs every static no-argument verify method of the native client package against the selected cache. */
public final class Probe952Verifiers {
    public static void main(String[] args) throws Exception {
        com.rs.cache.Cache.initFlatReadOnly(Paths.get(args[0]));
        TreeSet<String> names = new TreeSet<String>();
        try (JarFile jar = new JarFile(args[1])) {
            for (Enumeration<JarEntry> e = jar.entries(); e.hasMoreElements();) {
                String n = e.nextElement().getName();
                if (n.startsWith("com/rs/game/player/client/") && n.endsWith(".class") && n.indexOf('$') < 0)
                    names.add(n.substring(0, n.length() - 6).replace('/', '.'));
            }
        }
        int ok = 0, bad = 0, classFail = 0;
        for (String name : names) {
            Class<?> type;
            try { type = Class.forName(name, false, Probe952Verifiers.class.getClassLoader()); }
            catch (Throwable t) { classFail++; continue; }
            Method[] methods;
            try { methods = type.getDeclaredMethods(); } catch (Throwable t) { classFail++; continue; }
            for (Method m : methods) {
                if (!Modifier.isStatic(m.getModifiers()) || m.getParameterCount() != 0 || !m.getName().startsWith("verify")) continue;
                try {
                    m.setAccessible(true);
                    m.invoke(null);
                    ok++;
                } catch (Throwable t) {
                    Throwable c = t;
                    while (c.getCause() != null && (c instanceof java.lang.reflect.InvocationTargetException || c instanceof ExceptionInInitializerError)) c = c.getCause();
                    String msg = String.valueOf(c.getMessage());
                    int nl = msg.indexOf('\n');
                    if (nl > 0) msg = msg.substring(0, nl);
                    if (msg.length() > 170) msg = msg.substring(0, 170);
                    StackTraceElement at = c.getStackTrace().length > 0 ? c.getStackTrace()[0] : null;
                    System.out.println("FAIL " + type.getSimpleName() + "." + m.getName() + " -> " + c.getClass().getSimpleName() + ": " + msg + (at == null ? "" : " @" + at.getFileName() + ":" + at.getLineNumber()));
                    bad++;
                }
            }
        }
        System.out.println("SUMMARY ok=" + ok + " failed=" + bad + " classesSkipped=" + classFail + " classes=" + names.size());
        System.exit(0);
    }
}
package com.rs.tools;

import com.rs.network.protocol.modern950.Wire952;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * Audit helper for build952\audit_layouts.py. Reads "opcode950 hexPayload" lines and prints
 * "opcode950 hexPayload opcode952 hexPayload952" using the live server translation.
 * With the argument "client" the lines are "opcode952 hexPayload" and the 950 form is printed.
 */
public final class Wire952Probe {
    public static void main(String[] args) throws Exception {
        boolean client = args.length > 0 && args[0].equals("client");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        for (String line; (line = in.readLine()) != null;) {
            String[] f = line.trim().split("\\s+");
            if (f.length < 2) continue;
            int op = Integer.parseInt(f[0]);
            byte[] p = new byte[f[1].length() / 2];
            for (int i = 0; i < p.length; i++) p[i] = (byte) Integer.parseInt(f[1].substring(2 * i, 2 * i + 2), 16);
            int other;
            byte[] out = null;
            try {
                other = client ? Wire952.toNative950Opcode(op) : Wire952.serverOpcode(op);
                if (other >= 0) out = client ? Wire952.toNative950(op, p) : Wire952.toWire952(op, p);
            } catch (RuntimeException failure) {
                other = -2;
            }
            StringBuilder hex = new StringBuilder();
            if (out != null) for (byte b : out) hex.append(String.format("%02x", b & 255));
            System.out.println(op + " " + f[1] + " " + (out == null && other >= 0 ? -3 : other) + " " + hex);
        }
    }
}

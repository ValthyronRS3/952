package com.rs.game.player.client;

import com.rs.cache.Cache;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Two things at once, because the second is only worth anything if the first passes.
 *
 * <p><b>1. Calibration.</b> Walk every component in the cache: locate the option run's tail anchor
 * backwards, then parse the params / hooks / transmit-list block forwards from it, and require the
 * walk to land exactly on EOF. The pass rate is printed per component format. A parse that lands on
 * EOF for ~100% of components is the evidence that the block layout used here (25 hook slots on
 * format 11, 21 on the older formats, then the five transmit lists) is the real one - the same
 * "calibrate against components whose answer is already known" discipline
 * {@code DestroyEventMaskProbe} uses.
 *
 * <p><b>2. The question.</b> Which components transmit a given container id? The previous pass
 * answered "none transmits 623" and concluded the 910 money-pouch container reaches nothing in this
 * client. That answer came from a scan that skipped every format-11 group, so it proved nothing.
 *
 * <p>Usage: {@code s4_probe pouchui tools/PouchContainerScan.java
 * com.rs.game.player.client.PouchContainerScan <containerId> [...]}
 */
public final class PouchContainerScan {

    private PouchContainerScan() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] wanted = new int[args.length - 1];
        for (int i = 1; i < args.length; i++) wanted[i - 1] = Integer.parseInt(args[i]);

        int groups = Cache.STORE.getIndexes()[3].getLastArchiveId() + 1;
        int[] seen = new int[16], ok = new int[16], noAnchor = new int[16], ambiguous = new int[16];
        int[][] hookCounts = new int[16][5];
        int total = 0, hits = 0;
        for (int group = 0; group < groups; group++) {
            int last;
            try { last = Cache.STORE.getIndexes()[3].getLastFileId(group); }
            catch (RuntimeException absent) { continue; }
            for (int file = 0; file <= last; file++) {
                byte[] raw;
                try { raw = Cache.STORE.getIndexes()[3].getFile(group, file); }
                catch (RuntimeException absent) { continue; }
                if (raw == null || raw.length < 20) continue;
                total++;
                int format = raw[0] & 255;
                int bucket = format == 255 ? 15 : Math.min(format, 14);
                seen[bucket]++;
                int at;
                try { at = PouchComponentProbe.anchor(raw); }
                catch (Throwable broken) { noAnchor[bucket]++; continue; }
                // Do not assume the hook-slot count: try every plausible one and keep it only when
                // exactly ONE lands on EOF. A component two counts can both explain is ambiguous
                // and is reported, never silently believed.
                PouchComponentProbe.Decoded decoded = null;
                int matches = 0, matchedCount = -1;
                for (int hooks = 21; hooks <= 25; hooks++) {
                    PouchComponentProbe.Decoded attempt = PouchComponentProbe.decodeAfterAnchor(raw, at, false, hooks);
                    if (!attempt.complete) continue;
                    matches++; decoded = attempt; matchedCount = hooks;
                }
                if (matches == 0) continue;
                if (matches > 1) { ambiguous[bucket]++; continue; }
                ok[bucket]++;
                hookCounts[bucket][matchedCount - 21]++;
                for (int want : wanted) {
                    if (decoded.lists[1] == null) continue;
                    for (int container : decoded.lists[1]) if (container == want) {
                        hits++;
                        System.out.println("container " + want + " transmitted by " + group + ":" + file
                                + "  hooks=" + matchedCount
                                + "  invTransmitList=" + Arrays.toString(decoded.lists[1])
                                + "  varpTransmitList=" + Arrays.toString(decoded.lists[0])
                                + "  onInvTransmit=" + decoded.hooks.get(6));
                    }
                }
            }
        }
        System.out.println();
        System.out.println("=== calibration: components whose post-anchor block lands exactly on EOF ===");
        for (int bucket = 0; bucket < seen.length; bucket++) {
            if (seen[bucket] == 0) continue;
            String name = bucket == 15 ? "format -1 (255)" : "format " + bucket;
            System.out.printf("%-16s seen=%-7d unique=%-7d ambiguous=%-6d noAnchor=%-6d %.2f%%  hookSlots=%s%n",
                    name, seen[bucket], ok[bucket], ambiguous[bucket], noAnchor[bucket],
                    100.0 * ok[bucket] / seen[bucket], Arrays.toString(hookCounts[bucket]));
        }
        System.out.println("components=" + total + " hits=" + hits);
    }
}

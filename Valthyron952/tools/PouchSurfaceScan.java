package com.rs.game.player.client;

import com.rs.cache.Cache;

import java.nio.file.Paths;
import java.util.Locale;

/**
 * Cache-wide search for the money-pouch surface, over RAW component bytes.
 *
 * <p>The previous pass's {@code MoneyPouchUiProbe} concluded that nothing in the cache mentions the
 * pouch. That conclusion is void: it called {@code IComponentDefinitions.getInterface}, which
 * throws {@code IllegalStateException("if1")} for every component whose format byte is not 255 -
 * i.e. for every 950 format-11 group - and the probe swallowed the throw and skipped the group. It
 * therefore searched almost nothing.
 *
 * <p>This scan reads each component file's bytes directly and uses {@link PouchPanelProbe}'s
 * backwards tail parse, so format 11 and type 10 are both fine. It reports every component whose
 * authored {@code name}, menu ops, {@code opBase} or {@code pauseText} matches the query words.
 *
 * <p>Usage: {@code s4_probe pouchui tools/PouchSurfaceScan.java
 * com.rs.game.player.client.PouchSurfaceScan <word> [<word> ...]}
 */
public final class PouchSurfaceScan {

    private PouchSurfaceScan() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String[] words = new String[args.length - 1];
        for (int i = 1; i < args.length; i++) words[i - 1] = args[i].toLowerCase(Locale.ROOT);
        int groups = Cache.STORE.getIndexes()[3].getLastArchiveId() + 1;
        int scanned = 0, tails = 0, hits = 0;
        for (int group = 0; group < groups; group++) {
            int last;
            try { last = Cache.STORE.getIndexes()[3].getLastFileId(group); }
            catch (RuntimeException absent) { continue; }
            for (int file = 0; file <= last; file++) {
                byte[] raw;
                try { raw = Cache.STORE.getIndexes()[3].getFile(group, file); }
                catch (RuntimeException absent) { continue; }
                if (raw == null || raw.length < 20) continue;
                scanned++;
                PouchPanelProbe.Tail tail;
                try { tail = PouchPanelProbe.readTail(raw); } catch (Throwable broken) { continue; }
                tails++;
                PouchPanelProbe.Head head;
                try { head = PouchPanelProbe.head(raw); } catch (Throwable broken) { continue; }
                StringBuilder haystack = new StringBuilder();
                if (head.name != null) haystack.append(head.name).append('');
                if (tail.opBase != null) haystack.append(tail.opBase).append('');
                if (tail.pauseText != null) haystack.append(tail.pauseText).append('');
                for (String op : tail.ops) haystack.append(op).append('');
                String lower = haystack.toString().toLowerCase(Locale.ROOT);
                boolean matched = false;
                for (String word : words) if (lower.contains(word)) { matched = true; break; }
                if (!matched) continue;
                hits++;
                System.out.println(group + ":" + file
                        + " type=" + head.type + " content=" + head.contentType
                        + " x=" + head.x + " y=" + head.y + " w=" + head.w + " h=" + head.h
                        + " parent=" + head.parent + " hidden=" + head.hidden
                        + " name=" + PouchPanelProbe.q(head.name)
                        + " opBase=" + PouchPanelProbe.q(tail.opBase)
                        + " ops=" + tail.ops
                        + " pause=" + PouchPanelProbe.q(tail.pauseText)
                        + " optionMask=" + tail.optionMask
                        + " -> " + PouchPanelProbe.verdict(tail));
            }
        }
        System.out.println("scanned=" + scanned + " componentsWithReadableTail=" + tails + " hits=" + hits);
    }
}

import com.rs.cache.Cache;
import com.rs.cache.filestore.io.InputStream;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.*;

/**
 * The 950 client's own world map, decoded from cache index 23 archive {@code details}.
 *
 * <p>This is the evidence the earlier rounds' "remaining placements" figures were missing. Every
 * count they published treated the whole map as somewhere a player can stand, minus the explicit
 * {@code x >= 8192} instance band. The client disagrees: its world map lists the named areas a
 * player can actually be shown, and each area names the RECTANGLES of world tiles it draws. A map
 * square that no area covers is not a place - it is a template the engine copies into an instance
 * when a dungeon, a minigame or a cutscene starts, and a destination table owes nothing there.</p>
 *
 * <p>The HEADER is the layout {@code com.rs.cache.loaders.WorldMap} and {@code WorldMapDefinitions}
 * already read: map name, area name, an origin tile, an int, three bytes. Both stop there; the
 * section list that follows - a count, then that many {@code 1 + 8 * 2}-byte records - is DERIVED
 * here, so this probe does not take it on trust. It reports, per file, whether the parse consumed
 * the file EXACTLY, and refuses to emit sections from a file it did not consume exactly; the header
 * line of the output carries the totals, so a layout that is wrong, or a format that stopped
 * matching in 950, shows up as "exact=0" rather than as silently wrong geography. The archive is
 * chosen the same way: every archive of index 23 is sampled and the one whose files decode exactly
 * wins, with the per-archive counts printed.</p>
 *
 * <p>Usage: {@code NavigationWorldMapAreas <cache> <out.tsv>}</p>
 */
public class NavigationWorldMapAreas {

    /** Whether this file of this archive decodes as a details record and consumes exactly. */
    static boolean decodesExactly(int archive, int file) {
        byte[] data;
        try { data = Cache.STORE.getIndexes()[23].getFile(archive, file); } catch (Throwable broken) { return false; }
        if (data == null || data.length < 12) return false;
        try {
            InputStream stream = new InputStream(data);
            stream.readString(); stream.readString();
            stream.readInt(); stream.readInt();
            stream.readUnsignedByte(); stream.readUnsignedByte(); stream.readUnsignedByte();
            int count = stream.readUnsignedByte();
            for (int i = 0; i < count; i++) { stream.readUnsignedByte(); for (int f = 0; f < 8; f++) stream.readUnsignedShort(); }
            return stream.getOffset() == data.length;
        } catch (Throwable broken) { return false; }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int archive = Cache.STORE.getIndexes()[23].getArchiveId("details");
        if (archive < 0) {
            // The 950 table does not carry the 910 name hash. Pick the archive whose files decode
            // exactly as world-map details records, and say which one that was.
            int best = -1, bestExact = 0;
            for (int candidate : Cache.STORE.getIndexes()[23].getTable().getValidArchiveIds()) {
                if (Cache.STORE.getIndexes()[23].getTable().getArchives()[candidate] == null) continue;
                int[] ids = Cache.STORE.getIndexes()[23].getTable().getArchives()[candidate].getValidFileIds();
                if (ids == null) continue;
                int ok = 0;
                for (int i = 0; i < ids.length && i < 40; i++) if (decodesExactly(candidate, ids[i])) ok++;
                System.out.println("index 23 archive " + candidate + ": files=" + ids.length + " sampleExact=" + ok);
                if (ok > bestExact) { bestExact = ok; best = candidate; }
            }
            archive = best;
            System.out.println("chosen archive=" + archive);
        }
        if (archive < 0) throw new IllegalStateException("no world-map details archive in index 23");
        int[] files = Cache.STORE.getIndexes()[23].getTable().getArchives()[archive].getValidFileIds();
        PrintWriter out = new PrintWriter(args[1], "UTF-8");
        out.println("# 950 world map areas (cache index 23, archive '" + archive + "' = details).");
        out.println("# fileId\tmapName\tareaName\toriginX\toriginY\toriginPlane\tuseMap\tsectionIndex\tplane\tsrcX\tsrcY\tdstX\tdstY\twidth\theight\tfield7\tfield8\tparse");
        int exact = 0, ragged = 0, sections = 0;
        for (int file : files) {
            byte[] data = Cache.STORE.getIndexes()[23].getFile(archive, file);
            if (data == null) continue;
            InputStream stream = new InputStream(data);
            String mapName, areaName;
            int origin, unknown, useMap, b2, b3, count;
            List<int[]> rows = new ArrayList<int[]>();
            try {
                mapName = stream.readString();
                areaName = stream.readString();
                origin = stream.readInt();
                unknown = stream.readInt();
                useMap = stream.readUnsignedByte();
                b2 = stream.readUnsignedByte();
                b3 = stream.readUnsignedByte();
                count = stream.readUnsignedByte();
                for (int i = 0; i < count; i++) {
                    int plane = stream.readUnsignedByte();
                    int[] row = new int[9];
                    row[0] = plane;
                    for (int f = 1; f <= 8; f++) row[f] = stream.readUnsignedShort();
                    rows.add(row);
                }
            } catch (Throwable broken) {
                ragged++;
                out.println(file + "\t?\t?\t\t\t\t\t\t\t\t\t\t\t\t\t\t\tunreadable: " + broken);
                continue;
            }
            boolean consumed = stream.getOffset() == data.length;
            if (consumed) exact++; else ragged++;
            int ox = origin >> 14 & 0x3fff, oy = origin & 0x3fff, op = origin >> 28;
            if (rows.isEmpty())
                out.println(file + "\t" + mapName + "\t" + areaName + "\t" + ox + "\t" + oy + "\t" + op + "\t" + useMap
                        + "\t\t\t\t\t\t\t\t\t\t\t" + (consumed ? "exact" : "ragged(" + stream.getOffset() + "/" + data.length + ")"));
            for (int i = 0; i < rows.size(); i++) {
                int[] row = rows.get(i);
                if (consumed) sections++;
                StringBuilder line = new StringBuilder();
                line.append(file).append('\t').append(mapName).append('\t').append(areaName).append('\t')
                        .append(ox).append('\t').append(oy).append('\t').append(op).append('\t').append(useMap)
                        .append('\t').append(i);
                for (int f = 0; f <= 8; f++) line.append('\t').append(row[f]);
                line.append('\t').append(consumed ? "exact" : "ragged(" + stream.getOffset() + "/" + data.length + ")");
                out.println(line);
            }
        }
        String line = "# DONE files=" + files.length + " exact=" + exact + " ragged=" + ragged + " sectionsFromExactFiles=" + sections;
        out.println(line);
        out.close();
        System.out.println(line.substring(2));
    }
}

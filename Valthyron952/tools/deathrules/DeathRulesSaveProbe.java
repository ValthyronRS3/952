package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.List;

/**
 * Stream r6-deathrules: the live character's save copy (temp/top50/r6/player-save-copy-2026-09-22-1147.950,
 * copied into a disposable directory - players/ is never touched) still loads with codec 4: its escrow field
 * (feature tag 2, written as codec 3 by the deployed build) decodes to the same rows, re-encodes as codec 4 and
 * decodes back unchanged, and the whole profile re-encodes through Native950SaveStore. Read-only.
 * Usage: DeathRulesSaveProbe &lt;950-flat-cache&gt; [save-copy]
 */
public final class DeathRulesSaveProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String save = args.length > 1 ? args[1] : "C:\\Users\\developer\\Desktop\\950RevTest\\temp\\top50\\r6\\player-save-copy-2026-09-22-1147.950";
        Path dir = Files.createTempDirectory("r6deathrules");
        byte[] hash = MessageDigest.getInstance("SHA-256").digest("x".getBytes("US-ASCII"));
        StringBuilder name = new StringBuilder();
        for (byte b : hash) name.append(Character.forDigit((b >>> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
        Files.copy(Paths.get(save), dir.resolve(name + ".950"));
        Native950SaveStore store = new Native950SaveStore(dir);
        Native950Save loaded = store.load("x");
        byte[] escrow = loaded.skillProgress().features().get(Native950DeathLedger.TAG);
        System.out.println("save copy loaded: escrow field " + (escrow == null ? "absent" : escrow.length + " bytes, codec " + (escrow[0] & 255)));
        if (escrow == null) return;
        Native950DeathLedger.State state = Native950DeathLedger.decode(escrow);
        List<Native950DeathLedger.Row> rows = state.rows;
        System.out.println("decoded " + rows.size() + " rows (warned=" + state.warned + "): " + Native950DeathRules.logRows(rows));
        byte[] four = Native950DeathLedger.encode(state);
        Native950DeathLedger.State again = Native950DeathLedger.decode(four);
        System.out.println("re-encoded as codec " + (four[0] & 255) + " (" + four.length + " bytes); decodes back equal: "
                + (again.rows.equals(rows) && again.warned == state.warned));
        store.save(loaded);
        Native950Save reloaded = store.load("x");
        byte[] after = reloaded.skillProgress().features().get(Native950DeathLedger.TAG);
        System.out.println("whole profile saved and reloaded through Native950SaveStore; escrow rows equal: "
                + Native950DeathLedger.decode(after).rows.equals(rows));
    }
}

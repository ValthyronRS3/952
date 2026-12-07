package com.rs.game.player.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BOSSES foundation (C0 skeleton, "module rows only"; world-seam fills): placement takeover (FOUNDATION 2.17,
 * DECISIONS #8). A standing identity is SUPPRESSed (the generic populator skips the row - legacy rows via H22, table
 * rows via H24 - and the Slayer placement index skips it too, H43; the owning module places its own NPC) or ADOPTed
 * (the row is placed normally and handed to {@code module.adopt(npc)}).
 *
 * <p>C0 behaviour: {@link #row} answers only the {@code standing()} rows of LANDED modules (table modules and test
 * modules), indexed by the exact (npc id, x, y, plane); the world-seam stream adds {@code R/bosses/standing-950.tsv}
 * (owned by {@code sys:standing}) without changing a signature. Duplicate rows (two modules naming one tile for one
 * id) are reported through {@link #problems()} and the first row in table order wins.
 */
final class Native950BossStanding {
    enum Action { SUPPRESS, ADOPT }

    static final class Row {
        final int npcId, x, y, plane;
        final Action action;
        final String owner, reason;
        Row(int npcId, int x, int y, int plane, Action action, String owner, String reason) {
            if (npcId < 0 || x < 0 || y < 0 || plane < 0 || plane > 3) throw new IllegalArgumentException("Invalid standing row " + npcId + " @" + x + "," + y + "," + plane);
            if (action == null) throw new IllegalArgumentException("A standing row needs an action");
            if (owner == null || owner.isEmpty()) throw new IllegalArgumentException("A standing row needs its owner key");
            if (reason == null || reason.trim().isEmpty()) throw new IllegalArgumentException("A standing row needs a reason");
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane; this.action = action; this.owner = owner; this.reason = reason;
        }
        @Override public String toString() { return action + " " + npcId + " @" + x + "," + y + "," + plane + " by " + owner + " (" + reason + ")"; }
    }

    /** The owner key of the foundation's standing table (world-seam). */
    static final String SYSTEM_OWNER = "sys:standing";

    private static volatile Index index;

    private Native950BossStanding() { }

    /** The row for exactly this (id, tile), or null. */
    static Row row(int npcId, int x, int y, int plane) {
        Index current = index();
        return current.rows.isEmpty() ? null : current.rows.get(key(npcId, x, y, plane));
    }

    /** Every indexed row (tests, audits). */
    static List<Row> rows() { return index().ordered; }

    /** Problems found while indexing (duplicates, rows naming another owner, standing() throwing). */
    static List<String> problems() { return index().problems; }

    /** The current index; rebuilt when the registry generation moves. */
    static Index index() {
        int generation = Native950BossRegistry.generation();
        Index current = index;
        if (current != null && current.generation == generation) return current;
        current = new Index(generation);
        index = current;
        return current;
    }

    static long key(int npcId, int x, int y, int plane) {
        return ((long) (npcId & 0x3FFFF) << 34) | ((long) (x & 0x7FFF) << 19) | ((long) (y & 0x7FFF) << 4) | (plane & 3);
    }

    static final class Index {
        final int generation;
        final Map<Long, Row> rows = new HashMap<Long, Row>();
        final List<Row> ordered;
        final List<String> problems;
        Index(int generation) {
            this.generation = generation;
            List<Row> all = new ArrayList<Row>();
            List<String> found = new ArrayList<String>();
            for (Native950BossModule m : Native950BossRegistry.modules()) {
                List<Row> own;
                try { own = m.standing(); }
                catch (Throwable t) {
                    if (!(t instanceof RuntimeException || t instanceof LinkageError || t instanceof AssertionError || t instanceof StackOverflowError)) throw t;
                    Native950BossHooks.failed(m, "standing", t);
                    found.add(m.key() + ".standing() threw " + t);
                    continue;
                }
                if (own == null) continue;
                for (Row r : own) {
                    if (r == null) { found.add(m.key() + ".standing() lists a null row"); continue; }
                    if (!m.key().equals(r.owner)) { found.add(m.key() + ".standing() lists a row owned by " + r.owner + ": " + r); continue; }
                    Row previous = rows.get(key(r.npcId, r.x, r.y, r.plane));
                    if (previous != null) { found.add("duplicate standing row " + r + " (already " + previous + ")"); continue; }
                    rows.put(key(r.npcId, r.x, r.y, r.plane), r);
                    all.add(r);
                }
            }
            ordered = Collections.unmodifiableList(all);
            problems = Collections.unmodifiableList(found);
        }
    }
}

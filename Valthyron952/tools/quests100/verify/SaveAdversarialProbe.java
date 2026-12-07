package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Adversarial persistence scenarios for q/foundation, driven through the real Native950SaveStore on disk (branch only). */
public final class SaveAdversarialProbe {
    static int checks, failures;
    static void check(boolean ok, String what) { checks++; if (!ok) failures++; System.out.println((ok ? "ok   " : "FAIL ") + what); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Path root = Paths.get(args[1]);
        Native950World.getInstance().execute(() -> { run(root); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println((failures == 0 ? "ALL OK " : "FAILURES " + failures + " of ") + checks + " checks");
        System.exit(0);
    }

    static Native950Save capture(Player p) {
        Native950Save base = Native950Skilling.containers(p).saveSnapshot(p.getUsername(), p.getX(), p.getY(), p.getPlane());
        return Native950PlayerBinder.capture(p, base, 1234);
    }
    static Native950QuestTestFixture restore(Native950Save loaded, String name) throws Exception {
        Native950QuestTestFixture next = new Native950QuestTestFixture(name, new WorldTile(loaded.x(), loaded.y(), loaded.plane()));
        Native950Skilling.containers(next.player).restore(loaded); Native950PlayerBinder.restore(next.player, loaded);
        return next;
    }
    static int version(byte[] b) { return ((b[0] & 255) << 24) | ((b[1] & 255) << 16) | ((b[2] & 255) << 8) | (b[3] & 255); }

    static void run(Path root) throws Exception {
        Files.createDirectories(root);
        // ---- A: layout 7 through the real store (70 rows, one DELIVERED flag word, sub-state, an unknown tag) ----
        Path dirA = root.resolve("a"); Files.createDirectories(dirA);
        Native950SaveStore store = new Native950SaveStore(dirA);
        Native950QuestTestFixture f = new Native950QuestTestFixture("adv_wide", new WorldTile(3222, 3218, 0));
        int[] expected; byte[] aux7, aux9; byte[] unknown = {9, 9, 9};
        try {
            Player p = f.player;
            for (int k = 1; k <= 70; k++) Native950QuestProgress.set(p, 1000 + k, k, k == 35 ? (Native950QuestRewards.DELIVERED | 5) : k & 255);
            check(Native950QuestAux.set(p, 1007, new byte[]{1, 2, 3}), "aux set 1007");
            byte[] big = new byte[Native950QuestAux.MAX_VALUE_BYTES]; Arrays.fill(big, (byte) 0x7f);
            check(Native950QuestAux.set(p, 1009, big), "aux set 1009 (64 bytes)");
            Native950FeatureState.put(p, 40000, unknown);
            expected = Native950QuestProgress.snapshot(p); aux7 = Native950QuestAux.get(p, 1007); aux9 = Native950QuestAux.get(p, 1009);
            Native950Save saved = capture(p);
            check(version(saved.skillProgress().encode()) == 7, "70 rows select skill-progress layout 7");
            store.save(saved);
        } finally { f.close(); }
        Native950Save loaded = store.load("adv_wide");
        check(loaded != null && Arrays.equals(expected, loaded.skillProgress().quests()), "layout 7: the store reloads all 70 rows (DELIVERED word included)");
        Native950QuestTestFixture g = restore(loaded, "adv_wide");
        try {
            Player p = g.player;
            check(Arrays.equals(expected, Native950QuestProgress.snapshot(p)), "layout 7: PlayerBinder.restore puts every row back");
            check(Native950QuestProgress.flags(p, 1035) == (Native950QuestRewards.DELIVERED | 5), "layout 7: the DELIVERED word survives");
            check(Arrays.equals(aux7, Native950QuestAux.get(p, 1007)) && Arrays.equals(aux9, Native950QuestAux.get(p, 1009)), "layout 7: quest sub-state survives the store");
            check(Arrays.equals(unknown, Native950FeatureState.stored(p).get(40000)), "layout 7: an unknown feature tag survives the store");
            // second checkpoint over the existing v7 file (protective load) and reload
            Native950Save again = capture(p);
            store.save(again);
            Native950Save reloaded = store.load("adv_wide");
            check(Arrays.equals(Native950SaveStore.encode(again), Native950SaveStore.encode(reloaded)), "layout 7: a second checkpoint over the v7 file reloads byte-identically");
            byte[] file = Native950SaveStore.encode(reloaded);
            Method decode = Native950SaveStore.class.getDeclaredMethod("decode", byte[].class, String.class); decode.setAccessible(true);
            check(Arrays.equals(file, Native950SaveStore.encode((Native950Save) decode.invoke(null, file, reloaded.username()))), "layout 7 profile is canonical (paired-save guard)");
            // ---- death reset, then checkpoint ----
            Native950QuestProgress.set(p, 1071, 3, 1 << 20);
            Native950Containers held = Native950Skilling.containers(p); // the session holds its own reference (Native950Session 455)
            p.reset();
            check(Native950QuestProgress.flags(p, 1071) == (1 << 20) && Arrays.equals(aux7, Native950QuestAux.get(p, 1007)), "Player.reset(true) keeps rows and sub-state");
            store.save(Native950PlayerBinder.capture(p, held.saveSnapshot(p.getUsername(), p.getX(), p.getY(), p.getPlane()), 1234));
            Native950Save afterDeath = store.load("adv_wide");
            int[] rows = afterDeath.skillProgress().quests();
            check(rows.length / 3 == 71, "death reset then checkpoint: 71 rows saved (" + rows.length / 3 + ")");
        } finally { g.close(); }

        // ---- B: a single completed QuestBase row (stage, DELIVERED) already forces layout 7 ----
        Native950QuestTestFixture h = new Native950QuestTestFixture("adv_one", new WorldTile(3222, 3218, 0));
        try {
            Native950QuestProgress.set(h.player, 1, 2, Native950QuestRewards.DELIVERED);
            byte[] prog = capture(h.player).skillProgress().encode();
            System.out.println("INFO one completed QuestBase row (flags=DELIVERED) -> skill-progress layout " + version(prog));
            Path dirB = root.resolve("b"); Files.createDirectories(dirB);
            new Native950SaveStore(dirB).save(capture(h.player));
            // narrow with sub-state only (for the master rollback read)
            Native950QuestProgress.set(h.player, 1, 2, 7);
            Native950QuestAux.set(h.player, 1, new byte[]{4, 5, 6});
            Path dirC = root.resolve("c"); Files.createDirectories(dirC);
            Native950Save narrow = capture(h.player);
            System.out.println("INFO narrow row + sub-state -> skill-progress layout " + version(narrow.skillProgress().encode()));
            new Native950SaveStore(dirC).save(narrow);
        } finally { h.close(); }

        // ---- D: a tag-34 field of another version (a newer writer) is dropped on load and lost on the next save ----
        Native950FeatureState newer = Native950FeatureState.EMPTY.with(Native950QuestAux.TAG, new byte[]{2, 0, 1, 0, 5, 1, 7}).with(40001, new byte[]{2, 0, 1});
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        newer.encode(new java.io.DataOutputStream(bytes));
        Method saved = Native950FeatureState.class.getDeclaredMethod("decodeSaved", DataInputStream.class); saved.setAccessible(true);
        Native950FeatureState back = (Native950FeatureState) saved.invoke(null, new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        System.out.println("INFO tag 34 version 2 after load: " + Arrays.toString(back.get(Native950QuestAux.TAG)) + "; unknown tag 40001 after load: " + Arrays.toString(back.get(40001)));

        // ---- E: sub-state capacity with 64-byte values ----
        Native950QuestTestFixture e = new Native950QuestTestFixture("adv_cap", new WorldTile(3222, 3218, 0));
        try {
            int n = 0; byte[] v = new byte[Native950QuestAux.MAX_VALUE_BYTES];
            while (n < 600 && Native950QuestAux.set(e.player, n + 1, v)) n++;
            System.out.println("INFO quest sub-state holds " + n + " quests at 64 bytes each");
        } finally { e.close(); }
    }
}

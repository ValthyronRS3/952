package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.*;
import java.util.*;

/**
 * BIG8 Archaeology saved state, feature tags 80-84 (the archaeology range of the BIG8 brief).
 *
 * <ul>
 * <li>80 PROGRESS: qualification rank, lifetime counters (artefacts excavated / restored, research minutes),
 *     Archaeology Guild Shop unlock tiers, tetracompass piece order, fixate uses.</li>
 * <li>81 COLLECTIONS: per collection (wiki collection id) the mask of artefacts handed in and the completion count.</li>
 * <li>82 SOIL: soil box contents and the four consumable buff timers (remaining milliseconds).</li>
 * <li>83 RELICS: unlocked relic powers, harnessed loadouts and the active loadout.</li>
 * <li>84 FIELD: research expedition in flight and the powered tetracompass dig target.</li>
 * </ul>
 *
 * <p>Every mutation writes straight through to {@link Native950FeatureState}, so the character checkpoint and
 * the death seam ({@code snapshotAcrossReset}) carry it with no hook in the shared save code. Every read decodes
 * the bytes again (they are small); a malformed or unknown-version field decodes to the defaults, so an old save
 * without these tags starts unqualified. Legacy saved ranks remain readable.</p>
 */
public final class Native950ArchaeologyState {
    /** BIG8P2: puzzle-mystery step slots in Progress ext 2 (table-92 indices 0-51, room to grow). */
    public static final int MYSTERY_STEPS = 64;
    public static final int TAG_PROGRESS = 80, TAG_COLLECTIONS = 81, TAG_SOIL = 82, TAG_RELICS = 83, TAG_FIELD = 84;
    static final int VERSION = 1;
    /** Qualification ranks (wiki Qualifications). Intern is the Archaeology-tutorial rank. */
    public static final int UNQUALIFIED = 0, INTERN = 1, ASSISTANT = 2, ASSOCIATE = 3, PROFESSOR = 4, GUILDMASTER = 5;
    public static final int BUFF_MANUAL = 0, BUFF_MONOCLE = 1, BUFF_TARPAULIN = 2, BUFF_TEA = 3, BUFFS = 4;

    private Native950ArchaeologyState() { }

    // ------------------------------------------------------------------ model
    public static final class Progress {
        public int qualification = UNQUALIFIED;
        public int excavated, restored, researchMinutes;
        /** Shop unlock tiers: soil box 0-3 (50/100/250/500), material storage 0-3 (30/35/40/45),
         * mattock precision 0-4 (+2 each), workbench 0-3, relic loadouts bought 0-1, auto-screener blueprint 0-1. */
        public int soilTier, storageTier, mattockTier, workbenchTier, extraLoadout, autoScreener;
        public int tetraNext, fixateUses, fixateDay, researchEarly;
        /** BIG8P2 (appended block, ext 1): research discovered (studied) / completed bits by table-90 index 0-127,
         * unlocked researchers (bit = table-91 id), the research team (researcher ids), Fixate token charges and
         * the fixated artefact, and flag bits (FLAG_*). */
        public long discovered0, discovered1, done0, done1;
        public int researchers, fixateCharges, fixateArtefact = -1, flags;
        public int[] team = new int[0];
        /** BIG8P2 (appended block, ext 2): mysteries - lore pages found (table-81 bits 0-191), Daemonheim memory objects
         * found / handed to Skaldrun (table-7938 bits), mysteries solved (table-92 index bits), each puzzle mystery's step
         * (the value its client varbit holds, by table-92 index) and mystery flag bits. */
        public long lore0, lore1, lore2, mysteries, mysteryFlags;
        public int memoryFound, memoryGiven;
        public byte[] steps = new byte[MYSTERY_STEPS];
        public boolean lore(int bit) { return bit >= 0 && bit < 192 && ((bit < 64 ? lore0 >>> bit : bit < 128 ? lore1 >>> (bit - 64) : lore2 >>> (bit - 128)) & 1) != 0; }
        public void findLore(int bit) { if (bit >= 0 && bit < 64) lore0 |= 1L << bit; else if (bit >= 64 && bit < 128) lore1 |= 1L << (bit - 64); else if (bit >= 128 && bit < 192) lore2 |= 1L << (bit - 128); }
        public boolean solved(int index) { return index >= 0 && index < 64 && (mysteries >>> index & 1) != 0; }
        public int step(int index) { return index >= 0 && index < MYSTERY_STEPS ? steps[index] & 255 : 0; }
        public boolean discovered(int i) { return i >= 0 && i < 128 && ((i < 64 ? discovered0 >>> i : discovered1 >>> (i - 64)) & 1) != 0; }
        public boolean done(int i) { return i >= 0 && i < 128 && ((i < 64 ? done0 >>> i : done1 >>> (i - 64)) & 1) != 0; }
        public void discover(int i) { if (i >= 0 && i < 64) discovered0 |= 1L << i; else if (i >= 64 && i < 128) discovered1 |= 1L << (i - 64); }
        public void complete(int i) { if (i >= 0 && i < 64) done0 |= 1L << i; else if (i >= 64 && i < 128) done1 |= 1L << (i - 64); }
        Progress copy() { Progress c = new Progress(); c.qualification = qualification; c.excavated = excavated; c.restored = restored;
            c.researchMinutes = researchMinutes; c.soilTier = soilTier; c.storageTier = storageTier; c.mattockTier = mattockTier;
            c.workbenchTier = workbenchTier; c.extraLoadout = extraLoadout; c.autoScreener = autoScreener; c.tetraNext = tetraNext;
            c.fixateUses = fixateUses; c.fixateDay = fixateDay; c.researchEarly = researchEarly;
            c.discovered0 = discovered0; c.discovered1 = discovered1; c.done0 = done0; c.done1 = done1; c.researchers = researchers;
            c.fixateCharges = fixateCharges; c.fixateArtefact = fixateArtefact; c.flags = flags; c.team = team == null ? new int[0] : team.clone();
            c.lore0 = lore0; c.lore1 = lore1; c.lore2 = lore2; c.mysteries = mysteries; c.mysteryFlags = mysteryFlags; c.memoryFound = memoryFound;
            c.memoryGiven = memoryGiven; c.steps = steps == null ? new byte[MYSTERY_STEPS] : java.util.Arrays.copyOf(steps, MYSTERY_STEPS); return c; }
    }
    public static final class CollectionRow { public int mask, completions; }
    public static final class Soil {
        public final TreeMap<Integer, Integer> box = new TreeMap<>();
        public final long[] buffMs = new long[BUFFS];
    }
    public static final class Relics {
        public long unlocked;
        /** loadouts[i][slot] = relic index or -1. */
        public int[][] loadouts = {{-1, -1, -1}, {-1, -1, -1}, {-1, -1, -1}, {-1, -1, -1}};
        public int active;
    }
    public static final class Field {
        public int researchSite = -1, researchHours, researchTeam;
        public long researchEnd;
        public int tetraX = -1, tetraY = -1, tetraPlane;
        /** Damaged artefacts stored in the archaeologist's workbench (wiki Archaeologist's workbench#Storage). */
        public final TreeMap<Integer, Integer> bench = new TreeMap<>();
        /** BIG8P2 (appended, ext 1): the table-90 index of the research in flight (-1 none), the team sent (researcher
         * id bits) and the undiscounted minutes it counts toward The Researcher. */
        public int researchIndex = -1, researchTeamMask, researchBaseMinutes;
    }

    // ------------------------------------------------------------- progress
    public static Progress progress(Player p) {
        Progress s = new Progress();
        byte[] raw = raw(p, TAG_PROGRESS);
        if (raw == null) return s;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            if (in.readUnsignedByte() != VERSION) return new Progress();
            s.qualification = bound(in.readUnsignedByte(), UNQUALIFIED, GUILDMASTER, UNQUALIFIED);
            s.excavated = nonNegative(in.readInt()); s.restored = nonNegative(in.readInt()); s.researchMinutes = nonNegative(in.readInt());
            s.soilTier = bound(in.readUnsignedByte(), 0, 3, 0); s.storageTier = bound(in.readUnsignedByte(), 0, 3, 0);
            s.mattockTier = bound(in.readUnsignedByte(), 0, 4, 0); s.workbenchTier = bound(in.readUnsignedByte(), 0, 3, 0);
            s.extraLoadout = bound(in.readUnsignedByte(), 0, 1, 0); s.autoScreener = bound(in.readUnsignedByte(), 0, 1, 0);
            s.tetraNext = in.readUnsignedByte() & 3; s.fixateUses = bound(in.readUnsignedByte(), 0, 3, 0); s.fixateDay = nonNegative(in.readInt());
            s.researchEarly = in.available() > 0 ? in.readUnsignedByte() : 0;
            if (in.available() >= 1 && in.readUnsignedByte() == 1 && in.available() >= 32 + 4 * 4 + 1) { // BIG8P2 ext 1
                s.discovered0 = in.readLong(); s.discovered1 = in.readLong(); s.done0 = in.readLong(); s.done1 = in.readLong();
                s.researchers = in.readInt(); s.fixateCharges = bound(in.readInt(), 0, 50, 0); s.fixateArtefact = in.readInt(); s.flags = in.readInt();
                int n = Math.min(5, in.readUnsignedByte()); s.team = new int[n];
                for (int i = 0; i < n; i++) s.team[i] = in.readUnsignedByte();
                if (in.available() >= 1 + 5 * 8 + 8 + MYSTERY_STEPS && in.readUnsignedByte() == 2) { // BIG8P2 ext 2: mysteries
                    s.lore0 = in.readLong(); s.lore1 = in.readLong(); s.lore2 = in.readLong(); s.mysteries = in.readLong(); s.mysteryFlags = in.readLong();
                    s.memoryFound = in.readInt(); s.memoryGiven = in.readInt(); in.readFully(s.steps);
                }
            }
            for (int i = 0; i < 3; i++) if ((s.researchEarly & (1 << i)) != 0) s.complete(38 + i); // pass-1 monolith bits
            return s;
        } catch (IOException | RuntimeException corrupt) { return new Progress(); }
    }
    public static void store(Player p, Progress s) { Native950FeatureState.put(p, TAG_PROGRESS, encodeProgress(s)); }
    static byte[] encodeProgress(Progress s) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION); out.writeByte(s.qualification); out.writeInt(s.excavated); out.writeInt(s.restored); out.writeInt(s.researchMinutes);
            out.writeByte(s.soilTier); out.writeByte(s.storageTier); out.writeByte(s.mattockTier); out.writeByte(s.workbenchTier);
            out.writeByte(s.extraLoadout); out.writeByte(s.autoScreener); out.writeByte(s.tetraNext & 3); out.writeByte(s.fixateUses);
            out.writeInt(s.fixateDay); out.writeByte(s.researchEarly & 255);
            out.writeByte(1); // BIG8P2 ext 1
            out.writeLong(s.discovered0); out.writeLong(s.discovered1); out.writeLong(s.done0); out.writeLong(s.done1);
            out.writeInt(s.researchers); out.writeInt(s.fixateCharges); out.writeInt(s.fixateArtefact); out.writeInt(s.flags);
            int n = s.team == null ? 0 : Math.min(5, s.team.length); out.writeByte(n);
            for (int i = 0; i < n; i++) out.writeByte(s.team[i] & 255);
            out.writeByte(2); // BIG8P2 ext 2: mysteries
            out.writeLong(s.lore0); out.writeLong(s.lore1); out.writeLong(s.lore2); out.writeLong(s.mysteries); out.writeLong(s.mysteryFlags);
            out.writeInt(s.memoryFound); out.writeInt(s.memoryGiven);
            out.write(s.steps == null ? new byte[MYSTERY_STEPS] : java.util.Arrays.copyOf(s.steps, MYSTERY_STEPS));
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        return bytes.toByteArray();
    }

    /** The Discoverer / The Restorer achievement counters (qualification requirements). */
    public static void countExcavated(Player p) { Progress s = progress(p); s.excavated = s.excavated == Integer.MAX_VALUE ? s.excavated : s.excavated + 1; store(p, s); }
    public static void countRestored(Player p) { Progress s = progress(p); s.restored = s.restored == Integer.MAX_VALUE ? s.restored : s.restored + 1; store(p, s); }

    // ---------------------------------------------------------- collections
    public static Map<Integer, CollectionRow> collections(Player p) {
        Map<Integer, CollectionRow> out = new TreeMap<>();
        byte[] raw = raw(p, TAG_COLLECTIONS);
        if (raw == null) return out;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            if (in.readUnsignedByte() != VERSION) return new TreeMap<>();
            int n = in.readUnsignedShort();
            if (n > 512) return new TreeMap<>();
            for (int i = 0; i < n; i++) {
                int id = in.readUnsignedShort(); CollectionRow r = new CollectionRow();
                r.mask = in.readUnsignedShort(); r.completions = in.readUnsignedShort();
                if (id > 0) out.put(id, r);
            }
            return out;
        } catch (IOException | RuntimeException corrupt) { return new TreeMap<>(); }
    }
    public static void storeCollections(Player p, Map<Integer, CollectionRow> rows) {
        List<Map.Entry<Integer, CollectionRow>> kept = new ArrayList<>();
        for (Map.Entry<Integer, CollectionRow> e : rows.entrySet())
            if (e.getValue().mask != 0 || e.getValue().completions != 0) kept.add(e);
        if (kept.isEmpty()) { Native950FeatureState.put(p, TAG_COLLECTIONS, null); return; }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION); out.writeShort(kept.size());
            for (Map.Entry<Integer, CollectionRow> e : kept) {
                out.writeShort(e.getKey()); out.writeShort(e.getValue().mask & 0xffff); out.writeShort(Math.min(65535, e.getValue().completions));
            }
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        Native950FeatureState.put(p, TAG_COLLECTIONS, bytes.toByteArray());
    }

    // -------------------------------------------------------- soil and buffs
    private static final Object BUFF_SEEN = new Object();
    public static Soil soil(Player p) {
        Soil s = new Soil();
        byte[] raw = raw(p, TAG_SOIL);
        if (raw != null) {
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
                if (in.readUnsignedByte() == VERSION) {
                    int n = in.readUnsignedByte();
                    for (int i = 0; i < n && i < 32; i++) { int id = in.readUnsignedShort(), amount = in.readUnsignedShort(); if (id > 0 && amount > 0) s.box.put(id, amount); }
                    int b = in.readUnsignedByte();
                    for (int i = 0; i < b; i++) { int kind = in.readUnsignedByte(); long ms = in.readInt() & 0xffffffffL; if (kind < BUFFS) s.buffMs[kind] = Math.min(ms, 3_600_000L); }
                }
            } catch (IOException | RuntimeException corrupt) { s = new Soil(); }
        }
        // Buff timers run while the player is online: charge the time since this session last looked.
        Object seen = p == null ? null : p.getTemporaryAttributtes().get(BUFF_SEEN);
        long now = System.currentTimeMillis();
        if (seen instanceof Long) {
            long elapsed = Math.max(0, now - (Long) seen);
            for (int i = 0; i < BUFFS; i++) s.buffMs[i] = Math.max(0, s.buffMs[i] - elapsed);
        }
        if (p != null) p.getTemporaryAttributtes().put(BUFF_SEEN, now);
        return s;
    }
    public static void storeSoil(Player p, Soil s) {
        boolean empty = s.box.isEmpty();
        for (long ms : s.buffMs) empty &= ms <= 0;
        if (empty) { Native950FeatureState.put(p, TAG_SOIL, null); return; }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION); out.writeByte(s.box.size());
            for (Map.Entry<Integer, Integer> e : s.box.entrySet()) { out.writeShort(e.getKey()); out.writeShort(Math.min(65535, e.getValue())); }
            out.writeByte(BUFFS);
            for (int i = 0; i < BUFFS; i++) { out.writeByte(i); out.writeInt((int) Math.max(0, Math.min(3_600_000L, s.buffMs[i]))); }
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        Native950FeatureState.put(p, TAG_SOIL, bytes.toByteArray());
    }

    // ---------------------------------------------------------------- relics
    public static Relics relics(Player p) {
        Relics r = new Relics();
        byte[] raw = raw(p, TAG_RELICS);
        if (raw == null) return r;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            if (in.readUnsignedByte() != VERSION) return new Relics();
            r.unlocked = in.readLong();
            int n = in.readUnsignedByte();
            for (int i = 0; i < n; i++) for (int slot = 0; slot < 3; slot++) {
                int v = in.readUnsignedByte();
                if (i < r.loadouts.length) r.loadouts[i][slot] = v == 255 ? -1 : v;
            }
            r.active = bound(in.readUnsignedByte(), 0, r.loadouts.length - 1, 0);
            return r;
        } catch (IOException | RuntimeException corrupt) { return new Relics(); }
    }
    public static void storeRelics(Player p, Relics r) {
        Native950FeatureState.put(p, TAG_RELICS, encodeRelics(r));
        Native950AchievementArchaeology.relics(p);
    }
    static byte[] encodeRelics(Relics r) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION); out.writeLong(r.unlocked); out.writeByte(r.loadouts.length);
            for (int[] l : r.loadouts) for (int slot = 0; slot < 3; slot++) out.writeByte(l[slot] < 0 ? 255 : l[slot]);
            out.writeByte(r.active);
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        return bytes.toByteArray();
    }

    // ----------------------------------------------------------------- field
    public static Field field(Player p) {
        Field f = new Field();
        byte[] raw = raw(p, TAG_FIELD);
        if (raw == null) return f;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            if (in.readUnsignedByte() != VERSION) return new Field();
            f.researchSite = in.readByte(); f.researchHours = in.readUnsignedByte(); f.researchTeam = in.readUnsignedByte(); f.researchEnd = in.readLong();
            f.tetraX = in.readInt(); f.tetraY = in.readInt(); f.tetraPlane = in.readUnsignedByte();
            if (in.available() >= 2) {
                int n = in.readUnsignedShort();
                if (n > 512) return f;
                for (int i = 0; i < n; i++) { int id = in.readUnsignedShort(), amount = in.readInt(); if (id > 0 && amount > 0) f.bench.put(id, amount); }
            }
            if (in.available() >= 13 && in.readUnsignedByte() == 1) { f.researchIndex = in.readInt(); f.researchTeamMask = in.readInt(); f.researchBaseMinutes = in.readInt(); } // BIG8P2 ext 1
            if (f.researchIndex < 0 && f.researchSite >= 100 && f.researchSite <= 102) f.researchIndex = 38 + f.researchSite - 100; // pass-1 monolith special research
            return f;
        } catch (IOException | RuntimeException corrupt) { return new Field(); }
    }
    public static void storeField(Player p, Field f) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION); out.writeByte(f.researchSite); out.writeByte(f.researchHours); out.writeByte(f.researchTeam); out.writeLong(f.researchEnd);
            out.writeInt(f.tetraX); out.writeInt(f.tetraY); out.writeByte(f.tetraPlane & 3);
            out.writeShort(f.bench.size());
            for (Map.Entry<Integer, Integer> e : f.bench.entrySet()) { out.writeShort(e.getKey()); out.writeInt(e.getValue()); }
            out.writeByte(1); out.writeInt(f.researchIndex); out.writeInt(f.researchTeamMask); out.writeInt(f.researchBaseMinutes); // BIG8P2 ext 1
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        Native950FeatureState.put(p, TAG_FIELD, bytes.toByteArray());
    }

    // --------------------------------------------------------------- helpers
    private static byte[] raw(Player p, int tag) { return p == null ? null : Native950FeatureState.stored(p).get(tag); }
    private static int bound(int v, int lo, int hi, int fallback) { return v < lo || v > hi ? fallback : v; }
    private static int nonNegative(int v) { return Math.max(0, v); }
}

package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

import java.io.*;
import java.util.HashSet;
import java.util.Set;

/**
 * SKILLS11P2 necromancy: the Ungael ritual site ([[Ungael ritual site]], [[Rituals]], [[Glyphs]], [[Zorgoth's ring]];
 * fetched 29 Sep 2026).
 * <ul>
 *   <li>Cache/map evidence (tools/necromancy/NecromancyUngaelProbe.java): region 23140 plane 2 holds the site - pedestal
 *       multiloc 129899 at 5787,6448 (transforms 129035-129056 / 129870-129898 / 129010 / 52845 / 52846 / 130828 / 131618 /
 *       133792 "Pedestal ..."), platform multiloc 129032 at 5794,6448 (129033 "Start ritual", 129034 "Continue ritual /
 *       Quit ritual"), and the shared ritual chest 127317 / focus storage 127318 at 5795/5797,6458 (their contents are shared
 *       between both sites - Ritual chest, Focus storage - which the existing containers already are).</li>
 *   <li>"Comparison to Um ritual site": components 20% more durable (rounded down: Glyphs table 6 (7), 12 (14), 18 (21),
 *       3 (3), 6 (7), 9 (10)); disturbances last 15% longer; 20% less experience from ritual completion and disturbances;
 *       communion rituals can't be performed (focus objects for communion rituals cannot be placed); the full site before
 *       level 90.</li>
 *   <li>Access: after Requiem for a Dragon (not native: the predicate is coded and open, the standing rule) and speaking to
 *       the Archivist while wearing Zorgoth's ring (quest content, same predicate).</li>
 *   <li>Zorgoth's ring 56770 worn while completing a ritual here may become Zorgoth's soul ring 56771 ("Zorgoth's ring
 *       captures some of the ritual's excess energy!"); "a maximum of 100 rituals ... with an increasing chance prior to the
 *       guarantee at 100". APPROX (wiki silent on the curve): the n-th ritual upgrades with chance n/100.</li>
 *   <li>Deathshead moths "will not appear at the Ungael ritual site".</li>
 * </ul>
 * Each site keeps its own drawn glyphs, light sources and focus. The ritual snapshot (existing save) holds the layout of the
 * site the player used last; feature tag 142 holds which site that is, the other site's layout and the Zorgoth counter.
 * APPROX: disturbance spot tiles are the Um layout rotated onto the Ungael pedestal (spot tiles are APPROX at Um too).
 */
public final class Native950NecromancyUngael {
    private Native950NecromancyUngael() { }

    public static final int TAG = 142;
    public static final int UM = 0, UNGAEL = 1;
    public static final int PEDESTAL_MULTI = 129899, PLATFORM_MULTI = 129032, PLATFORM_START = 129033, PLATFORM_ACTIVE = 129034;
    public static final int ZORGOTHS_RING = 56770, ZORGOTHS_SOUL_RING = 56771;
    public static final String QUEST = "Requiem for a Dragon";
    static final WorldTile UM_PEDESTAL = new WorldTile(1038, 1776, 1), UNGAEL_PEDESTAL = new WorldTile(5787, 6448, 2);
    public static final String ZORGOTH_MESSAGE = "Zorgoth's ring captures some of the ritual's excess energy!";
    /** Test seam for the Zorgoth roll: returns 0..n-1. */
    static java.util.function.IntUnaryOperator rolls = com.rs.utils.Utils::random;
    private static Set<Integer> pedestals;

    /** Every Ungael pedestal form: the multiloc and its "Pedestal ..." transforms, read from the cache. */
    static synchronized Set<Integer> pedestals() {
        if (pedestals != null) return pedestals;
        Set<Integer> out = new HashSet<Integer>();
        out.add(PEDESTAL_MULTI);
        ObjectDefinitions multi = ObjectDefinitions.getObjectDefinitions(PEDESTAL_MULTI);
        if (multi != null && multi.transforms != null)
            for (int id : multi.transforms) {
                if (id < 0) continue;
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                if (d != null && d.name != null && d.name.startsWith("Pedestal")) out.add(id);
            }
        pedestals = out;
        return out;
    }
    public static boolean isPedestal(int id) { return Native950NecromancyAssets.object(PEDESTAL_MULTI) && pedestals().contains(id); }
    public static boolean isPlatform(int id) {
        return (id == PLATFORM_MULTI || id == PLATFORM_START || id == PLATFORM_ACTIVE) && Native950NecromancyAssets.object(PLATFORM_MULTI);
    }
    public static boolean isSiteObject(int id) { return isPedestal(id) || isPlatform(id); }

    // ------------------------------------------------------------------ saved block (tag 142)

    static final class Saved {
        int site;
        int[] other; // the other site's ritual snapshot (souls/crafted/starter kit fields unused), or null = empty
        int zorgoth; // rituals completed at Ungael wearing Zorgoth's ring since the last upgrade roll reset
        byte[] encode() {
            if (site == UM && other == null && zorgoth == 0) return null;
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream out = new DataOutputStream(bytes);
                out.writeByte(1);
                out.writeByte(site);
                out.writeShort(zorgoth);
                out.writeByte(other == null ? 0 : other.length);
                if (other != null) for (int v : other) out.writeInt(v);
                return bytes.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static Saved decode(byte[] data) throws IOException {
            Saved s = new Saved();
            if (data == null) return s;
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            if (in.readUnsignedByte() != 1) throw new IOException("Unknown Ungael block version");
            s.site = in.readUnsignedByte();
            s.zorgoth = in.readUnsignedShort();
            int n = in.readUnsignedByte();
            if (s.site > UNGAEL || s.zorgoth > 100) throw new IOException("Invalid Ungael block");
            if (n != 0) {
                int[] v = new int[n];
                for (int i = 0; i < n; i++) v[i] = in.readInt();
                try { s.other = Native950Rituals.validateSnapshot(v); } catch (IllegalArgumentException bad) { throw new IOException(bad.getMessage()); }
            }
            if (in.available() != 0) throw new IOException("Trailing Ungael bytes");
            return s;
        }
    }
    public static boolean validSaved(byte[] data) { try { Saved.decode(data); return true; } catch (IOException bad) { return false; } }
    static Saved saved(Player p) {
        try { return Saved.decode(Native950FeatureState.stored(p).get(TAG)); } catch (IOException corrupt) { return new Saved(); }
    }
    static void save(Player p, Saved s) { Native950FeatureState.put(p, TAG, s.encode()); }

    public static int site(Player p) { return saved(p).site; }
    public static boolean atUngael(Player p) { return p != null && site(p) == UNGAEL; }

    /**
     * Makes {@code site} the active layout: the current layout is stored as the other site's and the other one restored.
     * Refused (false) while a ritual runs on the other site.
     */
    public static boolean enter(Player p, int site) {
        Saved s = saved(p);
        if (s.site == site) return true;
        if (Native950Rituals.channelling(p)) { p.sendMessage("Finish your ritual at the other site first."); return false; }
        int[] current = Native950Rituals.snapshot(p);
        int[] next = s.other != null ? s.other.clone() : Native950Rituals.emptySnapshot();
        next[0] = current[0]; next[1] = current[1]; next[2] = current[2]; // souls, crafted tiers, starter kit are the player's
        int[] keep = current.clone();
        keep[0] = 0; keep[1] = 0; keep[2] = 0;
        Native950Rituals.restore(p, next);
        s.other = keep;
        s.site = site;
        save(p, s);
        return true;
    }

    // ------------------------------------------------------------------ site rules

    /** Completed-ritual quest gate; open while Requiem for a Dragon is not native (standing rule). */
    public static boolean unlocked(Player p) { return Native950NecromancyTalents.questDone(p, QUEST); }
    public static String accessRefusal(Player p) {
        return unlocked(p) ? null : "You need to complete " + QUEST + " to perform rituals at the Ungael ritual site.";
    }

    /** Component durability here: 20% more, rounded down (Glyphs; Ungael ritual site). */
    public static int durability(Player p, Native950NecromancyAssets.Component c) {
        return atUngael(p) ? ungaelDurability(c.durability) : c.durability;
    }
    static int ungaelDurability(int um) { return (int) Math.floor(um * 1.2D + 1e-9); }
    public static double experienceFactor(Player p) { return atUngael(p) ? 0.8D : 1.0D; }
    public static double lifetimeFactor(Player p) { return atUngael(p) ? 1.15D : 1.0D; }
    /** "Allows use of the full ritual site before level 90 Necromancy." */
    public static int siteTier(Player p, int umTier) { return atUngael(p) ? 3 : umTier; }
    /** "Focus objects for communion rituals can no longer be placed on the pedestal at the Ungael ritual site." */
    public static String focusRefusal(Player p, Native950Rituals.Ritual r) {
        if (!atUngael(p) || r == null) return null;
        return Native950NecromancyRitualExtras.type(r) == 0 ? "Communion rituals cannot be performed at the Ungael ritual site." : null;
    }

    /** An Um-site tile moved onto the Ungael site: the offset from the Um pedestal, rotated a quarter turn. */
    public static WorldTile translate(Player p, WorldTile um) {
        if (!atUngael(p) || um == null) return um;
        int dx = um.getX() - UM_PEDESTAL.getX(), dy = um.getY() - UM_PEDESTAL.getY();
        return new WorldTile(UNGAEL_PEDESTAL.getX() - dy, UNGAEL_PEDESTAL.getY() + dx, UNGAEL_PEDESTAL.getPlane());
    }

    /** After a completed ritual here: the Zorgoth's ring roll. */
    static void afterRitual(Player p) {
        if (!atUngael(p)) return;
        Item ring = p.getEquipment().getItem(Equipment.SLOT_RING);
        if (ring == null || ring.getId() != ZORGOTHS_RING) return;
        Saved s = saved(p);
        s.zorgoth = Math.min(100, s.zorgoth + 1);
        if (s.zorgoth >= 100 || rolls.applyAsInt(100) < s.zorgoth) {
            p.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(ZORGOTHS_SOUL_RING, 1));
            p.getEquipment().refresh(Equipment.SLOT_RING);
            p.sendMessage(ZORGOTH_MESSAGE);
            Native950AchievementEvents.mark(p,3434,0);
            s.zorgoth = 0;
        }
        save(p, s);
    }
    static int zorgothCount(Player p) { return saved(p).zorgoth; }
}

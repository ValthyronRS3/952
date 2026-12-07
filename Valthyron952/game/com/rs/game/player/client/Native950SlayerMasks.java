package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * SKILLS11P2 slayer: Slayer masks and helms ([[Slayer mask]], {{Slayer mask/helm mechanics}}, fetched 29 Sep 2026).
 *
 * <p>Built (while the mask or helm is worn): kill count of its creatures (persisted, feature tag {@link #TAG}); "Until
 * helm is unlocked and mask is worn: Grants additional Slayer XP equivalent to the Slayer level required to fight them
 * ... regardless of the current assignment"; "12.5% damage and accuracy if the player is on the Slayer assignment for the
 * corresponding monster" (through {@link Native950SlayerHelmet}); at the upgrade kill count "the mask turns into its helm
 * variant, ending the additional Slayer XP and double drops effects"; "Check kills"; "force a slayer task for that
 * creature once per day or every three days ... when requesting a new task from a Slayer Master that assigns them"
 * (a master who does not assign them points elsewhere; the Slayer master cape choice goes first; the wyrm masks share
 * one cooldown); "Both masks and helms provide the same benefits as the spiny helmet, earmuffs, face mask, and nose
 * peg".</p>
 *
 * <p>Not built: the Shattered Worlds Reward Shop (Shattered Worlds is not native - masks come from {@code ;;item <id>}
 * only), the 10th-kill double drops, the daily teleports, Change look, the helm emote, Spirit of Battle resets.</p>
 */
public final class Native950SlayerMasks {
    private Native950SlayerMasks() { }

    /** SKILLS11P2 slayer save tag (slayer range 120-124; 120 = Slayer Rewards). */
    public static final int TAG = 121, VERSION = 1;
    public static final double BOOST = 1.125;

    public static final class Mask {
        public final int index, maskId, helmId, slayerLevel, killsToUpgrade, rechargeDays;
        public final int[] categories;
        public final String monster, group, name;
        Mask(int index, int maskId, int helmId, int[] categories, String monster, int slayerLevel, int killsToUpgrade,
                int rechargeDays, String group, String name) {
            this.index = index; this.maskId = maskId; this.helmId = helmId; this.categories = categories; this.monster = monster;
            this.slayerLevel = slayerLevel; this.killsToUpgrade = killsToUpgrade; this.rechargeDays = rechargeDays;
            this.group = group; this.name = name;
        }
        boolean family(int npcId) {
            Native950SlayerAssets.Monster m = Native950SlayerAssets.monster(npcId);
            if (m == null) return false;
            for (int c : categories) if (c == m.categoryId || Native950SlayerAssets.credits(c, m.categoryId) || Native950SlayerTaskCredit.credits(c, npcId)) return true;
            return false;
        }
    }

    private static final List<Mask> MASKS = load();
    public static List<Mask> masks() { return MASKS; }
    public static int bytes() { return 1 + MASKS.size() * 8; }

    private static List<Mask> load() {
        List<Mask> out = new ArrayList<>();
        try (InputStream in = Native950SlayerMasks.class.getResourceAsStream("/native950/slayer-masks-950.tsv")) {
            if (in == null) throw new IllegalStateException("slayer-masks-950.tsv missing");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split("\t");
                String[] cs = p[2].split(",");
                int[] cats = new int[cs.length];
                for (int i = 0; i < cs.length; i++) cats[i] = Integer.parseInt(cs[i].trim());
                out.add(new Mask(out.size(), Integer.parseInt(p[0]), Integer.parseInt(p[1]), cats, p[3], Integer.parseInt(p[4]),
                        Integer.parseInt(p[5]), Integer.parseInt(p[6]), p[7], p[8]));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return Collections.unmodifiableList(out);
    }
    public static Mask byItem(int itemId) {
        for (Mask m : MASKS) if (m.maskId == itemId || m.helmId == itemId) return m;
        return null;
    }
    /** The worn mask or helm (hat slot), or null. */
    static Mask worn(Player p) {
        Item hat = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_HAT);
        return hat == null ? null : byItem(hat.getId());
    }

    // ------------------------------------------------------------------------------------------ persisted state
    static byte[] raw(Player p) {
        byte[] data = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return validSaved(data) ? data : null;
    }
    /** Native950FeatureState.decode: a corrupt field is dropped alone. */
    public static boolean validSaved(byte[] data) { return data != null && data.length == bytes() && data[0] == VERSION; }
    public static int kills(Player p, Mask m) { byte[] d = raw(p); return d == null ? 0 : ByteBuffer.wrap(d).getInt(1 + m.index * 8); }
    static int lastForceDay(Player p, Mask m) { byte[] d = raw(p); return d == null ? Integer.MIN_VALUE / 2 : ByteBuffer.wrap(d).getInt(5 + m.index * 8); }
    static void write(Player p, Mask m, int kills, int lastDay) {
        byte[] d = raw(p);
        ByteBuffer b = ByteBuffer.allocate(bytes());
        if (d != null) b.put(d); else { b.put((byte) VERSION); for (int i = 0; i < MASKS.size(); i++) b.putInt(0).putInt(Integer.MIN_VALUE / 2); }
        b.putInt(1 + m.index * 8, kills).putInt(5 + m.index * 8, lastDay);
        byte[] out = b.array(); out[0] = VERSION;
        Native950FeatureState.put(p, TAG, out);
    }
    public static boolean unlocked(Player p, Mask m) { return kills(p, m) >= m.killsToUpgrade; }

    // ------------------------------------------------------------------------------------------ effects
    /** Native950SlayerHelmet: the mask's 12.5% applies on task for its creature while the mask (not the helm) is worn. */
    static boolean boosts(Player p, int npcId) {
        Mask m = worn(p);
        if (m == null || unlocked(p, m) || p.getEquipment().getItem(Equipment.SLOT_HAT).getId() != m.maskId) return false;
        return m.family(npcId) && Native950SlayerHelmet.onTask(p, npcId);
    }
    /** equipmentRefusal: masks and helms stand in for the spiny helmet, earmuffs, face mask and nose peg. */
    static boolean protects(Player p, int[] protective) {
        if (worn(p) == null) return false;
        for (int id : protective) if (id == 4551 || id == 4166 || id == 4164 || id == 4168) return true;
        return false;
    }
    /** Native950Slayer.onDeath: count the kill, pay the mask's extra Slayer XP, turn the mask into its helm. */
    static void killed(Player p, NPC npc) {
        Mask m = worn(p);
        if (m == null || npc == null || !m.family(npc.getId())) return;
        int before = kills(p, m);
        int after = before >= 1048575 ? before : before + 1;
        write(p, m, after, lastForceDay(p, m));
        boolean maskWorn = p.getEquipment().getItem(Equipment.SLOT_HAT).getId() == m.maskId;
        if (maskWorn && before < m.killsToUpgrade) {
            p.getSkills().addXp(Skills.SLAYER, m.slayerLevel);
            if (after >= m.killsToUpgrade) {
                p.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(m.helmId, 1));
                p.getEquipment().refresh(Equipment.SLOT_HAT);
                p.getAppearence().generateAppearenceData();
                p.sendMessage("Your " + m.name.toLowerCase() + " has become the " + Native950Production.name(m.helmId) + "."); // APPROX (wiki silent): text
            }
        }
    }
    /** "Check kills". */
    static String checkKills(Player p, Mask m) {
        int k = kills(p, m);
        String s = "You have killed " + k + " " + m.monster.toLowerCase() + (k == 1 ? "" : "") + " while wearing this.";
        if (k < m.killsToUpgrade) s += " " + (m.killsToUpgrade - k) + " more kills are needed to unlock the helm.";
        return s; // APPROX (wiki silent): text
    }
    public static boolean handlesItem(int itemId, String option) { return byItem(itemId) != null && "Check kills".equalsIgnoreCase(option); }
    public static void item(Player p, int itemId, String option) {
        Mask m = byItem(itemId);
        if (m != null && "Check kills".equalsIgnoreCase(option)) p.sendMessage(checkKills(p, m));
    }

    // ------------------------------------------------------------------------------------------ forced task
    static volatile java.util.function.LongSupplier clock;
    static int today() { java.util.function.LongSupplier c = clock; return (int) ((c != null ? c.getAsLong() : System.currentTimeMillis()) / 86400000L); }
    static boolean ready(Player p, Mask m) {
        int day = today();
        for (Mask other : MASKS) {
            if (other != m && (m.group.equals("-") || !m.group.equals(other.group))) continue;
            if (day - lastForceDay(p, other) < m.rechargeDays) return false;
        }
        return true;
    }
    /**
     * Master dialogue: returns null when the mask does not apply (not worn / cooling down), otherwise the message to show;
     * {@code forced[0]} is set when the task was assigned.
     */
    static String force(Player p, NPC master, boolean[] forced) {
        Mask m = worn(p);
        if (m == null || !ready(p, m)) return null;
        List<Native950SlayerAssets.Assignment> rows = Native950Slayer.choosable(p, master);
        Native950SlayerAssets.Assignment pick = null;
        for (Native950SlayerAssets.Assignment a : rows) for (int c : m.categories) if (a.categoryId == c && pick == null) pick = a;
        if (pick == null) {
            Native950SlayerAssets.Master self = Native950Slayer.master(master.getId());
            for (int c : m.categories)
                if (self != null && Native950SlayerAssets.assignment(self.npcId, c) != null && p.getNative950Slayer().blockedSet().contains(c)
                        && !Native950Slayer.ignoresLists(self))
                    return "Those creatures are on your block list."; // APPROX (wiki: "warns players if the creature is on their block list")
            for (Native950SlayerAssets.Master other : Native950SlayerAssets.masters().values())
                for (int c : m.categories)
                    if (other.enabled && other != self && Native950SlayerAssets.assignment(other.npcId, c) != null)
                        return "I do not assign " + m.monster.toLowerCase() + ". " + other.name + " can give you that assignment."; // APPROX (wiki silent): text
            return null;
        }
        String result = Native950Slayer.assign(p, pick);
        if (p.getNative950Slayer().hasTask() && p.getNative950Slayer().categoryId() == pick.categoryId) {
            write(p, m, kills(p, m), today());
            forced[0] = true;
        }
        return result;
    }
}

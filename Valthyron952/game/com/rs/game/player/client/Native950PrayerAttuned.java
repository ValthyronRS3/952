package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * SKILLS11P2 prayer: the attuned ectoplasmator (RS3 wiki "Attuned ectoplasmator", "Ghostly essence" and
 * "Transcript:Attuned ectoplasmator", fetched 29 Sep 2026). Ids by name (dumps/items.txt 2721): Ectoplasmator 25354,
 * Attuned ectoplasmator 32339, Attuned ectoplasmator (degraded) 32340, Ghostly essence 32341.
 *
 * <ul>
 * <li>"created by using 100 ghostly essence on an ectoplasmator ... It comes with 1,000 charges when created, which can be
 *     recharged using more ghostly essence, giving 10 charges per essence. It can hold a maximum of 5,009 charges - essence
 *     can only be added when the ectoplasmator has 4,999 charges left or less. If all the charges are used up, it becomes
 *     an attuned ectoplasmator (degraded), which can be recharged with more essence."</li>
 * <li>Carried in the backpack or worn (pocket), "it provides increased Prayer experience from ghosts, and also automatically
 *     scatters demonic ashes, using one charge for each ghost killed and ash scattered". Prayer experience table: 15 for
 *     ghosts, ghasts, tortured souls, banshees and the Mort'ton shades; 72 for aberrant spectres, the spiritual
 *     mages/rangers/warriors, the Barrows brothers, tormented wraiths, risen ghosts and revenants; ashes give their scatter
 *     experience (impious 4, accursed 12.5, infernal 62.5, tortured 90, searing 200).</li>
 * <li>"Unlike the standard ectoplasmator, the attuned ectoplasmator will trigger the effects of the Dungeoneering prayer
 *     necklaces": the table's points are 100 (ghost group, "Equivalent to Big bones") and 150 (spectre group, "Equivalent
 *     to Dragon bones"); ashes 50/100/150/150/150; each capped by the necklace ("twisted bird ... maximum of 50 ... split
 *     dragontooth 100 ... demon horn 150"). The holy wrench's +10% on necklace restores applies as for bones.</li>
 * <li>Chat: "The ectoplasmator channels spiritual energy from the ashes into you." (filtered), "Your ectoplasmator looks like
 *     it will degrade soon." (50 charges left), "You use [number] ghostly essence to recharge your ectoplasmator.",
 *     "Your ectoplasmator has [number] charges remaining."</li>
 * <li>Ectoplasmator page: "Experience gained via the ectoplasmator does not stack with the first age outfit."</li>
 * </ul>
 *
 * <p>Persisted: FeatureState tag {@value #TAG} (prayer range 160-164): version byte 1 + int charges. APPROX: the charges
 * belong to the player's one attuned ectoplasmator (item state is not used because charged items are refused by the
 * native containers); the essence amount prompt is not asked (the most that fits is used). Death wings (standard table
 * only) count as the ghost group - APPROX, the attuned table does not list them.
 */
public final class Native950PrayerAttuned {
    private Native950PrayerAttuned() { }

    public static final int TAG = 160, VERSION = 1;
    public static final int ECTOPLASMATOR = 25354, ATTUNED = 32339, DEGRADED = 32340, ESSENCE = 32341;
    public static final int CREATE_ESSENCE = 100, CREATE_CHARGES = 1000, CHARGES_PER_ESSENCE = 10,
            MAX_CHARGES = 5009, RECHARGE_LIMIT = 4999, WARN_AT = 50;
    public static final double GHOST_XP = 15, SPECTRE_XP = 72;
    public static final int GHOST_POINTS = 100, SPECTRE_POINTS = 150;
    static final String ASH_MESSAGE = "The ectoplasmator channels spiritual energy from the ashes into you.";

    // ------------------------------------------------------------------ persisted charges

    public static int charges(Player p) {
        byte[] data = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (!validSaved(data)) return 0;
        return ((data[1] & 255) << 24) | ((data[2] & 255) << 16) | ((data[3] & 255) << 8) | (data[4] & 255);
    }

    static void setCharges(Player p, int charges) {
        int c = Math.max(0, Math.min(MAX_CHARGES, charges));
        Native950FeatureState.put(p, TAG, c == 0 ? null
                : new byte[] { VERSION, (byte) (c >>> 24), (byte) (c >>> 16), (byte) (c >>> 8), (byte) c });
    }

    /** FeatureState validation: version 1 and a charge count inside 0..5,009. */
    public static boolean validSaved(byte[] data) {
        if (data == null || data.length != 5 || data[0] != VERSION) return false;
        int c = ((data[1] & 255) << 24) | ((data[2] & 255) << 16) | ((data[3] & 255) << 8) | (data[4] & 255);
        return c >= 0 && c <= MAX_CHARGES;
    }

    // ------------------------------------------------------------------ carried

    static boolean pocket(Player p, int id) {
        try {
            Item pocket = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
            return pocket != null && pocket.getId() == id;
        } catch (RuntimeException unavailable) { return false; }
    }

    /** An attuned ectoplasmator (not degraded) carried in the backpack or worn. */
    public static boolean carried(Player p) {
        if (p == null) return false;
        try { if (p.getInventory() != null && p.getInventory().containsItem(ATTUNED, 1)) return true; }
        catch (RuntimeException unavailable) { return false; }
        return pocket(p, ATTUNED);
    }

    /** Use one charge; at zero the item becomes the degraded form. */
    static void spend(Player p) {
        int left = charges(p) - 1;
        setCharges(p, left);
        if (left == WARN_AT) p.sendMessage("Your ectoplasmator looks like it will degrade soon.");
        if (left <= 0) {
            if (pocket(p, ATTUNED)) p.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(DEGRADED, 1));
            else {
                int slot = p.getInventory().items.lookupSlot(ATTUNED);
                if (slot >= 0) p.getInventory().items.set(slot, new Item(DEGRADED, 1));
            }
        }
    }

    static int necklace(Player p, int equivalent) {
        if (p.getEquipment() == null) return 0;
        int amulet = p.getEquipment().getAmuletId();
        int max = amulet == Native950PrayerEquipment.TWISTED_BIRD_SKULL_NECKLACE ? 50
                : amulet == Native950PrayerEquipment.SPLIT_DRAGONTOOTH_NECKLACE ? 100
                : amulet == Native950PrayerEquipment.DEMON_HORN_NECKLACE ? 150 : 0;
        int per = Math.min(max, equivalent);
        if (per <= 0) return 0;
        if (Native950PrayerEquipment.holyWrench(p) && Native950PrayerEquipment.piecesOfHateComplete(p)) per = per * 110 / 100;
        int before = p.getPrayer().getPrayerpoints();
        p.getPrayer().restorePrayer(per);
        return p.getPrayer().getPrayerpoints() - before;
    }

    // ------------------------------------------------------------------ kills and ashes

    /** Attuned experience for a creature: 15 (ghost group), 72 (spectre group), 0 otherwise. */
    public static double ghostXp(String npcName) {
        double standard = Native950PrayerEquipment.ectoplasmatorXp(npcName);
        return standard == 4.5 ? GHOST_XP : standard == 15 ? SPECTRE_XP : 0;
    }

    /** A native kill: true when the attuned ectoplasmator took it (the standard one then stays silent). */
    public static boolean onKill(Player p, NPC npc) {
        if (p == null || !p.isNative950() || npc == null || !carried(p) || charges(p) <= 0) return false;
        String name;
        try { name = npc.getName(); } catch (RuntimeException unavailable) { return false; }
        double xp = ghostXp(name);
        if (xp <= 0) return false;
        p.getSkills().addXp(Skills.PRAYER, xp);
        necklace(p, xp == SPECTRE_XP ? SPECTRE_POINTS : GHOST_POINTS);
        spend(p);
        return true;
    }

    /** Necklace equivalents of the five demonic ashes (wiki table). */
    static int ashPoints(int id) {
        switch (id) {
            case 20264: return 50;  // Impious ashes
            case 20266: return 100; // Accursed ashes
            case 20268: case 33260: case 34159: return 150; // Infernal, Tortured, Searing ashes
            default: return 0;
        }
    }

    /** DropCleaners hook: a demonic ash drop is scattered by a charged attuned ectoplasmator. */
    public static boolean consumeAsh(Player p, Item item) {
        if (p == null || !p.isNative950() || item == null || item.getAmount() < 1 || ashPoints(item.getId()) == 0
                || !carried(p)) return false;
        Native950PrayerRemains.Row row = Native950PrayerRemains.offering(item.getId());
        if (row == null || !row.ash) return false;
        int scattered = Math.min(item.getAmount(), charges(p));
        if (scattered <= 0) return false;
        for (int i = 0; i < scattered; i++) {
            p.getSkills().addXp(Skills.PRAYER, row.experience());
            necklace(p, ashPoints(item.getId()));
            spend(p);
        }
        p.sendFilteredMessage(ASH_MESSAGE);
        if (scattered < item.getAmount()) { item.setAmount(item.getAmount() - scattered); return false; }
        return true;
    }

    // ------------------------------------------------------------------ essence

    public static boolean handlesPair(int a, int b) {
        return (a == ESSENCE && (b == ECTOPLASMATOR || b == ATTUNED || b == DEGRADED))
                || (b == ESSENCE && (a == ECTOPLASMATOR || a == ATTUNED || a == DEGRADED));
    }

    /** Essence on an ectoplasmator (create) or an attuned one (recharge). Returns essence used. */
    public static int useEssence(Player p, int a, int b) {
        int target = a == ESSENCE ? b : a;
        int held = p.getInventory().items.getNumberOf(ESSENCE);
        if (target == ECTOPLASMATOR) {
            if (held < CREATE_ESSENCE) { p.sendMessage("You need 100 ghostly essence to attune the ectoplasmator."); return 0; } // APPROX text
            if (carried(p) || p.getInventory().containsItem(DEGRADED, 1)) { p.sendMessage("You already own an attuned ectoplasmator."); return 0; } // APPROX text
            if (!Native950Skilling.exchange(p, new Item[] { new Item(ESSENCE, CREATE_ESSENCE), new Item(ECTOPLASMATOR, 1) },
                    new Item[] { new Item(ATTUNED, 1) })) return 0;
            setCharges(p, CREATE_CHARGES);
            p.sendMessage("You use 100 ghostly essence to attune your ectoplasmator."); // APPROX text
            return CREATE_ESSENCE;
        }
        int charges = target == DEGRADED ? 0 : charges(p);
        if (charges > RECHARGE_LIMIT) { p.sendMessage("Your ectoplasmator is fully charged."); return 0; } // APPROX text
        int fit = (RECHARGE_LIMIT - charges) / CHARGES_PER_ESSENCE + 1;
        int used = Math.min(held, fit);
        if (used <= 0) return 0;
        Item[] produced = target == DEGRADED ? new Item[] { new Item(ATTUNED, 1) } : new Item[0];
        Item[] consumed = target == DEGRADED ? new Item[] { new Item(ESSENCE, used), new Item(DEGRADED, 1) }
                : new Item[] { new Item(ESSENCE, used) };
        if (!Native950Skilling.exchange(p, consumed, produced)) return 0;
        setCharges(p, charges + used * CHARGES_PER_ESSENCE);
        p.sendMessage("You use " + used + " ghostly essence to recharge your ectoplasmator.");
        return used;
    }

    public static boolean handlesItem(int id, String option) {
        return (id == ATTUNED || id == DEGRADED) && "Check charges".equalsIgnoreCase(option);
    }

    public static void checkCharges(Player p, int id) {
        p.sendMessage("Your ectoplasmator has " + (id == DEGRADED ? 0 : charges(p)) + " charges remaining.");
    }
}

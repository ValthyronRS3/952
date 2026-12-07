package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.nio.ByteBuffer;

/**
 * SKILLS15 runecrafting: essence stored in the rune ethereal body (RS3 wiki "Runecrafting" -> Ethereal outfits: "The body ...
 * can store 6 essence" and for the infinity outfit "The body stores 12 essence"; "Runecrafting pouches": "They only store
 * essence if the full outfit is worn"; "Infinity ethereal outfit": "12 rune essence, pure essence, or impure essence can be
 * stored within the infinity ethereal body", "If the player has essence stored in their outfit when crafting runes, then all
 * essence are now used up in the same tick"; "Exalted essence": it can be put into the infinity ethereal outfit).
 *
 * <p>Worn body options (cache 32343/32348/32353/32358): [Remove, Fill, Empty, -, Check]. Crafting at an altar draws the
 * backpack, then the pouches, then the body ("Runecrafting -> Imbuing weapons": backpack, familiar, pouches, rune ethereal
 * outfit). One essence type at a time, like a pouch. APPROX (no transcript): the Fill/Empty/Check chat lines.
 * Saved in feature tag {@value #TAG}: version, essence item, count.
 */
final class Native950RunecraftingSkills15Ethereal {
    private Native950RunecraftingSkills15Ethereal() { }

    static final int TAG = 383, VERSION = 1;
    static final int[] BODIES = {32343, 32348, 32353, 32358};

    static int capacity(Player p) {
        double outfit = p == null ? 0 : Native950RunecraftingPouchTxn.outfitProtection(p);
        return outfit >= 0.5 ? 12 : outfit > 0 ? 6 : 0;
    }

    /** {essence item, count}. */
    static int[] read(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != 9 || raw[0] != VERSION) return new int[]{-1, 0};
        ByteBuffer b = ByteBuffer.wrap(raw, 1, 8); int id = b.getInt(), count = b.getInt();
        if (count <= 0 || count > 12 || !Native950RunecraftingPouches.isEssence(id)) return new int[]{-1, 0};
        return new int[]{id, count};
    }
    static void write(Player p, int id, int count) {
        Native950FeatureState.put(p, TAG, count <= 0 ? null : ByteBuffer.allocate(9).put((byte) VERSION).putInt(id).putInt(count).array());
    }

    /** Essence of this type the worn body can give to a craft right now. */
    static int available(Player p, int essence) {
        if (capacity(p) == 0) return 0;
        int[] s = read(p);
        return s[0] == essence ? s[1] : 0;
    }

    static void take(Player p, int essence, int amount) {
        if (amount <= 0) return;
        int[] s = read(p);
        if (s[0] != essence || s[1] < amount) throw new IllegalStateException("Ethereal body essence changed during a craft");
        write(p, essence, s[1] - amount);
    }

    static boolean handlesWorn(int itemId, String option) {
        boolean body = false; for (int id : BODIES) if (id == itemId) body = true;
        return body && ("Fill".equalsIgnoreCase(option) || "Empty".equalsIgnoreCase(option) || "Check".equalsIgnoreCase(option));
    }

    /** "pure" / "impure" / "rune" / "exalted" as the transcript's "[pure/impure] essence". */
    static String kind(int id) {
        return id == Native950RunecraftingPouches.IMPURE_ESSENCE ? "impure" : id == Native950RunecraftingPouches.RUNE_ESSENCE ? "rune"
            : id == Native950RunecraftingSkills15.EXALTED_ESSENCE ? "exalted" : "pure";
    }
    static void warn(Player p, String text) { p.sendMessage("<col=e12e2e>" + text + "</col>"); Native950GatheringPopups.centre(p, text, true); }

    /** Transcript:Infinity ethereal outfit -> Infinity ethereal body (Fill / Empty / Check), texts verbatim. */
    static boolean worn(Player p, String option) {
        int cap = capacity(p);
        int[] s = read(p);
        if ("Check".equalsIgnoreCase(option)) {
            p.sendMessage(s[1] == 0 ? "Your rune ethereal contains no essence." : "Your rune ethereal contains " + s[1] + " " + kind(s[0]) + " essence.");
            return true;
        }
        if ("Empty".equalsIgnoreCase(option)) {
            if (s[1] == 0) { p.sendMessage("Your rune ethereal has no essence left in it."); return true; }
            int n = Math.min(s[1], p.getInventory().getFreeSlots());
            if (n > 0) { Item[] out = new Item[n]; for (int i = 0; i < n; i++) out[i] = new Item(s[0]); if (!Native950Skilling.giveItems(p, out)) return true; write(p, s[0], s[1] - n); }
            p.sendMessage(n < s[1] ? "There wasn't enough space to empty all of your stored essence." : "You empty the rune ethereal.");
            return true;
        }
        // APPROX (wiki silent): Fill while the outfit is incomplete stores nothing ("They only store essence if the full outfit is worn").
        if (cap == 0) { warn(p, "You need to wear the full rune ethereal outfit to store essence in it."); return true; }
        if (s[1] >= cap) { warn(p, "Your rune ethereal set is already full, containing " + s[1] + " " + kind(s[0]) + " essence."); return true; }
        int type = -1;
        for (int id : Native950RunecraftingPouches.ESSENCE) if (p.getInventory().getAmountOf(id) > 0) { type = id; break; }
        if (s[1] > 0 && type >= 0 && type != s[0] && p.getInventory().getAmountOf(s[0]) == 0) {
            warn(p, "You can't put " + kind(type) + " essence in the rune ethereal set at the same time as " + kind(s[0]) + " essence."); return true;
        }
        if (s[1] > 0) type = s[0];
        int n = type < 0 ? 0 : Math.min(cap - s[1], p.getInventory().getAmountOf(type));
        // APPROX (transcript silent on an empty backpack): say why nothing was stored instead of doing nothing.
        if (n <= 0) { warn(p, "You have no essence in your backpack to put in the rune ethereal set."); return true; }
        if (!Native950Skilling.consumeItem(p, type, n)) return true;
        write(p, type, s[1] + n);
        p.sendMessage("You fill the rune ethereal set with " + kind(type) + " essence: (" + (s[1] + n) + "/" + cap + ").");
        return true;
    }

    /** Wearing check for the crafting path: the stored essence only counts while the full outfit is worn. */
    static boolean active(Player p) { return capacity(p) > 0 && p.getEquipment().getItem(Equipment.SLOT_CHEST) != null; }
}

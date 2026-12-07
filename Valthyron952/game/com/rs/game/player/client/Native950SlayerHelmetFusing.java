package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11P2 slayer: rings fused into a full slayer helmet ([[Full slayer helmet]], [[Ring of slaying]], [[Ferocious ring]],
 * fetched 29 Sep 2026).
 * <ul>
 *   <li>"For 500 Slayer points ... players can upgrade the helmet to fuse rings of slaying and ferocious rings, gaining some
 *       of the benefits of both. Players can only own one fused helm at a time." (the Learn unlock
 *       {@link Native950SlayerRewards.Learn#FUSE_RINGS}).</li>
 *   <li>"Players may also add up to 5 rings of slaying to their slayer helmet ... This allows the slayer helmet to teleport
 *       to the same locations as the ring."</li>
 *   <li>"Level 60 Crafting, Smoking Kills and 500 Slayer points are required ... to add up to six fully charged ferocious
 *       rings (30 teleports) to any full slayer helmet variant to gain access to their teleports."</li>
 * </ul>
 * Using a ring on the helmet turns it into its (f) form (cache 2721: full 15492/15496/15497 -> 30641; reinforced 30656+3k ->
 * 30671+3k, strong 30686+3k -> 30701+3k, mighty 30716+3k -> 30731+3k, corrupted 40377+3k -> 40392+3k, k = the colour) and
 * adds the ring's remaining teleports to the player's one fused-helm pool (feature tag {@link #TAG}); the (f) helm's
 * "Teleport options" spend them. APPROX (wiki: "The number of rings a player can fuse to it depends on the tier of the helm",
 * numbers unpublished): every tier holds the maximum 6 ferocious rings (30 teleports). Not built: the ferocious damage
 * boost and the 50-point re-fuse price.
 */
public final class Native950SlayerHelmetFusing {
    private Native950SlayerHelmetFusing() { }

    public static final int TAG = 122, VERSION = 1, BYTES = 9;
    public static final int SLAYING_CAP = 5 * 8, FEROCIOUS_CAP = 6 * 5, FEROCIOUS_CRAFTING = 60;
    static final int[] TIER_BASES = {30656, 30686, 30716, 40377};

    /** The (f) form of a fusable helmet, or -1. */
    static int fusedOf(int id) {
        if (id == 15492 || id == 15496 || id == 15497) return 30641;
        for (int b : TIER_BASES) for (int k = 0; k < 5; k++) if (id == b + 3 * k) return b + 15 + 3 * k;
        return -1;
    }
    static boolean fused(int id) {
        for (int k = 0; k < 5; k++) if (id == 30641 + 3 * k) return true;
        for (int b : TIER_BASES) for (int k = 0; k < 5; k++) if (id == b + 15 + 3 * k) return true;
        return false;
    }
    static boolean ring(int id) { return Native950SlayerTeleports.ring(id) || Native950SlayerTeleports.ferocious(id); }
    /** Teleports left in a ring id: ring of slaying (8)..(1) = 13281..13288, ferocious (5)..(1) = 15398..15402. */
    static int ringCharges(int id) {
        if (Native950SlayerTeleports.ring(id)) return Native950SlayerTeleports.RING_1 - id + 1;
        if (Native950SlayerTeleports.ferocious(id)) return Native950SlayerTeleports.FEROCIOUS_1 - id + 1;
        return 0;
    }

    // ------------------------------------------------------------------------------------------ state
    static int[] charges(Player p) {
        byte[] d = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (!validSaved(d)) return new int[] {0, 0};
        ByteBuffer b = ByteBuffer.wrap(d, 1, 8);
        return new int[] {b.getInt(), b.getInt()};
    }
    static void store(Player p, int slaying, int ferocious) {
        Native950FeatureState.put(p, TAG, slaying == 0 && ferocious == 0 ? null
                : ByteBuffer.allocate(BYTES).put((byte) VERSION).putInt(slaying).putInt(ferocious).array());
    }
    /** Native950FeatureState.decode: a corrupt field is dropped alone. */
    public static boolean validSaved(byte[] d) {
        if (d == null || d.length != BYTES || d[0] != VERSION) return false;
        ByteBuffer b = ByteBuffer.wrap(d, 1, 8);
        int s = b.getInt(), f = b.getInt();
        return s >= 0 && s <= SLAYING_CAP && f >= 0 && f <= FEROCIOUS_CAP;
    }

    // ------------------------------------------------------------------------------------------ item on item
    public static boolean handlesPair(int a, int b) {
        return (ring(a) && (fusedOf(b) > 0 || fused(b))) || (ring(b) && (fusedOf(a) > 0 || fused(a)));
    }
    /** Returns true when the backpack changed. */
    public static boolean fuse(Player p, int a, int b) {
        int ringId = ring(a) ? a : b, helm = ring(a) ? b : a;
        String refusal = refusal(p, ringId, helm);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        int[] c = charges(p);
        boolean slaying = Native950SlayerTeleports.ring(ringId);
        int add = ringCharges(ringId);
        int helmSlot = p.getInventory().getItems().getThisItemSlot(helm), ringSlot = p.getInventory().getItems().getThisItemSlot(ringId);
        if (helmSlot < 0 || ringSlot < 0) return false;
        p.getInventory().getItems().set(ringSlot, null);
        p.getInventory().refresh(ringSlot);
        if (!fused(helm)) { p.getInventory().getItems().set(helmSlot, new Item(fusedOf(helm), 1)); p.getInventory().refresh(helmSlot); }
        if (slaying) c[0] = Math.min(SLAYING_CAP, c[0] + add); else c[1] = Math.min(FEROCIOUS_CAP, c[1] + add);
        store(p, c[0], c[1]);
        p.sendMessage("You fuse the ring to your helmet. It holds " + c[0] + " ring of slaying and " + c[1] + " ferocious ring teleports."); // APPROX (wiki silent): text
        return true;
    }
    static String refusal(Player p, int ringId, int helm) {
        if (p == null || !ring(ringId)) return "Nothing interesting happens.";
        if (!Native950SlayerRewards.learned(p, Native950SlayerRewards.Learn.FUSE_RINGS))
            return "You need to learn how to fuse rings to your helmet from a Slayer master first."; // APPROX (wiki silent): text
        if (!fused(helm)) for (int s = 0; s < 28; s++) {
            Item i = p.getInventory().getItem(s);
            if (i != null && fused(i.getId())) return "You can only own one fused helm at a time.";
        }
        if (!fused(helm)) { Item hat = p.getEquipment().getItem(Equipment.SLOT_HAT); if (hat != null && fused(hat.getId())) return "You can only own one fused helm at a time."; }
        int[] c = charges(p);
        if (Native950SlayerTeleports.ring(ringId)) { if (c[0] >= SLAYING_CAP) return "Your helmet cannot hold any more rings of slaying."; }
        else {
            if (p.getSkills().getLevel(Skills.CRAFTING) < FEROCIOUS_CRAFTING) return "You need a Crafting level of 60 to fuse a ferocious ring.";
            if (!Native950SlayerRequirements.questDone(p, "Smoking Kills")) return "You need to complete Smoking Kills to fuse a ferocious ring.";
            if (c[1] >= FEROCIOUS_CAP) return "Your helmet cannot hold any more ferocious rings.";
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------ teleports
    static boolean handlesItem(int itemId, String option) { return fused(itemId) && "Teleport options".equalsIgnoreCase(option); }
    static List<Object[]> choices(Player p) {
        List<Object[]> out = new ArrayList<>();
        int[] c = charges(p);
        if (c[0] > 0) for (int i = 0; i < Native950SlayerTeleports.RING_NAMES.length; i++) {
            final int d = i;
            out.add(new Object[] {Native950SlayerTeleports.RING_NAMES[i] + ".", (Runnable) () -> teleport(p, true, d)});
        }
        if (c[1] > 0) {
            out.add(new Object[] {"Kuradal.", (Runnable) () -> teleport(p, false, 0)});
            if (Native950SlayerRewards.learned(p, Native950SlayerRewards.Learn.FEROCIOUS))
                out.add(new Object[] {"Morvran.", (Runnable) () -> teleport(p, false, 1)});
        }
        return out;
    }
    static boolean teleport(Player p, boolean slaying, int destination) {
        if (slaying && !Native950SlayerTeleports.ringDestinationAllowed(p, destination)) return false;
        int[] c = charges(p);
        if (slaying ? c[0] <= 0 : c[1] <= 0) { p.sendMessage("Your helmet has no charges for that teleport."); return false; }
        WorldTile to = slaying ? Native950SlayerTeleports.RING_TILES[destination] : Native950SlayerTeleports.FEROCIOUS_TILES[destination];
        String name = slaying ? Native950SlayerTeleports.RING_NAMES[destination] : Native950SlayerTeleports.FEROCIOUS_NAMES[destination];
        if (!Native950ArchaeologyTravel.teleport(p, to, name)) return false;
        if (slaying) c[0]--; else c[1]--;
        store(p, c[0], c[1]);
        return true;
    }
}

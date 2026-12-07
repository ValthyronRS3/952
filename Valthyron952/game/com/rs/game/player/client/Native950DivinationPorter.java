package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * SKILLS11 divination: signs of the porter (RS3 wiki "Sign of the porter", fetched 28 Sep 2026).
 *
 * <p>"Signs of the porter are pocket slot items ... which automatically teleport collected items to your bank. Every time
 * an item is teleported to the bank, one charge is used on the active sign. A sign will disappear when its charges have
 * expired." "When equipped to your character, a sign of the porter becomes an 'Active sign of the porter'. Once active,
 * it can be unequipped but will remain active and no other signs can be equipped until the active one is depleted".
 * Charges per tier (#Types of signs): I 5, II 10, III 15, IV 20, V 25, VI 30, VII 50. "When an ore is teleported through a
 * sign of the porter, it will be stored in the player's metal bank"; "When archaeological materials are collected, they will
 * be stored in the player's material storage container." The banked items are the wiki list (Module:Porter items/data,
 * resources/native950/divination-porter-items-950.tsv).
 *
 * <p>Scope: items reach this class through {@code Native950Skilling.giveItem/giveItems} (the gathering skills' reward
 * boundary) while a skilling action is running. The wiki's "Other" category (items picked up off the ground, such as
 * combat drops) is not ported: ground pickups do not pass through that boundary. Grace of the elves uses the same item eligibility list when no active sign has charges.
 *
 * <p>Save: feature tag 156 (skills11 divination range 155-159): the active tier and its charges left.
 */
public final class Native950DivinationPorter {
    private Native950DivinationPorter() { }

    /** {inactive id, active id, charges} per tier I..VII (ids by name in the 2721 dumps). */
    static final int[][] TIERS = {{29275, 29276, 5}, {29277, 29278, 10}, {29279, 29280, 15}, {29281, 29282, 20}, {29283, 29284, 25},
            {29285, 29286, 30}, {51490, 51491, 50}};
    static final String[] NUMERALS = {"I", "II", "III", "IV", "V", "VI", "VII"};
    public static final int TAG = 156, VERSION = 1;

    // ------------------------------------------------------------------ the wiki item list
    private static Map<String, String> categories;
    static synchronized Map<String, String> categories() {
        if (categories != null) return categories;
        Map<String, String> m = new HashMap<>();
        try (InputStream in = Native950DivinationPorter.class.getResourceAsStream("/native950/divination-porter-items-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing divination-porter-items-950.tsv");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\t");
                if (parts.length != 2) throw new IllegalStateException("Malformed porter row: " + line);
                m.put(parts[1].toLowerCase(Locale.ROOT), parts[0]);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        return categories = Collections.unmodifiableMap(m);
    }
    /** The wiki category of an item a sign banks, or null. Noted items are never gathered and are not banked. */
    public static String category(int id) {
        if (id < 0) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || d.getName() == null || d.isNoted()) return null;
        String c = categories().get(d.getName().toLowerCase(Locale.ROOT));
        return "Other".equals(c) ? null : c;
    }

    public static void verify() {
        for (int t = 0; t < TIERS.length; t++) {
            String inactive = ItemDefinitions.getItemDefinitions(TIERS[t][0]).getName(), active = ItemDefinitions.getItemDefinitions(TIERS[t][1]).getName();
            if (!("Sign of the porter " + NUMERALS[t]).equals(inactive) || !("Active sign of the porter " + NUMERALS[t]).equalsIgnoreCase(active))
                throw new IllegalStateException("Sign of the porter tier " + NUMERALS[t] + " ids drifted: " + inactive + " / " + active);
        }
        if (categories().size() < 250) throw new IllegalStateException("Porter item list truncated");
    }

    // ------------------------------------------------------------------ state (tag 156)
    /** {tier index or -1, charges}. */
    static int[] state(Player p) {
        byte[] b = Native950FeatureState.stored(p).get(TAG);
        if (!validSaved(b)) return new int[]{-1, 0};
        return new int[]{b[1], ((b[2] & 255) << 8) | (b[3] & 255)};
    }
    public static boolean validSaved(byte[] b) {
        if (b == null || b.length != 4 || b[0] != VERSION || b[1] < 0 || b[1] >= TIERS.length) return false;
        int charges = ((b[2] & 255) << 8) | (b[3] & 255);
        return charges >= 1 && charges <= TIERS[b[1]][2];
    }
    static void save(Player p, int tier, int charges) {
        Native950FeatureState.put(p, TAG, tier < 0 || charges <= 0 ? null : new byte[]{VERSION, (byte) tier, (byte) (charges >> 8), (byte) charges});
    }
    public static int charges(Player p) { return state(p)[1]; }
    public static int activeTier(Player p) { return state(p)[0]; }

    static int tierOfInactive(int id) { for (int t = 0; t < TIERS.length; t++) if (TIERS[t][0] == id) return t; return -1; }
    static int tierOfActive(int id) { for (int t = 0; t < TIERS.length; t++) if (TIERS[t][1] == id) return t; return -1; }

    /**
     * Per-tick seam (called from {@link Native950DivinationHall#tick}): an equipped sign becomes the active sign. While a sign is
     * active "no other signs can be equipped", so a second worn sign stays inactive.
     */
    public static void tick(Player p) {
        if (p == null || !p.isNative950() || p.getEquipment() == null) return;
        Item worn = p.getEquipment().getItems().get(Equipment.SLOT_POCKET);
        if (worn == null) return;
        int tier = tierOfInactive(worn.getId());
        if (tier < 0 || charges(p) > 0 || worn.getAmount() != 1) return;
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(TIERS[tier][1], 1));
        p.getEquipment().refresh(Equipment.SLOT_POCKET);
        save(p, tier, TIERS[tier][2]);
        p.sendMessage("Your sign of the porter " + NUMERALS[tier] + " is now active with " + TIERS[tier][2] + " charges.");
    }

    /**
     * Reward boundary seam ({@code Native950Skilling.giveItem/giveItems}): banks every listed reward while a sign is active and
     * a skilling action runs, one charge per banked item; returns what still goes to the backpack.
     */
    public static Item[] bank(Player p, Item[] rewards) {
        return bank(p,rewards,true);
    }
    /** Defer expiration until a caller completes its already-committed inventory transfer. */
    static Item[] bank(Player p, Item[] rewards,boolean expireNow) {
        if (p == null || rewards == null || rewards.length == 0 || !p.isNative950() || p.getActionManager().getAction() == null) return rewards;
        int[] s = state(p);
        if (s[1] <= 0) return Native950GracePorter.bank(p,rewards);
        List<Item> kept = new ArrayList<>();
        int charges = s[1]; boolean moved = false;
        for (Item r : rewards) {
            if (r == null) continue;
            // "Every time an item is teleported to the bank, one charge is used": one charge per item.
            String category = charges >= r.getAmount() ? category(r.getId()) : null;
            if (category == null) { kept.add(r); continue; }
            Native950DivinationCacheBoost.Offer boost=Native950DivinationCacheBoost.prepare(p,r.getAmount(),true);
            if (!boost.current(p,r.getAmount()) || !deposit(p,r,category)) { kept.add(r); continue; }
            charges -= boost.cost(r.getAmount()); moved=true; boost.complete(p,r.getAmount());
        }
        if (!moved) return rewards;
        save(p, s[0], charges);
        if (charges <= 0 && expireNow) expire(p, s[0]);
        return kept.toArray(new Item[0]);
    }
    static boolean deposit(Player p, Item r, String category) {
        if ("Mining".equals(category) && Native950MetalBank.material(r.getId())) {
            Map<Integer, Integer> next = new TreeMap<>(Native950MetalBank.balances(p));
            long total = (long) next.getOrDefault(r.getId(), 0) + r.getAmount();
            if (total > Integer.MAX_VALUE) return false;
            next.put(r.getId(), (int) total);
            Native950FeatureState.put(p, Native950MetalBank.TAG, Native950MetalBank.encode(next));
            try { Native950MetalBank.publish(p); } catch (RuntimeException noClient) { /* headless */ }
            return true;
        }
        if ("Archaeology".equals(category) && Native950Archaeology.materialSlot(r.getId()) >= 0) return Native950ArchaeologyInvention.toStorage(p, r.getId(), r.getAmount());
        try {
            if (p.getBank() == null || !(p.getBank().containsItem(r.getId(), 1) || p.getBank().hasBankSpace())) return false;
            Item prior=p.getBank().getItem(r.getId());int before=prior==null?0:prior.getAmount();
            if ((long)before+r.getAmount()>Integer.MAX_VALUE) return false;
            p.getBank().addItem(new Item(r.getId(), r.getAmount()), false);
            Item received=p.getBank().getItem(r.getId());return received!=null&&received.getAmount()==before+r.getAmount();
        } catch (RuntimeException unavailable) { return false; }
    }
    // ------------------------------------------------------------------ SKILLS11P2: ground pickups and Check items
    /** True for an item of the wiki's "Other" category (banked "when they are picked up off the ground"). */
    public static boolean otherCategory(int id) {
        if (id < 0) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d != null && d.getName() != null && !d.isNoted() && "Other".equals(categories().get(d.getName().toLowerCase(Locale.ROOT)));
    }
    /**
     * Ground-pickup seam (Native950GroundPickup.take, after the item reached the backpack): "for items in the 'Other' category
     * ... when they are picked up off the ground (which includes combat drops, such as dragon hides)", one charge per item.
     * @return the amount banked
     */
    public static int pickedUp(Player p, int id, int amount) {
        if (p == null || !p.isNative950() || amount <= 0 || com.rs.cache.Cache.STORE == null) return 0;
        int[] s = state(p);
        if(s[1]<=0)return Native950GracePorter.transfer(p,new Item(id,amount),true)?amount:0;
        if (s[1] < amount || !otherCategory(id) || !p.getInventory().containsItem(id, amount)) return 0;
        if (p.getBank()==null || p.getBank().bankTabs==null || p.getControlerManager().getControler() instanceof com.rs.game.player.controllers.DungeonController) return 0;
        Item prior=p.getBank().getItem(id);final int banked=prior==null?0:prior.getAmount();
        if (prior==null?!p.getBank().hasBankSpace():!Native950QuestExchange.ordinary(prior)||(long)banked+amount>Integer.MAX_VALUE) return 0;
        final Item[][] tabs=p.getBank().bankTabs;final byte[] porter=Native950FeatureState.stored(p).get(TAG);
        final Object action=p.getActionManager().getAction();
        Native950DivinationCacheBoost.Offer boost=Native950DivinationCacheBoost.prepare(p,amount,true);
        boolean delivered=Native950QuestExchange.exchange(p,new Item[]{new Item(id,amount)},new Item[0],()->0,
            ()->boost.current(p,amount)&&p.getActionManager().getAction()==action&&Arrays.equals(porter,Native950FeatureState.stored(p).get(TAG))
                &&p.getBank().bankTabs==tabs&&p.getBank().getItem(id)==prior&&(prior==null?p.getBank().hasBankSpace():prior.getAmount()==banked&&Native950QuestExchange.ordinary(prior)),
            ()->{p.getBank().addItem(new Item(id,amount),false);Item added=p.getBank().getItem(id);if(added==null||added.getAmount()!=banked+amount)throw new IllegalStateException("Committed porter pickup missing");save(p,s[0],s[1]-boost.cost(amount));});
        if(!delivered)return 0;
        boost.complete(p,amount);if(s[1]-boost.cost(amount)<=0)expire(p,s[0]);return amount;
    }
    /** Inactive sign option "Check items" / "Check-items": what the signs bank, per wiki category. */
    public static boolean handlesItem(int id, String option) {
        return option != null && option.replace('-', ' ').equalsIgnoreCase("Check items") && (tierOfInactive(id) >= 0 || tierOfActive(id) >= 0);
    }
    public static boolean checkItems(Player p) {
        Map<String, Integer> counts = new TreeMap<>();
        for (String c : categories().values()) counts.merge(c, 1, Integer::sum);
        StringBuilder b = new StringBuilder("A sign of the porter banks gathered ");
        boolean first = true;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if ("Other".equals(e.getKey())) continue;
            b.append(first ? "" : ", ").append(e.getKey().toLowerCase(Locale.ROOT)).append(" (").append(e.getValue()).append(")"); first = false;
        }
        b.append(" items, and ").append(counts.getOrDefault("Other", 0)).append(" other items when you pick them up.");
        p.sendMessage(b.toString());
        return true;
    }

    /** "A sign will disappear when its charges have expired." */
    static void expire(Player p, int tier) {
        int active = TIERS[tier][1];
        Item worn = p.getEquipment().getItems().get(Equipment.SLOT_POCKET);
        if (worn != null && worn.getId() == active) { p.getEquipment().getItems().set(Equipment.SLOT_POCKET, null); p.getEquipment().refresh(Equipment.SLOT_POCKET); }
        else if (p.getInventory().containsItem(active, 1)) Native950Skilling.exchange(p, new Item[]{new Item(active, 1)}, new Item[0]);
        p.sendMessage("Your sign of the porter has run out of charges and crumbles to dust.");
    }
}

package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.Locale;

/**
 * Runecrafting essence pouches on the native 950 route.
 *
 * RS3 wiki, Runecrafting pouches -> Types of pouches (levels/capacities confirmed by the 950 skill
 * guide structs 2997/3000/3003/3009/10225/51250):
 *   small 5509 level 1 holds 3 (never decays)
 *   medium 5510 level 25 holds 6, decays to 5511 holding 3 after 45 fills
 *   large 5512 level 50 holds 9, decays to 5513 holding 7 after 29 fills
 *   giant 5514 level 75 holds 12, decays to 5515 holding 8 after 10 fills
 *   massive 24204/24205 level 90 holds 18
 *   expansive 58451 level 105 holds 70 and replaces every other pouch
 * The fill counts are the summary table's "Uses before decay" column. The degraded capacities are
 * each pouch's own article: Medium pouch "the pouch will degrade and hold only three essence";
 * Large pouch "it can degrade and only hold 7 ... pieces of essence" (the first of its three steps,
 * the only one modelled here); Giant pouch "this pouch will degrade and hold only 8 essence".
 * Massive pouches activate from stackable24204 into24205, spend756 per-essence charges,
 * and crumble only after the final stored essence is removed. Charges follow the exact item.
 * "Each pouch can carry either pure essence or rune essence but not both at once"; impure essence
 * (55667) is stored the same way. "Pouches decay on filling them, not emptying them."
 *
 * The Dark mage 2262 ("Repair-pouches") and Wizard Korvak 8029 ("Repair-all") restore them.
 */
public final class Native950RunecraftingPouches {
    public static final int RUNE_ESSENCE = 1436, PURE_ESSENCE = 7936, IMPURE_ESSENCE = 55667;
    /** Essence a pouch accepts, in the order Configure cycles through them. */
    public static final int[] ESSENCE = {PURE_ESSENCE, RUNE_ESSENCE, IMPURE_ESSENCE, Native950RunecraftingSkills15.EXALTED_ESSENCE}; // SKILLS15 runecrafting: pouches also hold exalted essence (wiki Runecrafting pouches)
    public static final int DARK_MAGE = 2262, WIZARD_KORVAK = 8029;

    private static final Object KEY = new Object();

    /** One row per pouch family. A family is identified by any of its item ids. */
    public enum Pouch {
        SMALL ("Small pouch",   1,   3,  3,  0, 5509, 5509),
        MEDIUM("Medium pouch", 25,   6,  3, 45, 5510, 5511),
        LARGE ("Large pouch",  50,   9,  7, 29, 5512, 5513),
        GIANT ("Giant pouch",  75,  12,  8, 10, 5514, 5515),
        MASSIVE("Massive pouch", 90, 18, 18, 0, 24205, 24204),
        EXPANSIVE("Expansive pouch", 105, 70, 70, 0, 58451, 58451);
        public final String name;
        public final int level, capacity, degradedCapacity, uses, id, degradedId;
        Pouch(String name, int level, int capacity, int degradedCapacity, int uses, int id, int degradedId) {
            this.name = name; this.level = level; this.capacity = capacity;
            this.degradedCapacity = degradedCapacity; this.uses = uses; this.id = id; this.degradedId = degradedId;
        }
        public boolean decays() { return uses > 0 && degradedId != id; }
        public boolean holds(int itemId) { return itemId == id || itemId == degradedId; }
        public int capacityOf(int itemId) { return itemId == degradedId && itemId != id ? degradedCapacity : capacity; }
    }

    private Native950RunecraftingPouches() { }

    /** Saved slice: {storedItemId, storedCount, usesLeft, preferredEssence} per pouch family. */
    public static final int FIELDS = 4;

    public static boolean isEssence(int itemId) {
        for (int id : ESSENCE) if (id == itemId) return true;
        return false;
    }

    public static Pouch pouch(int itemId) {
        for (Pouch p : Pouch.values()) if (p.holds(itemId)) return p;
        return null;
    }

    static int[] state(Player p) {
        Object value = p.getTemporaryAttributtes().get(KEY);
        if (value instanceof int[] && ((int[]) value).length == Pouch.values().length * FIELDS) return (int[]) value;
        int[] fresh = defaults();
        p.getTemporaryAttributtes().put(KEY, fresh);
        return fresh;
    }

    /** A brand-new set: empty, undegraded, preferring pure essence. */
    public static int[] defaults() {
        int[] fresh = new int[Pouch.values().length * FIELDS];
        for (Pouch p : Pouch.values()) {
            fresh[p.ordinal() * FIELDS + 2] = p.uses;
            fresh[p.ordinal() * FIELDS + 3] = PURE_ESSENCE;
        }
        return fresh;
    }

    public static int[] snapshot(Player p) {
        return p == null || !p.isNative950() ? defaults() : state(p).clone();
    }

    /** Bounded validation: a saved pouch can never hold an unknown item or exceed its capacity. */
    public static int[] validateSnapshot(int[] values) {
        if (values == null || values.length != Pouch.values().length * FIELDS)
            throw new IllegalArgumentException("Invalid Runecrafting pouch state length");
        int[] copy = values.clone();
        for (Pouch pouch : Pouch.values()) {
            int base = pouch.ordinal() * FIELDS;
            int type = copy[base], count = copy[base + 1], uses = copy[base + 2], preferred = copy[base + 3];
            if (count < 0 || count > pouch.capacity) throw new IllegalArgumentException("Invalid pouch count " + count);
            if (count > 0 && !isEssence(type)) throw new IllegalArgumentException("Invalid stored essence " + type);
            if (count == 0) copy[base] = 0;
            if (uses < 0 || uses > pouch.uses) throw new IllegalArgumentException("Invalid pouch uses " + uses);
            if (!isEssence(preferred)) copy[base + 3] = PURE_ESSENCE;
        }
        return copy;
    }

    public static void restore(Player p, int[] values) {
        if (p != null) p.getTemporaryAttributtes().put(KEY, validateSnapshot(values));
    }

    public static int stored(Player p, Pouch pouch) { return state(p)[pouch.ordinal() * FIELDS + 1]; }
    public static int storedType(Player p, Pouch pouch) { return state(p)[pouch.ordinal() * FIELDS]; }
    public static int usesLeft(Player p, Pouch pouch) { return state(p)[pouch.ordinal() * FIELDS + 2]; }
    public static int preferred(Player p, Pouch pouch) { return state(p)[pouch.ordinal() * FIELDS + 3]; }

    /** The expansive pouch replaces every other pouch and refuses to share a backpack with them. */
    static boolean expansiveConflict(Player p, Pouch pouch) {
        if (pouch == Pouch.EXPANSIVE) {
            for (Pouch other : Pouch.values())
                if (other != Pouch.EXPANSIVE && held(p, other) > 0) return true;
            return false;
        }
        return held(p, Pouch.EXPANSIVE) > 0;
    }

    private static int held(Player p, Pouch pouch) {
        int count = p.getInventory().getAmountOf(pouch.id);
        if (pouch.degradedId != pouch.id) count += p.getInventory().getAmountOf(pouch.degradedId);
        return count;
    }

    /** True when this backpack menu operation belongs to a pouch. */
    public static boolean handles(int itemId) { return pouch(itemId) != null; }

    /**
     * The pouch backpack menu. The 950 client routes these ids through a specialised CS2 menu, so
     * the cache caption for the resolved ordinary operation is used as the action name rather than
     * assuming a fixed slot order; unknown captions are refused.
     */
    public static boolean menu(Player p, int slot, int itemId, int cacheOption) {
        Pouch pouch = pouch(itemId);
        if (p == null || !p.isNative950() || pouch == null) return false;
        if (Native950Runecrafting.verifiedItem(itemId) == null) { p.sendMessage("That pouch is not available in this cache."); return true; }
        com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(itemId);
        String option = d == null || d.inventoryOptions == null || cacheOption < 1
                || cacheOption > d.inventoryOptions.length ? null : d.inventoryOptions[cacheOption - 1];
        if (option == null) return false;
        if (p.getInventory().getItem(slot) == null || p.getInventory().getItem(slot).getId() != itemId) return false;
        if ("Fill".equalsIgnoreCase(option)) { fill(p, pouch, itemId, slot); return true; }
        if ("Empty".equalsIgnoreCase(option)) { empty(p, pouch, slot); return true; }
        if ("Check".equalsIgnoreCase(option)) { check(p, pouch, itemId); return true; }
        if ("Configure".equalsIgnoreCase(option)) { configure(p, pouch); return true; }
        return false;
    }

    private static boolean ready(Player p) {
        return !p.getActionManager().hasSkillWorking() && !p.isLocked() && p.getNextWorldTile() == null
                && !p.hasTeleported() && !p.isNative950ForceMovementActive() && p.getNextForceMovement() == null;
    }

    public static void fill(Player p, Pouch pouch, int itemId) { fill(p,pouch,itemId,slotOf(p,itemId)); }
    static void fill(Player p,Pouch pouch,int itemId,int slot) {
        if(!ready(p)||slot<0||slot>=28)return;
        Item selected=p.getInventory().getItem(slot);if(selected==null||selected.getId()!=itemId||!pouch.holds(itemId))return;
        boolean massive=pouch==Pouch.MASSIVE;
        int level=massive?p.getSkills().getLevelForXp(Skills.RUNECRAFTING):p.getSkills().getLevel(Skills.RUNECRAFTING);
        if(level<pouch.level){p.sendMessage("You need a Runecrafting level of "+pouch.level+" to use this pouch.");return;}
        if(expansiveConflict(p,pouch)){p.sendMessage("The expansive pouch cannot be used alongside the other runecrafting pouches.");return;}
        Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);int base=pouch.ordinal()*FIELDS;
        int free=pouch.capacityOf(itemId)-tx.before[base+1];
        if(massive){
            if(!Native950RunecraftingPouchTxn.readable(p)||Native950RunecraftingPouchTxn.charges(selected)<0){p.sendMessage("That pouch's saved contents or charges are unavailable.");return;}
            if(itemId==24204&&Native950RunecraftingPouchTxn.usedOwned(p)){p.sendMessage("You can only have one massive pouch at a time.");return;}
            if(tx.before[base+1]>0&&!Native950RunecraftingPouchTxn.ownsContents(p,selected)){p.sendMessage("Another massive pouch already holds essence.");return;}
        }
        if(free<=0){p.sendMessage("Your pouch is full.");return;}
        int type=tx.before[base+1]>0?tx.before[base]:chooseType(p,tx.before[base+3]);
        int available=type==0?0:p.getInventory().getAmountOf(type);if(available<=0){p.sendMessage("You have no essence in your inventory.");return;}
        int moved=Math.min(free,available);Item replacement=null;boolean degraded=false;
        if(massive){int charges=Native950RunecraftingPouchTxn.charges(selected);if(charges==0){p.sendMessage("Empty your exhausted massive pouch before using another.");return;}
            int[] budget=Native950RunecraftingPouchTxn.fillCharges(p,moved,charges);moved=budget[0];
            replacement=Native950RunecraftingPouchTxn.active(selected,charges-budget[1]);tx.replace(slot,replacement);tx.bindOwner(replacement);
        } else if(pouch.decays()&&!Native950ArchaeologyRelics.pouchProtector(p)&&tx.after[base+2]>0&&--tx.after[base+2]==0){
            replacement=new Item(pouch.degradedId);tx.replace(slot,replacement);degraded=true;
        }
        tx.after[base]=type;tx.after[base+1]+=moved;
        if(!tx.costs(new Item[]{new Item(type,moved)})||!tx.commit()){p.sendMessage("The essence could not be moved into your pouch.");return;}
        p.sendMessage("You fill your "+pouch.name.toLowerCase(Locale.ROOT)+" with "+moved+" essence.");
        if(degraded)p.sendMessage("Your "+pouch.name.toLowerCase(Locale.ROOT)+" has degraded and now holds less essence.");
    }

    private static int chooseType(Player p, int preferred) {
        if (p.getInventory().getAmountOf(preferred) > 0) return preferred;
        for (int id : ESSENCE) if (p.getInventory().getAmountOf(id) > 0) return id;
        return 0;
    }

    /** The pouch item itself becomes its degraded identity; the stored essence is untouched. */
    private static void degrade(Player p, Pouch pouch, int itemId) {
        int[] s = state(p);
        int base = pouch.ordinal() * FIELDS;
        int slot = slotOf(p, itemId);
        if (slot < 0 || Native950Runecrafting.verifiedItem(pouch.degradedId) == null) { s[base + 2] = pouch.uses; return; }
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[]{new Item(pouch.degradedId, 1)})) {
            s[base + 2] = pouch.uses; return;
        }
        // Over-capacity essence stays in the pouch until it is emptied, as it does in game.
        p.sendMessage("Your " + pouch.name.toLowerCase(Locale.ROOT) + " has degraded and now holds less essence. "
                + "The Dark mage in the Abyss or Wizard Korvak in the Runecrafting Guild can repair it.");
    }

    private static int slotOf(Player p, int itemId) {
        for (int slot = 0; slot < Native950Containers.INVENTORY_SIZE; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item != null && item.getId() == itemId) return slot;
        }
        return -1;
    }

    public static void empty(Player p,Pouch pouch) {
        int slot=pouch==Pouch.MASSIVE?Native950RunecraftingPouchTxn.filledSlot(p):slotOf(p,pouch.id);
        if(slot<0&&pouch!=Pouch.MASSIVE)slot=slotOf(p,pouch.degradedId);empty(p,pouch,slot);
    }
    static void empty(Player p,Pouch pouch,int slot){
        if(!ready(p)||slot<0||slot>=28)return;Item selected=p.getInventory().getItem(slot);
        if(selected==null||!pouch.holds(selected.getId()))return;
        int base=pouch.ordinal()*FIELDS;Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);
        if(tx.before[base+1]<=0){p.sendMessage("Your pouch is empty.");return;}
        if(pouch==Pouch.MASSIVE&&!Native950RunecraftingPouchTxn.ownsContents(p,selected))return;
        int moved=Math.min(tx.before[base+1],p.getInventory().getFreeSlots());
        if(moved<=0){p.sendMessage("You do not have enough space in your backpack.");return;}
        tx.after[base+1]-=moved;if(tx.after[base+1]==0)tx.after[base]=0;
        if(pouch==Pouch.MASSIVE){int charge=Native950RunecraftingPouchTxn.charges(selected);
            if(tx.after[base+1]==0){tx.bindOwner(null);if(charge==0){tx.replace(slot,null);tx.crumbled=true;}}
            else if(Native950RunecraftingPouchTxn.owner(p)==null){Item migrated=Native950RunecraftingPouchTxn.active(selected,charge);tx.replace(slot,migrated);tx.bindOwner(migrated);}
        }
        boolean achievement=Native950AchievementRunecrafting.manualOurania(p,pouch,tx.before[base],moved);
        if(!tx.outputs(new Item[]{new Item(tx.before[base],moved)})||achievement&&!Native950AchievementRunecrafting.reserve(p,tx,506)
                ||!tx.commit(()->!achievement||Native950AchievementRunecrafting.manualOurania(p,pouch,tx.before[base],moved))){p.sendMessage("The essence could not be removed from your pouch.");return;}
        if(achievement)Native950AchievementEvents.publish(p);
        p.sendMessage("You take "+moved+" essence out of your "+pouch.name.toLowerCase(Locale.ROOT)+".");
    }

    public static void check(Player p, Pouch pouch, int itemId) {
        int[] s = state(p);
        int base = pouch.ordinal() * FIELDS;
        int capacity = pouch.capacityOf(itemId);
        String contents = s[base + 1] == 0 ? "nothing"
                : s[base + 1] + " " + Native950Skilling.itemType(p, s[base]).name.toLowerCase(Locale.ROOT);
        p.sendMessage("Your " + pouch.name.toLowerCase(Locale.ROOT) + " holds " + contents + " of a possible " + capacity + "."
                + (pouch.decays() ? " Fills before it degrades: " + s[base + 2] + "." : ""));
        if(pouch==Pouch.MASSIVE){int slot=slotOf(p,itemId);Item item=slot<0?null:p.getInventory().getItem(slot);p.sendMessage("Charges remaining: "+(Native950ArchaeologyRelics.pouchProtector(p)?"Infinite - Relic active":Native950RunecraftingPouchTxn.charges(item)+"/756"));}
    }

    public static void configure(Player p, Pouch pouch) {
        int[] s = state(p);
        int base = pouch.ordinal() * FIELDS;
        int index = 0;
        for (int i = 0; i < ESSENCE.length; i++) if (ESSENCE[i] == s[base + 3]) index = i;
        s[base + 3] = ESSENCE[(index + 1) % ESSENCE.length];
        p.sendMessage("Your " + pouch.name.toLowerCase(Locale.ROOT) + " will now prefer "
                + Native950Skilling.itemType(p, s[base + 3]).name.toLowerCase(Locale.ROOT) + ".");
    }

    /**
     * "Talk to the dark mage in the Abyss and he will repair them for free... Wizard Korvak in the
     * Runecrafting Guild can replace lost medium pouches for free, and repair any others."
     * Cache: 2262 Dark mage [Talk to, null, Repair-pouches], 8029 Wizard Korvak [Talk to, null,
     * Trade, Repair-all]. Korvak's repair fee is not charged here - see reports/runecrafting.md.
     */
    public static boolean isRepairer(com.rs.game.npc.NPC npc, int option) {
        if (npc == null || option < 1 || option > 5) return false;
        int id = npc.getId();
        if ((id != DARK_MAGE && id != WIZARD_KORVAK) || !Native950Runecrafting.verifiedNpc(id)) return false;
        com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);
        if (d == null || d.menuOptions == null || option > d.menuOptions.length) return false;
        String label = d.menuOptions[option - 1];
        return "Repair-pouches".equals(label) || "Repair-all".equals(label);
    }

    /** True when the pouch's fill counter has run down or its degraded item is in the backpack. */
    static boolean needsRepair(Player p, Pouch pouch) {
        if (p == null || !pouch.decays()) return false;
        return state(p)[pouch.ordinal() * FIELDS + 2] < pouch.uses || slotOf(p, pouch.degradedId) >= 0;
    }

    /** Dark mage 2262 / Wizard Korvak 8029: restore every pouch's identity and fill counter. */
    public static boolean repair(Player p) {
        if (p == null || !p.isNative950()) return false;
        int[] s = state(p);
        int repaired = 0;
        for (Pouch pouch : Pouch.values()) {
            int base = pouch.ordinal() * FIELDS;
            if (s[base + 2] < pouch.uses) { s[base + 2] = pouch.uses; repaired++; }
            if (!pouch.decays()) continue;
            int slot = slotOf(p, pouch.degradedId);
            if (slot < 0 || Native950Runecrafting.verifiedItem(pouch.id) == null) continue;
            if (Native950Skilling.exchangeSlot(p, slot, pouch.degradedId, 1, new Item[]{new Item(pouch.id, 1)})) repaired++;
        }
        p.sendMessage(repaired > 0 ? "Your runecrafting pouches are as good as new."
                : "None of your runecrafting pouches need repairing.");
        return true;
    }

    /** Essence in the pouches that an altar accepting these item ids may draw on. */
    public static int available(Player p, int itemId) {
        if (p == null || !p.isNative950()) return 0;
        int[] s = state(p);
        int total = 0;
        for (Pouch pouch : Pouch.values()) {
            int base = pouch.ordinal() * FIELDS;
            if (s[base + 1] > 0 && s[base] == itemId && held(p, pouch) > 0 && (pouch!=Pouch.MASSIVE||Native950RunecraftingPouchTxn.filledSlot(p)>=0)) total += s[base + 1];
        }
        return total;
    }

    /** Remove essence the altar has already paid for. Never called before the exchange commits. */
    public static int take(Player p,int itemId,int amount) {
        if(p==null||!p.isNative950()||amount<=0)return 0;
        int moved=Math.min(amount,available(p,itemId));Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);
        return moved>0&&tx.take(itemId,moved)&&tx.commit()?moved:0;
    }

    public static java.util.List<Native950ItemCatalog.Entry> itemEntries() {
        java.util.List<Native950ItemCatalog.Entry> entries = new java.util.ArrayList<>();
        java.util.LinkedHashSet<Integer> ids = new java.util.LinkedHashSet<>();
        for (Pouch pouch : Pouch.values()) { ids.add(pouch.id); ids.add(pouch.degradedId); }
        for (int id : ESSENCE) ids.add(id);
        for (int id : ids) {
            Native950ItemCatalog.Entry entry = Native950Runecrafting.verifiedItem(id);
            if (entry != null) entries.add(entry);
        }
        return entries;
    }

    public static void verifyCacheBindings() {
        for (Pouch pouch : Pouch.values())
            for (int id : new int[]{pouch.id, pouch.degradedId}) {
                Native950ItemCatalog.Entry entry = Native950Runecrafting.verifiedItem(id);
                if (entry == null || !pouch.name.equals(entry.name))
                    throw new IllegalStateException("Unverified 950 Runecrafting pouch " + id);
            }
        for (int id : ESSENCE)
            if (Native950Runecrafting.verifiedItem(id) == null)
                throw new IllegalStateException("Unverified 950 essence " + id);
    }
}

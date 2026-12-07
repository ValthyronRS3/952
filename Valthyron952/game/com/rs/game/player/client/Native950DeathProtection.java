package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Stream death2 (#7 round 2): the item-protection and gravestone-respite effects the previous pass listed
 * as not modelled. Every rule is the RS3 wiki's; each cited item id is verified by name in the 950 cache
 * and pinned in {@code resources/native950/death2-950.properties}.
 *
 * <h2>What raises the kept-item count</h2>
 * Wiki "Death (mechanic)" #Reclaim costs: "The player's three most valuable items are free to retrieve.
 * This can be increased to five items by active effects (sign of item protection, portent of item
 * protection, powder of item protection, Protect Item prayer or curse, Hoarding perk, and the effect of a
 * fury shark)." Wiki "Fury shark": "there is a hard cap of being able to protect a maximum of 5 items on
 * death", which is {@link #MAX_KEPT}.
 * <ul>
 * <li><b>Sign of item protection</b> (29287, pocket slot). Wiki: "When a player dies with this item
 *     equipped, an additional item will be kept on death. ... After death, this item will disappear and
 *     will not count towards the 5 kept items."</li>
 * <li><b>Portent of item protection</b> (29289, backpack). Wiki: "Portents of item protection can stack
 *     with one another, with the sign of item protection, or with the Protect Item prayer, for a total of
 *     5 kept items" - so every carried portent counts, each is consumed, and none is escrowed.</li>
 * <li><b>Powder of item protection</b> (52803, stackable, cache inventory option 1 "Scatter"). Wiki:
 *     "protects one extra item when using the Protect Item prayer for 30 minutes when scattered, destroying
 *     the powder in the process"; "The buff is not lost on death". It only adds an item <i>while the
 *     Protect Item prayer is on</i>, which is why {@link #extraKept} takes the prayer state.</li>
 * <li><b>Fury shark</b> (20429, cache inventory option 1 "Eat"). Wiki: "consuming a fury shark gives a one
 *     minute passive effect ... where one worn item or item in a player's inventory will be protected ...
 *     The effects of this are identical to that of the Protect Item prayer."</li>
 * <li><b>Hoarding perk</b>: an Invention perk. Nothing in this tree reads a rolled perk back as an active
 *     effect, so it has no state to consult and is reported as unresolved, not guessed at.</li>
 * </ul>
 *
 * <h2>Wilderness and PvP</h2>
 * The sign "does not work in player-versus-player situations, or in the wilderness, even if killed in
 * player-versus-monster combat"; the portent "does not work in player-versus-player situations"; the powder
 * "works in player killing situations" and the fury shark protects "when outside the Wilderness". Wilderness
 * and PvP death is roadmap #30 and is deliberately untouched by this stream, so {@link #plan} contributes
 * nothing at all there and the report states that #30 owns the powder's and shark's PvP behaviour.
 * <b>r6 deathrules</b> applies the wiki there: the sign and portents do not work in the Wilderness (portents
 * "no longer protect items on death in dangerous Clan Wars, matching their functionality in the Wilderness",
 * 30 March 2015); the powder (with Protect Item) and the fury shark do - wiki "Skull (status)" lists both
 * among the three things that protect an item in a skulled Wilderness death, and the shark's 23 February 2015
 * patch made it work "when outside the Wilderness" as well. No gravestone stands in the dangerous area, so a
 * sign of respite is not credited there.
 *
 * <h2>Signs of respite</h2>
 * Wiki "Gravestone" #Timer: "A sign of respite I, II, or III may also be equipped to increase gravestone
 * timers by 12, 21 or 30 seconds"; each item page adds "up to a maximum of 5 minutes. Equip the sign before
 * death or while you have an active gravestone" and "The item disappears after the time is added to the
 * gravestone timer, either at the time of death or when equipped afterwards." 12/21/30 seconds are
 * 20/35/50 ticks. All four signs share the pocket slot, so at most one applies per death; equipping another
 * while the grave stands is what stacks them, and {@link #respiteEquipped} is that route.
 */
public final class Native950DeathProtection {
    public static final int SIGN = 29287, PORTENT = 29289, POWDER = 52803, DAMAGE_POWDER = 52802, FURY_SHARK = 20429;
    public static final int RESPITE_I = 29269, RESPITE_II = 29271, RESPITE_III = 29273;
    /** Wiki "Fury shark": a hard cap of five protected items. */
    public static final int MAX_KEPT = 5;
    /** Wiki: 30 minutes scattered, one minute after eating. */
    public static final long POWDER_MILLIS = 30L * 60 * 1000, FURY_MILLIS = 60L * 1000;
    /** Wiki "Fury shark": heals 2,475 life points in combat, 2,800 out of combat (engine units = lp/10). */
    public static final int FURY_HEAL_COMBAT = 247, FURY_HEAL_RESTING = 280;
    /** 12 / 21 / 30 seconds at 0.6s per tick. */
    public static final int RESPITE_I_TICKS = 20, RESPITE_II_TICKS = 35, RESPITE_III_TICKS = 50;
    private Native950DeathProtection() { }

    // ------------------------------------------------------------------ identity

    /** A bare, unattributed single item: protection items carry no state, so none is ever discarded. */
    static boolean plain(Item item, int id) {
        return item != null && item.getId() == id && item.getAmount() == 1 && item.getCharges() == 0
                && item.getAttributes() == null && item.getInventionData() == null && item.getChargesData() == null;
    }

    public static int respiteTicks(int id) {
        return id == RESPITE_I ? RESPITE_I_TICKS : id == RESPITE_II ? RESPITE_II_TICKS : id == RESPITE_III ? RESPITE_III_TICKS : 0;
    }

    public static boolean isRespiteSign(int id) { return respiteTicks(id) > 0; }

    /** Wiki: the sign and the respite signs are one-use pocket items and the portent is a backpack item. */
    public static boolean isProtectionItem(int id) {
        return id == SIGN || id == PORTENT || isRespiteSign(id);
    }

    // ------------------------------------------------------------------ buffs (feature tag 20)

    public static boolean powderActive(Player player, long now) {
        return player != null && Native950DeathExtras.readSafely(player).powderDeadline > now;
    }
    public static boolean furyActive(Player player, long now) {
        return player != null && Native950DeathExtras.readSafely(player).furyDeadline > now;
    }

    /**
     * Cache option 1 "Scatter" on a prayer powder. The item-protection powder arms the death buff; the
     * damage powder (52802) is a protection-<i>prayer</i> damage boost (50% -&gt; 60%), not an item-protection
     * effect, so this stream deliberately refuses it instead of pretending the death code implements it.
     */
    public static boolean handlesItem(int id, String option) {
        return (id == POWDER || id == DAMAGE_POWDER) && "Scatter".equalsIgnoreCase(option);
    }

    /**
     * Returns whether a powder was actually consumed. The router decides what it HANDLES from
     * {@link #handlesItem}, so a refusal here returns false and no transaction is counted; the earlier
     * "handled" return made {@code Native950Interactions} count a scatter that never happened.
     */
    public static boolean scatter(Player player, Native950Containers containers, int slot, int id) {
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead()
                || player.isLocked() || player.getRealChannel() == null || !player.getRealChannel().isActive()) return false;
        if (id == DAMAGE_POWDER) {
            player.sendMessage("Scattering powder of protection is not available yet: it boosts protection-prayer damage reduction, not item protection.");
            return false;
        }
        if (id != POWDER || containers == null || !containers.ownsInventory(player)
                || slot < 0 || slot >= player.getInventory().items.getSize()) return false;
        verify();
        Item held = player.getInventory().items.get(slot);
        if (held == null || held.getId() != POWDER || held.getAmount() < 1) { player.sendMessage("The item in that slot has changed."); return false; }
        long now = Utils.currentTimeMillis();
        Native950DeathExtras.State state;
        try { state = Native950DeathExtras.read(player); }
        catch (IllegalArgumentException invalid) { player.sendMessage("Your death effects need repair; no powder was scattered."); return false; }
        if (state.powderDeadline > now) {
            player.sendMessage("Your powder of item protection still has " + ((state.powderDeadline - now + 999) / 1000) + " seconds left.");
            return false;
        }
        // The whole feature checkpoint must accept the new deadline BEFORE the powder is consumed:
        // Native950FeatureState.with() is what enforces the field/byte envelope, so the replacement is
        // built here rather than only encoding the record, which cannot fail on its own.
        Native950FeatureState next;
        try { next = Native950FeatureState.stored(player).with(Native950DeathExtras.TAG, Native950DeathExtras.encode(state.withPowder(now + POWDER_MILLIS))); }
        catch (IllegalArgumentException full) { player.sendMessage("That powder could not be recorded; nothing was scattered."); return false; }
        if (player.getInventory().items.get(slot) != held) { player.sendMessage("The item in that slot has changed."); return false; }
        if (!Native950Skilling.exchangeSlot(player, slot, POWDER, 1, new Item[0])) {
            player.sendMessage("You could not scatter that powder.");
            return false;
        }
        Native950FeatureState.put(player, Native950DeathExtras.TAG, next.get(Native950DeathExtras.TAG));
        // Wiki: "Scattering the powder awards 0.5 Prayer experience."
        player.getSkills().addXp(com.rs.game.player.Skills.PRAYER, 0.5);
        player.sendMessage("You scatter the powder. For the next 30 minutes the Protect Item prayer keeps one extra item.");
        return true;
    }

    /**
     * Cache option 1 "Eat" on a fury shark. The generic native food route excludes it as a special-boost
     * food and its heal differs in and out of combat, so this stream owns it, with the same gates.
     */
    /** The router's "this Eat belongs to the shark" test; the eat itself reports what it consumed. */
    public static boolean handlesFood(int id) { return id == FURY_SHARK; }

    /**
     * Returns whether a shark was actually eaten, for the same reason {@link #scatter} does: the router
     * takes the branch from {@link #handlesFood}, so a refusal must not be counted as a transaction.
     */
    public static boolean eatFuryShark(Player player, Native950Containers containers, int slot, int id) {
        if (id != FURY_SHARK) return false;
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead()
                || player.isLocked() || player.closeInterfaceLocked || player.getNextWorldTile() != null
                || player.hasTeleported() || player.getRealChannel() == null || !player.getRealChannel().isActive()) return false;
        if (containers == null || !containers.ownsInventory(player) || slot < 0 || slot >= player.getInventory().items.getSize()) return false;
        verify();
        Item held = player.getInventory().items.get(slot);
        if (!plain(held, FURY_SHARK)) { player.sendMessage("The item in that slot has changed."); return false; }
        long now = Utils.currentTimeMillis();
        if (player.getFoodDelay() > now) { player.sendMessage("You need to wait a moment before eating again."); return false; }
        if (!player.getControlerManager().handleItemOption1(held, FURY_SHARK, slot)
                || !player.getControlerManager().canDeleteInventoryItem(FURY_SHARK, 1)) {
            player.sendMessage("You cannot eat that here.");
            return false;
        }
        Native950DeathExtras.State state;
        try { state = Native950DeathExtras.read(player); }
        catch (IllegalArgumentException invalid) { player.sendMessage("Your death effects need repair; no shark was eaten."); return false; }
        // The whole feature checkpoint must accept the new deadline BEFORE the shark is consumed.
        Native950FeatureState next;
        try { next = Native950FeatureState.stored(player).with(Native950DeathExtras.TAG, Native950DeathExtras.encode(state.withFury(now + FURY_MILLIS))); }
        catch (IllegalArgumentException full) { player.sendMessage("That shark's effect could not be recorded; nothing was eaten."); return false; }
        if (player.getInventory().items.get(slot) != held) { player.sendMessage("The item in that slot has changed."); return false; }
        boolean combat = player.isUnderCombat();
        if (!Native950Skilling.exchangeSlot(player, slot, FURY_SHARK, 1, new Item[0])) {
            player.sendMessage("You could not eat that shark.");
            return false;
        }
        Native950FeatureState.put(player, Native950DeathExtras.TAG, next.get(Native950DeathExtras.TAG));
        player.heal(combat ? FURY_HEAL_COMBAT : FURY_HEAL_RESTING, 0);
        player.addFoodDelay(1800);
        player.getActionManager().setActionDelay(4);
        // The same verified eating sequences the ordinary native food route uses.
        player.setNextAnimationForce(new Animation(combat ? 18002 : 18001));
        player.sendMessage("You eat the fury shark. For the next minute one extra item is protected if you die.");
        return true;
    }

    /**
     * A sign of respite equipped while a gravestone stands: the sign disappears and its seconds are added
     * to that grave's timer, up to the five-minute maximum (wiki "Gravestone" #Timer).
     */
    public static void respiteEquipped(Player player) {
        if (player == null || !player.isNative950() || !Native950Gravestones.active(player)) return;
        Item worn = player.getEquipment().getItems().get(Equipment.SLOT_POCKET);
        if (worn == null || !isRespiteSign(worn.getId()) || !plain(worn, worn.getId())) return;
        int ticks = respiteTicks(worn.getId());
        verify();
        if (player.getEquipment().getItems().get(Equipment.SLOT_POCKET) != worn) return;
        player.getEquipment().getItems().set(Equipment.SLOT_POCKET, null);
        player.getEquipment().refresh(Equipment.SLOT_POCKET);
        Native950MeleeGear.refreshLifeBonus(player);
        int added = Native950Gravestones.extend(player, ticks);
        player.sendMessage(added > 0
                ? "Your " + name(worn.getId()) + " crumbles, adding " + (added * 3 / 5) + " seconds to your gravestone."
                : "Your " + name(worn.getId()) + " crumbles, but your gravestone is already at its maximum.");
    }

    /** A display name only: a death plan must never fail because the cache cannot be read. */
    private static String name(int id) {
        try {
            ItemDefinitions definition = Native950CacheItems.definition(id);
            if (definition != null && definition.getName() != null) return definition.getName().toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException unavailable) { /* fall through to the generic name */ }
        return id == RESPITE_I ? "sign of respite i" : id == RESPITE_II ? "sign of respite ii"
                : id == RESPITE_III ? "sign of respite iii" : "sign";
    }

    // ------------------------------------------------------------------ the death-time plan

    /** What the protection effects would do to one death, computed before anything is consumed. */
    public static final class Plan {
        /** Extra kept items beyond the base three and the Protect Item prayer, already capped. */
        public final int extraKept;
        /** Extra gravestone ticks from a worn sign of respite. */
        public final int respiteTicks;
        /** The worn item-protection sign's equipment slot, or -1. */
        final int signSlot;
        /** The worn sign of respite's equipment slot, or -1. */
        final int respiteSlot;
        /** Backpack slots holding a credited portent of item protection. */
        final int[] portents;
        private final Item signItem, respiteItem;
        private final Item[] portentItems;
        private final String note;
        Plan(int extraKept, int respiteTicks, int signSlot, Item signItem, int respiteSlot, Item respiteItem,
             int[] portents, Item[] portentItems, String note) {
            this.extraKept = extraKept; this.respiteTicks = respiteTicks;
            this.signSlot = signSlot; this.signItem = signItem;
            this.respiteSlot = respiteSlot; this.respiteItem = respiteItem;
            this.portents = portents; this.portentItems = portentItems; this.note = note;
        }
        /** True when this death would consume the item in that worn slot, so it is neither kept nor escrowed. */
        public boolean consumesEquipment(int slot) { return slot >= 0 && (slot == signSlot || slot == respiteSlot); }
        public boolean consumesBackpack(int slot) { return contains(portents, slot); }
        public String note() { return note; }
        private static boolean contains(int[] slots, int slot) {
            for (int candidate : slots) if (candidate == slot) return true;
            return false;
        }
        /**
         * Removes the sign and the portents that actually raised the keep count, and only while they are
         * still the same instances. Wiki: "After death, this item will disappear and will not count towards
         * the 5 kept items." Called only when the extra kept items changed what the death seized.
         */
        void consumeProtection(Player player) {
            if (signSlot >= 0 && player.getEquipment().getItems().get(signSlot) == signItem)
                player.getEquipment().getItems().set(signSlot, null);
            for (int i = 0; i < portents.length; i++)
                if (player.getInventory().items.get(portents[i]) == portentItems[i])
                    player.getInventory().items.set(portents[i], null);
        }
        /** Removes the worn sign of respite. Called only once its seconds have reached a standing grave. */
        void consumeRespite(Player player) {
            if (respiteSlot >= 0 && player.getEquipment().getItems().get(respiteSlot) == respiteItem)
                player.getEquipment().getItems().set(respiteSlot, null);
        }
    }

    public static final Plan NOTHING = new Plan(0, 0, -1, null, -1, null, new int[0], new Item[0], "");

    public static Plan plan(Player player) { return plan(player, Utils.currentTimeMillis()); }

    static Plan plan(Player player, long now) {
        if (player == null || !player.isNative950()) return NOTHING;
        // r6 deathrules: in the Wilderness only the powder and the fury shark count (class javadoc).
        boolean wild = player.isCanPvp() || Native950Wilderness.contains(player);
        boolean graveless = player.isCanPvp() || Native950DeathRules.dangerous(player);
        boolean protectingItem = player.getPrayer().getPrayerpoints() > 0 && player.getPrayer().isProtectingItem();
        int base = Native950DeathLedger.keepCount(Native950DeathRules.skulledDeath(player), protectingItem);
        int room = Math.max(0, MAX_KEPT - base);
        List<Integer> backpack = new ArrayList<Integer>();
        List<Item> backpackItems = new ArrayList<Item>();
        StringBuilder note = new StringBuilder();
        int extra = 0, respite = 0, signSlot = -1, respiteSlot = -1;
        Item signItem = null, respiteItem = null;
        // All four signs and every god book share the pocket slot, so at most one worn sign applies.
        Item worn = player.getEquipment().getItems().get(Equipment.SLOT_POCKET);
        if (!wild && plain(worn, SIGN) && extra < room) {
            extra++; signSlot = Equipment.SLOT_POCKET; signItem = worn;
            note.append("sign of item protection (+1)");
        } else if (!graveless && worn != null && isRespiteSign(worn.getId()) && plain(worn, worn.getId())) {
            respite = respiteTicks(worn.getId());
            respiteSlot = Equipment.SLOT_POCKET; respiteItem = worn;
            note.append(name(worn.getId())).append(" (+").append(respite * 3 / 5).append("s grave)");
        }
        // Every carried portent stacks; each one that is credited is consumed and never escrowed.
        for (int slot = 0; !wild && slot < player.getInventory().items.getSize() && extra < room; slot++) {
            Item item = player.getInventory().items.get(slot);
            if (!plain(item, PORTENT)) continue;
            extra++;
            backpack.add(Integer.valueOf(slot)); backpackItems.add(item);
            if (note.length() > 0) note.append(", ");
            note.append("portent of item protection (+1)");
        }
        if (protectingItem && powderActive(player, now) && extra < room) {
            extra++;
            if (note.length() > 0) note.append(", ");
            note.append("powder of item protection (+1)");
        }
        if (furyActive(player, now) && extra < room) {
            extra++;
            if (note.length() > 0) note.append(", ");
            note.append("fury shark (+1)");
        }
        if (protectingItem && !wild && extra < room && Native950InventionPerks.rank(player, Native950InventionPerks.HOARDING) > 0) { // BIG8 invention: Hoarding
            extra++;
            if (note.length() > 0) note.append(", ");
            note.append("Hoarding perk (+1)");
        }
        return new Plan(extra, respite, signSlot, signItem, respiteSlot, respiteItem,
                unbox(backpack), backpackItems.toArray(new Item[0]), note.toString());
    }

    private static int[] unbox(List<Integer> source) {
        int[] out = new int[source.size()];
        for (int i = 0; i < out.length; i++) out[i] = source.get(i).intValue();
        return out;
    }

    // ------------------------------------------------------------------ cache identity

    /** Wiki "God book": "If the player loses the book, it will lose all its remaining charges." */
    public static boolean isGodBook(int id) {
        return com.rs.game.player.content.items.PrayerBooks.isGodBook(id, true);
    }

    private static Object verified;

    public static synchronized void verify() {
        if (verified == Cache.STORE && verified != null) return;
        Native950GravestoneTiers.verifyCacheBindings();
        expect(SIGN, "Sign of item protection", Equipment.SLOT_POCKET, false, 1, "Wear");
        expect(PORTENT, "Portent of item protection", -1, false, -1, null);
        expect(POWDER, "Powder of item protection", -1, true, 0, "Scatter");
        expect(DAMAGE_POWDER, "Powder of protection", -1, true, 0, "Scatter");
        expect(FURY_SHARK, "Fury shark", -1, false, 0, "Eat");
        expect(RESPITE_I, "Sign of respite I", Equipment.SLOT_POCKET, false, 1, "Wear");
        expect(RESPITE_II, "Sign of respite II", Equipment.SLOT_POCKET, false, 1, "Wear");
        expect(RESPITE_III, "Sign of respite III", Equipment.SLOT_POCKET, false, 1, "Wear");
        // Every complete god book must still publish "Check charge", which is what makes the wiki's
        // "God books will also lose charge when retrieved from gravestones" a rule this tree can apply.
        for (int book : com.rs.game.player.content.items.PrayerBooks.BOOKS)
            expect(book + 1, null, Equipment.SLOT_POCKET, false, 2, "Check charge");
        verified = Cache.STORE;
    }

    private static void expect(int id, String name, int equipSlot, boolean stackable, int option, String label) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null || !d.loaded || d.certTemplateId != -1 || d.lendTemplateId != -1 || d.bindTemplateId != -1
                || d.shardTemplateId != -1 || d.isStackable() != stackable || d.equipSlot != equipSlot
                || (name != null && !name.equals(d.getName())))
            throw new IllegalStateException("Unsupported 950 death-protection identity " + id + " (" + (d == null ? "missing" : d.getName()) + ")");
        if (option >= 0) {
            String[] options = d.inventoryOptions;
            if (options == null || option >= options.length || !label.equals(options[option]))
                throw new IllegalStateException("950 item " + id + " no longer publishes " + label + " at inventory option "
                        + (option + 1) + ": " + Arrays.toString(options));
        }
    }
}

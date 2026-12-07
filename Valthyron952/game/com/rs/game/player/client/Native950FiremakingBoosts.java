package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.utils.Utils;
import java.util.HashMap;
import java.util.Map;

/**
 * Firemaking modifiers from the current RS3 wiki (26 Sep 2026 wiki pass; raw pages in temp/fmcook/wiki):
 *
 * <ul>
 *   <li><b>Brawling gloves (Firemaking)</b> 13851: +50 %, calculated before every other boost; "up to 1,277
 *       charges ... a charge is used each time experience is gained from standard Firemaking training. Once all
 *       the charges have been used, the gloves disintegrate." The charges left live on the worn item
 *       ({@link Item#getCharges()}, persisted per item by {@link Native950ItemState}); a fresh pair (charges 0)
 *       has all 1,277 - the wiki's "depending on the player's level when obtaining" is not modelled.</li>
 *   <li><b>Dwarven army axe</b> 21340: "Every action listed below will grant 3 more experience when the axe is
 *       wielded or carried in the inventory. This is added to the base experience" - normal and oak logs,
 *       lit on the ground or added to a bonfire (<i>Bonfire#Firemaking boost</i> lists the axe).</li>
 *   <li><b>Crystal tinderbox</b> 32637/32638: quintuple fire-spirit chance; "When it spawns a fire spirit, it
 *       loses 3.57% charge ... lasting 28 uses", then "degrades back to the crystal tool seed". The 950 cache
 *       gives the used tinderbox {@code param 3385 = 5600} (100.00 %) and {@code 3382 = 32208} (the seed), so a
 *       spirit costs 200 of 5600. The Fired up set's "chance of not losing a charge" is unpublished and not
 *       modelled; the native elevated Prifddinas city uses half the usual charge.</li>
 *   <li><b>Brooch of the Gods</b> 50462/50464 (pocket): fire-spirit rewards x1.2 and the portable brazier's
 *       log-saving chance doubled (10 % -&gt; 20 %).</li>
 *   <li><b>Gnomish firelighters "Strike"</b> (<i>Gnomish firelighters</i>, <i>Firelighter buff</i>): consumes the
 *       firelighter for a 5-minute buff, extendable to 60 minutes, that auto-collects fire spirits and raises
 *       their rewards by 30 % (with the brooch, 50 %). The remaining online time is saved in feature tag 181 and resumes at login.</li>
 *   <li><b>Light sources</b>: the backpack "Light" on candles, torches, lanterns and the mining helmet
 *       ({@link Native950LightSources}).</li>
 *   <li><b>Reborn phoenix</b> (NPC 21092): "7% chance to burn 2 logs at once when using bonfires (including
 *       portable braziers ...)".</li>
 * </ul>
 *
 * Every item id is checked against its 950 cache name before it counts.
 */
public final class Native950FiremakingBoosts {
    private Native950FiremakingBoosts() { }

    public static final int RING_OF_FIRE = 13659, FLAME_GLOVES = 13660, BRAWLING_GLOVES = 13851, DWARVEN_ARMY_AXE = 21340;
    public static final int BRAWLING_CHARGES = 1277;
    public static final int CRYSTAL_TINDERBOX = 32637, CRYSTAL_TINDERBOX_USED = 32638, AUGMENTED_CRYSTAL_TINDERBOX = 39657,
            CRYSTAL_TOOL_SEED = 32208;
    /** 3.57 % of the used tinderbox's cached 5600 (param 3385): 28 spirits, as the wiki says. */
    public static final int CRYSTAL_CHARGE_PER_SPIRIT = 200, CRYSTAL_FULL_CHARGE_DEFAULT = 5600;
    public static final int BROOCH_OF_THE_GODS = 50462, BROOCH_OF_THE_GODS_WORN = 50464;
    public static final int[] FIRELIGHTERS = {7329, 7330, 7331, 10326, 10327};
    /** Firelighter buff: five minutes a strike, capped at sixty (Gnomish firelighters). */
    public static final int FIRELIGHTER_TICKS = 500, FIRELIGHTER_MAX_TICKS = 6000;
    /** Buff-bar struct of the firelighter buff (wiki Firelighter buff id 6957). */
    public static final int FIRELIGHTER_BUFF = 6957;
    public static final int REBORN_PHOENIX = 21092, REBORN_PHOENIX_CHANCE_PERCENT = 7;
    private static final String FIRELIGHTER_UNTIL = "native950.firemaking.firelighterUntil";

    private static final Map<Integer, String> NAMES = new HashMap<Integer, String>();
    static {
        NAMES.put(RING_OF_FIRE, "Ring of fire"); NAMES.put(FLAME_GLOVES, "Flame gloves");
        NAMES.put(BRAWLING_GLOVES, "Brawling gloves (Firemaking)"); NAMES.put(DWARVEN_ARMY_AXE, "Dwarven army axe");
        NAMES.put(CRYSTAL_TINDERBOX, "Crystal tinderbox"); NAMES.put(CRYSTAL_TINDERBOX_USED, "Crystal tinderbox");
        NAMES.put(AUGMENTED_CRYSTAL_TINDERBOX, "Augmented crystal tinderbox"); NAMES.put(CRYSTAL_TOOL_SEED, "Crystal tool seed");
        NAMES.put(BROOCH_OF_THE_GODS, "Brooch of the Gods"); NAMES.put(BROOCH_OF_THE_GODS_WORN, "Brooch of the Gods");
        NAMES.put(7329, "Red firelighter"); NAMES.put(7330, "Green firelighter"); NAMES.put(7331, "Blue firelighter");
        NAMES.put(10326, "Purple firelighter"); NAMES.put(10327, "White firelighter");
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<Integer, Boolean>();

    /** True when this id is still the item the wiki names in the running cache. */
    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        String expected = NAMES.get(id);
        boolean ok;
        try {
            ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
            ok = expected != null && def != null && expected.equals(def.getName());
        } catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }
    private static boolean worn(Player p, int slot, int id) {
        if (p == null || p.getEquipment() == null) return false;
        Item item = p.getEquipment().getItem(slot);
        return item != null && item.getId() == id && named(id);
    }

    // ------------------------------------------------------------------ experience

    /** Dwarven army axe: +3 base experience on normal and oak logs, wielded or carried. */
    public static double dwarvenArmyAxe(Player p, Log log) {
        if (p == null || log == null || (log.getLogId() != 1511 && log.getLogId() != 1521) || !named(DWARVEN_ARMY_AXE)) return 0;
        boolean wielded = p.getEquipment() != null && p.getEquipment().getWeaponId() == DWARVEN_ARMY_AXE;
        boolean carried = p.getInventory() != null && p.getInventory().containsItem(DWARVEN_ARMY_AXE, 1);
        return wielded || carried ? 3 : 0;
    }

    /** Brawling gloves charges still available on the worn pair (0 when none are worn). */
    public static int brawlingCharges(Player p) {
        return !worn(p,Equipment.SLOT_HANDS,BRAWLING_GLOVES)?0:Native950ProductionGloves.left(p.getEquipment().getItem(Equipment.SLOT_HANDS));
    }

    /** The shared per-pair lifecycle preserves consolidated charges and exact item identity. */
    public static void spendBrawlingCharge(Player p) {
        Native950ProductionGloves.consume(p,com.rs.game.player.Skills.FIREMAKING,1);
    }

    // ------------------------------------------------------------------ fire-spirit modifiers

    /** Brooch of the Gods in the pocket slot (either the tradeable or the worn-untradeable id). */
    public static boolean brooch(Player p) {
        return worn(p, Equipment.SLOT_POCKET, BROOCH_OF_THE_GODS) || worn(p, Equipment.SLOT_POCKET, BROOCH_OF_THE_GODS_WORN);
    }

    /** Fire-spirit reward multiplier: +20 % brooch, +30 % firelighter buff, additive (Fire spirit, Firelighter buff). */
    public static double spiritRewardMultiplier(Player p) {
        return 1 + (brooch(p) ? 0.2 : 0) + (firelighterActive(p) ? 0.3 : 0);
    }

    /** Wielded crystal tinderbox of any kind: quintuple spirit chance (Crystal tinderbox, Augmented crystal tinderbox). */
    public static boolean crystalTinderbox(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        int weapon = p.getEquipment().getWeaponId();
        return named(weapon) && (weapon == AUGMENTED_CRYSTAL_TINDERBOX || (weapon == CRYSTAL_TINDERBOX || weapon == CRYSTAL_TINDERBOX_USED) && crystalCharge(p)>=0);
    }

    /** Charge left on the wielded unaugmented crystal tinderbox, out of the cache's 5600; -1 when none is wielded. */
    public static int crystalCharge(Player p) {
        return Native950FiremakingTinderbox.remaining(Native950FiremakingTinderbox.active(p));
    }
    static int crystalFullCharge() {
        try {
            int full = ItemDefinitions.getItemDefinitions(CRYSTAL_TINDERBOX_USED).getCSOpcode(3385, CRYSTAL_FULL_CHARGE_DEFAULT);
            return full > 0 ? full : CRYSTAL_FULL_CHARGE_DEFAULT;
        } catch (RuntimeException unavailable) { return CRYSTAL_FULL_CHARGE_DEFAULT; }
    }

    /** A spirit emerged while an unaugmented crystal tinderbox was wielded: it loses 3.57 % charge. */
    public static void degradeCrystalTinderbox(Player p) {
        Native950FiremakingTinderbox.spend(p);
    }

    // ------------------------------------------------------------------ firelighter buff

    public static boolean isFirelighter(int id) {
        for (int f : FIRELIGHTERS) if (f == id) return named(id);
        return false;
    }
    /** Exact remaining online milliseconds; checkpoints pause this duration while logged out. */
    static long firelighterMillis(Player p, long now) {
        Object until = p == null ? null : p.getTemporaryAttributtes().get(FIRELIGHTER_UNTIL);
        if (!(until instanceof Long)) return 0;
        return Math.max(0L,Math.min(FIRELIGHTER_MAX_TICKS * 600L,(Long)until - now));
    }
    /** Round up only for display: striking/checkpointing never loses fractions of a game tick. */
    public static int firelighterTicks(Player p) {
        return (int)((firelighterMillis(p,Utils.currentTimeMillis()) + 599L) / 600L);
    }
    public static boolean firelighterActive(Player p) { return firelighterTicks(p) > 0; }

    static void restoreFirelighter(Player p, long millis, long now) {
        if (p == null) return;
        if (millis <= 0 || millis > FIRELIGHTER_MAX_TICKS * 600L) {
            forgetFirelighter(p);
            return;
        }
        p.getTemporaryAttributtes().put(FIRELIGHTER_UNTIL,Long.valueOf(now + millis));
    }

    /** "Strike": consumes this selected firelighter for five minutes, capped at sixty minutes. */
    public static boolean strike(Player p, int slot, int itemId) {
        if (p == null || !isFirelighter(itemId)) return false;
        long now = Utils.currentTimeMillis(), left = firelighterMillis(p,now);
        long added = FIRELIGHTER_TICKS * 600L;
        if (left + added > FIRELIGHTER_MAX_TICKS * 600L) {
            p.getPackets().sendGameMessage("Your firelighter buff cannot last any longer than 60 minutes.");
            return true;
        }
        if (!Native950Skilling.exchangeSlot(p,slot,itemId,1,new Item[0])) return true;
        restoreFirelighter(p,left + added,now);
        publishFirelighter(p);
        p.getPackets().sendGameMessage("You strike the firelighter. Fire spirits will be caught automatically for the next "
                + ((left + added + 59999L) / 60000L) + " minutes.");
        return true;
    }
    /** The session calls this before its buff bar mounts; publish on the following engine tick. */
    public static void pushRestoredFirelighter(final Player p) { Native950FiremakingIncense.pushRestored(p); Native950FiremakingBeacons.pushRestored(p); // SKILLS15: incense burns and loaded beacons restored at login and after death
        if (!firelighterActive(p)) return;
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
            @Override public void run() { if (p.isActive() && !p.hasFinished()) publishFirelighter(p); }
        });
    }
    private static void publishFirelighter(final Player p) {
        final Object expiry = p.getTemporaryAttributtes().get(FIRELIGHTER_UNTIL);
        int ticks = firelighterTicks(p);
        if (!(expiry instanceof Long) || ticks <= 0) { forgetFirelighter(p); return; }
        Native950BuffBar.show(p,FIRELIGHTER_BUFF,ticks);
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
            @Override public void run() {
                if (!expiry.equals(p.getTemporaryAttributtes().get(FIRELIGHTER_UNTIL))) return;
                if (firelighterActive(p)) publishFirelighter(p);
                else forgetFirelighter(p);
            }
        },ticks);
    }
    /** Test and post-checkpoint logout cleanup. Expiry removes the real buff-bar entry too. */
    public static void forgetFirelighter(Player p) {
        if (p == null) return;
        p.getTemporaryAttributtes().remove(FIRELIGHTER_UNTIL);
        Native950BuffBar.clear(p,FIRELIGHTER_BUFF);
    }

    // ------------------------------------------------------------------ familiars

    /** An active Reborn phoenix familiar (NPC 21092, pinned by the Summoning catalogue). */
    public static boolean rebornPhoenix(Player p) {
        if (p == null || !p.isNative950()) return false;
        try {
            int pouch = Native950Familiars.snapshot(p)[0];
            Native950Familiars.Profile profile = pouch == 0 ? null : Native950Familiars.profile(pouch);
            return profile != null && profile.npcId == REBORN_PHOENIX;
        } catch (RuntimeException unavailable) { return false; }
    }
    /** The 7 % roll for a second log; {@code roll} is 0..99. */
    public static boolean doubleLog(Player p, int roll) { return rebornPhoenix(p) && roll < REBORN_PHOENIX_CHANCE_PERCENT; }

    // ------------------------------------------------------------------ item options

    /** Backpack options this skill owns beyond "Light": firelighter Strike, portable brazier Deploy/Extend, checks. */
    public static boolean handlesItem(int itemId, String option) {
        if (option == null) return false; if (Native950FiremakingIncense.handles(itemId, option)) return true; // SKILLS15: incense Light / Overload
        if (Native950LightSources.handles(itemId, option)) return true;
        if ("Strike".equalsIgnoreCase(option)) return isFirelighter(itemId);
        if ("Deploy".equalsIgnoreCase(option) || "Extend existing".equalsIgnoreCase(option))
            return itemId == Native950PortableBrazier.ITEM && Native950PortableBrazier.available();
        if ("Check charges".equalsIgnoreCase(option))
            return (itemId == BRAWLING_GLOVES || itemId == CRYSTAL_TINDERBOX || itemId == CRYSTAL_TINDERBOX_USED) && named(itemId);
        return false;
    }
    public static boolean item(Player p, int slot, int itemId, String option) {
        if (!handlesItem(itemId, option)) return false; if (Native950FiremakingIncense.handles(itemId, option)) return Native950FiremakingIncense.item(p, slot, itemId, option);
        if (Native950LightSources.handles(itemId, option)) return Native950LightSources.item(p, slot, itemId, option); // SKILLS15: Light or Extinguish
        if ("Strike".equalsIgnoreCase(option)) return strike(p, slot, itemId);
        if ("Deploy".equalsIgnoreCase(option)) return Native950PortableBrazier.deploy(p);
        if ("Extend existing".equalsIgnoreCase(option)) return Native950PortableBrazier.extend(p);
        Item held = p.getInventory().getItem(slot);
        int charges = held == null ? 0 : held.getCharges();
        if (itemId == BRAWLING_GLOVES)
            p.getPackets().sendGameMessage("Your gloves have " + Native950ProductionGloves.left(held)
                    + " charges left.");
        else {
            int full = crystalFullCharge();
            int left = itemId == CRYSTAL_TINDERBOX || charges <= 0 || charges > full ? full : charges;
            p.getPackets().sendGameMessage("Your crystal tinderbox has " + String.format("%.2f", left * 100.0 / full) + "% charge remaining.");
        }
        return true;
    }
}

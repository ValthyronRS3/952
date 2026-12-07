package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import java.util.Map;

/**
 * Stream death (#7): the single safe-death policy point and the pure gravestone degradation
 * arithmetic. Every rule states its source; values are the RS3 wiki's, never OSRS.
 *
 * <h2>Safe deaths ({@link #safeDeathReason})</h2>
 * A safe death keeps every carried item, writes nothing to escrow and places no gravestone.
 * The sources, in the order consulted:
 * <ol>
 * <li>Not a native 950 character: the legacy manager owns that path (engine rule).</li>
 * <li>A reserved Daemonheim chamber: wiki "Dungeoneering", section Death: "All items are
 *     retained except for carried gatestones" (gatestones are not native content).</li>
 * <li>The Lumbridge guided tutorial while ACTIVE (feature tag 12): a guided-content safe area,
 *     modelled on wiki "Death (mechanic)": "If a player dies whilst participating in a safe
 *     minigame, the player will retain all items". The tutorial-to-safe-area mapping is an
 *     engine decision, stated as such.</li>
 * <li>A controller declaring safe death: either it implements {@link SafeDeath}, or the legacy
 *     {@code "safedeath"} temporary attribute the 910 boss controllers set before calling
 *     {@code Player.sendDeath}. No native minigame sets either yet; this is the extension point
 *     for wiki "safe minigames".</li>
 * <li>No durable save store bound to the session: escrow could not be persisted (engine rule).</li>
 * <li>The unheard first-death warning: wiki "Death's office": "Players also appear here when they
 *     die for the first time, in which case Death provides a short tutorial explaining death
 *     mechanics"; the first death is that tutorial and keeps everything (user-approved).
 *     <b>Round 4:</b> the tutorial is now actually delivered - the death sends the character to
 *     Death's office so the conversation that clears this gate can happen. See
 *     {@link #owesFirstDeathWarning}.</li>
 * <li>The 72-hour new-character window: an Valthyron (910) engine rule the user approved in the
 *     existing escrow design. NO RS3 wiki citation exists for it (searched "Death (mechanic)",
 *     "Death", "Death's office", "Free death events"); it is kept as approved and labelled local.</li>
 * </ol>
 * Wilderness/PvP is roadmap #30 and is NOT a safe death here: the current behaviour (escrow with
 * the skulled keep count of zero, no gravestone) is preserved unchanged. r6 deathrules replaced that
 * behaviour with the wiki's (Native950DeathRules): a skull counts only in the dangerous Wilderness, where a
 * skulled death drops the unprotected items instead of escrowing them.
 *
 * <h2>Gravestone degradation ({@link #degradePercent}, {@link #chargesLost}, {@link #augmentedDrainUnits})</h2>
 * Wiki "Death (mechanic)", section Gravestone: "Any degradable items retrieved from gravestones
 * without being protected will degrade by a set amount, 10% for level 90 equipment and 20% for
 * lesser level equipment, while any augmented items not protected will drain two hours' worth of
 * divine charge"; "an item with 3% charge will only lose 3% instead of 20%"; "An augmented item
 * that uses 1 charge/second will be drained by 7,200 charges". "Retrieving degradable or augmented
 * equipment from Death will result in no degradation or divine charge drained."
 */
public final class Native950DeathPolicy {
    /** A native controller that keeps every item on death implements this. */
    public interface SafeDeath { }
    public static final int LEVEL_90_PERCENT = 10, LESSER_PERCENT = 20, LEVEL_90 = 90;
    /** Two hours of divine charge at the item's own drain rate, in seconds. */
    public static final int AUGMENTED_DRAIN_SECONDS = 7200;
    static final long FREE_MILLIS = 72L * 60 * 60 * 1000;
    static final String SAFE_AREA = "Your items have been kept in this safe area.";
    /**
     * The first death keeps the whole loadout AND is the moment Death explains why (wiki
     * "Death (mechanic)": "Death's realm is accessed when new players die for the first time").
     * Round 4: the character is now actually taken to him, so the message says "now" and names what
     * changes next time; before, it pointed at a City of Um conversation the player had no reason
     * to seek out and, in practice, could never be prompted to have.
     */
    static final String FIRST_DEATH =
            "Safe death: your first death keeps everything you carry. Speak to Death now - your next death will cost you.";
    private Native950DeathPolicy() { }

    public static boolean isSafeDeath(Player player) {
        return safeDeathReason(player, com.rs.utils.Utils.currentTimeMillis()) != null;
    }

    /** The message a safe death reports, or null when the death is not safe. */
    static String safeDeathReason(Player player, long now) {
        if (player == null || !player.isNative950()) return "Your items have been kept.";
        if (Native950HousingScene.isInside(player)) return SAFE_AREA;
        if (Native950WarsRetreat.inRetreat(player)) return SAFE_AREA;
        if (Native950Dungeoneering.inAnyRoom(player)) return "Your dungeon items have been kept.";
        Native950Tutorial.State tutorial = Native950Tutorial.read(player);
        if (tutorial != null && tutorial.status == Native950Tutorial.ACTIVE) return "Your items have been kept during the guided tutorial.";
        Controller controller = player.getControlerManager().getControler();
        if (controller instanceof SafeDeath || player.getTemporaryAttributtes().get("safedeath") != null)
            return SAFE_AREA;
        String boss = Native950BossHooks.safeDeath(player); if (boss != null) return boss; // BOSSES C0 H29: a boss module's safe death (practice mode, safe arenas)
        if (!Native950DeathLedger.durable(player)) return "Your items have been kept.";
        boolean warned;
        try { warned = Native950DeathLedger.warned(player); }
        catch (IllegalArgumentException invalid) { return null; } // the ledger reports its own repair state
        if (!warned) return FIRST_DEATH;
        long created = player.getCreationDate();
        if (created <= 0 || now < created || now - created < FREE_MILLIS)
            return "Your items have been kept during your new-character free-death period.";
        return null;
    }

    /**
     * True when the ONLY thing making this character's death safe is Death's unheard first-death
     * warning, so this death is the retail first-death tutorial and owes them the office.
     *
     * <p>Wiki "Death (mechanic)", section Death's office: "Death's realm is accessed when new
     * players die for the first time. Death will explain the death process, item losses, and
     * gravestones." Before round 4 the warning was a gate with no door: {@code warned} is set only
     * by {@link Native950DeathLedger#acknowledge}, whose only caller is Death's own conversation,
     * and the office opened only for a character who had already lost items - which the warning
     * itself prevented. Every death was therefore the first death, for ever. The gates before the
     * warning in {@link #safeDeathReason} are checked in the same order here, because a death made
     * safe by Daemonheim, the guided tutorial or a safe-death controller is not the tutorial and
     * must not drag the character out of that content.
     *
     * <p>A session with no durable save store is excluded: the acknowledgement could not be
     * persisted, so the office would reopen on every death of every session.
     */
    public static boolean owesFirstDeathWarning(Player player) {
        if (player == null || !player.isNative950()) return false;
        if (Native950HousingScene.isInside(player)) return false;
        if (Native950WarsRetreat.inRetreat(player)) return false;
        if (Native950Dungeoneering.inAnyRoom(player)) return false;
        Native950Tutorial.State tutorial = Native950Tutorial.read(player);
        if (tutorial != null && tutorial.status == Native950Tutorial.ACTIVE) return false;
        Controller controller = player.getControlerManager().getControler();
        if (controller instanceof SafeDeath || player.getTemporaryAttributtes().get("safedeath") != null) return false;
        if (Native950BossHooks.safeDeath(player) != null) return false; // BOSSES C0 H29: a boss safe death is not the first-death tutorial
        if (!Native950DeathLedger.durable(player)) return false;
        try { return !Native950DeathLedger.warned(player); }
        catch (IllegalArgumentException invalid) { return false; } // the ledger reports its own repair state
    }

    /** Wiki "level 90 equipment": the highest skill level the item's own cache requirements name. */
    public static int tier(ItemDefinitions definition) {
        if (definition == null) return 0;
        Map<Integer, Integer> requirements = Native950EquipmentTypes.requirements(definition);
        int tier = 0;
        if (requirements != null) for (int level : requirements.values()) tier = Math.max(tier, level);
        return tier;
    }

    public static int degradePercent(int tier) { return tier >= LEVEL_90 ? LEVEL_90_PERCENT : LESSER_PERCENT; }

    /**
     * Wiki "Death (mechanic)" #Gravestone: "Death's deal reduces the amount of degradation by 50% on the
     * next death." Halving the percentage halves the charges lost at every charge level, including the
     * "an item with 3% charge will only lose 3%" floor, because {@link #chargesLost} still clamps to what
     * remains.
     */
    public static int degradePercent(int tier, boolean deathsDeal) {
        int percent = degradePercent(tier);
        return deathsDeal ? percent / 2 : percent;
    }

    /** Charges lost on retrieval: the wiki percentage of maximum, never more than remain. */
    public static int chargesLost(int maxCharges, int chargesLeft, int percent) {
        if (maxCharges < 1 || chargesLeft < 0 || chargesLeft > maxCharges || percent < 0 || percent > 100)
            throw new IllegalArgumentException("Invalid degradation input");
        long lost = ((long) maxCharges * percent + 99) / 100; // ceiling, like ChargesManagerNew.useCharge
        return (int) Math.min(lost, chargesLeft);
    }

    public static ChargesData degraded(ChargesData data, int tier) { return degraded(data, tier, false); }

    public static ChargesData degraded(ChargesData data, int tier, boolean deathsDeal) {
        int lost = chargesLost(data.getMaxCharges(), data.getChargesLeft(), degradePercent(tier, deathsDeal));
        return new ChargesData(data.getOrignalId(), data.getWornId(), data.getBrokenId(), data.getMaxCharges(), data.getChargesLeft() - lost);
    }

    /** Charge-pack units drained for one augmented item: two hours at its rate, never below zero balance. */
    public static long augmentedDrainUnits(double chargesPerSecond, long balanceUnits) {
        if (!(chargesPerSecond >= 0) || Double.isInfinite(chargesPerSecond) || balanceUnits < 0)
            throw new IllegalArgumentException("Invalid drain input");
        double units = chargesPerSecond * AUGMENTED_DRAIN_SECONDS * Native950ChargePack.UNIT;
        if (units >= Long.MAX_VALUE) return balanceUnits;
        return Math.min(balanceUnits, Math.round(units));
    }
}

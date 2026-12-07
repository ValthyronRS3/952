package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Arc contracts (RS3 wiki <i>Contract</i>): Sojobo (23031) on Waiko, Hubbub (23035, 91+ Fishing, fishing only) on
 * Whale's Maw and Ling (23033, 90+ Slayer, acolytes of Seiryu only) on Aminishi, each [Talk to, -, Contract, Get scroll
 * from].
 *
 * <p>A contract is one row of the wiki's tables that this port can complete on a named island: a quantity drawn from
 * the wiki range, a bulk reward on hand-in of 150 chimes (375 for the collect contracts), the row's XP per resource
 * times the quantity and, for acolyte contracts, the tier's Slayer points. "Sometimes, contracts will also reward one
 * to two taijitu" - ASSUMPTION: 1 in 4, one or two. The resources gathered are kept. Three contracts a day, +1 per
 * Waiko Reward Shop tier (max 7); a reroll costs 1, then 10 chimes per contract completed today (halved, except the
 * 1-chime reroll, by the Sojobo contract guru unlock).
 *
 * <p>Progress: kills of acolytes (23069-23076) count through the module's NPC-death hook; resource contracts count the
 * target item arriving in the backpack while the player is skilling in the Arc (checked every tick against the last
 * count seen), which is how the wiki's "gather N" contracts read to a player and covers resources other native skills
 * produce (bamboo, fish, tortle bowls, bundles, chippings). Uncharted-isle-only rows are not offered: no voyage lands
 * on an uncharted isle in this port.
 */
final class Native950ArcContracts {
    static final int SOJOBO = 23031, LING = 23033, HUBBUB = 23035, CONTRACT_ITEM = 37730;
    static final int COMBAT_BOARD = 104119, TOGGLE_BOARD = 104120, TOGGLE_A = 105184, TOGGLE_B = 105185;
    static final int GIVER_SOJOBO = 1, GIVER_LING = 2, GIVER_HUBBUB = 3;
    static final int KIND_GATHER = 1, KIND_SLAY = 2;

    /** One contract row (named-island rows of the wiki table). */
    static final class Kind {
        final int index; final String verb, noun; final int[] items; final int skill, level, min, max, chimes; final double xpEach; final boolean slay;
        Kind(int index, String verb, String noun, int skill, int level, int min, int max, double xpEach, int chimes, boolean slay, int... items) {
            this.index = index; this.verb = verb; this.noun = noun; this.skill = skill; this.level = level; this.min = min; this.max = max;
            this.xpEach = xpEach; this.chimes = chimes; this.slay = slay; this.items = items;
        }
    }

    static final int[] BERRIES = {38627, 38628, 38629, 38630, 38631, 38632, 38633, 38634, 38635, 38636, 38637, 38638, 38639, 38640, 38641, 38642};
    static final int[] MUSHROOMS = {38723, 38724, 38725, 38726, 38727, 38728, 38729, 38730, 38731, 38732, 38733, 38734, 38735, 38736, 38737, 38738};
    static final int[] ACOLYTES = {23069, 23070, 23071, 23072, 23073, 23074, 23075, 23076};

    static final Kind[] KINDS = {
            new Kind(0, "Chop", "bamboo", Skills.WOODCUTTING, 90, 35, 95, 360, 150, false, 37770),
            new Kind(1, "Cook", "fish oil", Skills.COOKING, 91, 12, 40, 935, 150, false, 37734),
            new Kind(2, "Craft", "tortle shell bowls", Skills.CRAFTING, 91, 12, 40, 935, 150, false, 37745),
            new Kind(3, "Divine", "negative energy", Skills.DIVINATION, 90, 35, 95, 290, 150, false, 38617),
            new Kind(4, "Divine", "positive energy", Skills.DIVINATION, 90, 35, 95, 290, 150, false, 38612),
            new Kind(5, "Fish", "raw seerfish", Skills.FISHING, 91, 35, 95, 290, 150, false, 37764),
            new Kind(6, "Fish", "raw sillago", Skills.FISHING, 92, 35, 95, 290, 150, false, 37766),
            new Kind(7, "Fish", "raw tarpon", Skills.FISHING, 90, 35, 95, 290, 150, false, 37762),
            new Kind(8, "Fletch", "bundles of bamboo", Skills.FLETCHING, 96, 12, 40, 935, 150, false, 37744),
            new Kind(9, "Forage", "berries", Skills.FARMING, 86, 35, 95, 120, 150, false, BERRIES),
            new Kind(10, "Forage", "mushrooms", Skills.FARMING, 90, 35, 95, 120, 150, false, MUSHROOMS),
            new Kind(11, "Hunt", "shell chippings", Skills.HUNTER, 90, 35, 95, 360, 150, false, 37776),
            new Kind(12, "Mine", "sea salt", Skills.MINING, 90, 35, 95, 360, 150, false, 37772),
            new Kind(13, "Slay", "acolytes of Seiryu", Skills.SLAYER, 90, 35, 100, 740, 150, true),
            // uncharted-isle rows (reachable now that voyages land on an uncharted isle)
            new Kind(14, "Chop", "golden bamboo", Skills.WOODCUTTING, 96, 35, 95, 360, 150, false, 37771),
            new Kind(15, "Cook", "wobbegong oil", Skills.COOKING, 96, 12, 40, 935, 150, false, 37739),
            new Kind(16, "Craft", "shiny tortle shell bowls", Skills.CRAFTING, 92, 12, 40, 935, 150, false, 37746),
            new Kind(17, "Divine", "ancestral energy", Skills.DIVINATION, 95, 35, 95, 360, 150, false, 38622),
            new Kind(18, "Fish", "raw wobbegong", Skills.FISHING, 96, 35, 95, 360, 150, false, 37768),
            new Kind(19, "Hunt", "shiny shell chippings", Skills.HUNTER, 96, 35, 95, 360, 150, false, 37777),
            new Kind(20, "Mine", "alaea sea salt", Skills.MINING, 97, 35, 95, 360, 150, false, 37773),
            new Kind(21, "Slice", "mushrooms", Skills.COOKING, 86, 12, 40, 360, 150, false, 37760),
            new Kind(22, "Collect", "driftwood", Skills.FARMING, 1, 5, 15, 0, 375, false, 37759),
            new Kind(23, "Collect", "sea shells", Skills.FARMING, 1, 5, 15, 0, 375, false, 38602),
            // PASS 2: the uncharted isles' combat contracts (XP per kill to the combat board's skill; a quarter to
            // Constitution) and contract-only features (wiki Contract tables, "Appears with charted ... off": yes).
            new Kind(24, "Defeat", "crassians", Skills.ATTACK, 1, 21, 65, 630, 150, false),
            new Kind(25, "Defeat", "Death Lotus", Skills.ATTACK, 1, 11, 42, 990, 150, false),
            new Kind(26, "Defeat", "Eastern soldiers", Skills.ATTACK, 1, 14, 46, 900, 150, false),
            new Kind(27, "Defeat", "ghosts", Skills.ATTACK, 1, 14, 49, 900, 150, false),
            new Kind(28, "Defeat", "Gu", Skills.ATTACK, 1, 11, 38, 990, 150, false),
            new Kind(29, "Defeat", "jellyfish", Skills.ATTACK, 1, 17, 65, 630, 150, false),
            new Kind(30, "Defeat", "scorpions", Skills.ATTACK, 1, 17, 65, 630, 150, false),
            new Kind(31, "Defeat", "seasingers", Skills.ATTACK, 1, 11, 42, 990, 150, false),
            new Kind(32, "Defeat", "skeletons", Skills.ATTACK, 1, 13, 49, 900, 150, false),
            new Kind(33, "Defeat", "Skulls mercenaries", Skills.ATTACK, 1, 14, 49, 900, 150, false),
            new Kind(34, "Defeat", "zombies", Skills.ATTACK, 1, 26, 98, 450, 150, false),
            new Kind(35, "Cleanse", "herb burners", Skills.HERBLORE, 1, 4, 11, 1050, 150, false),
            new Kind(36, "Crack", "safes", Skills.THIEVING, 1, 4, 11, 1050, 150, false),
            new Kind(37, "Hatch", "eggs", Skills.FARMING, 1, 4, 11, 350, 150, false),
            new Kind(38, "Light", "braziers", Skills.FIREMAKING, 1, 4, 11, 1050, 150, false),
            new Kind(39, "Repair", "wooden tortems", Skills.CONSTRUCTION, 92, 4, 11, 1050, 150, false),
            new Kind(40, "Sacrifice", "kelp at ritual circles", Skills.RUNECRAFTING, 1, 4, 11, 1050, 150, false),
            new Kind(41, "Strike", "Summoning gongs", Skills.SUMMONING, 1, 4, 11, 1050, 150, false),
            new Kind(42, "Worship", "shrines", Skills.PRAYER, 1, 4, 11, 1050, 150, false),
    };

    /** PASS 2: the inhabitant camp a combat contract counts (kinds 24-34), or null. */
    static Native950ArcInhabitants.Camp killCamp(int kind) {
        switch (kind) {
            case 24: return Native950ArcInhabitants.Camp.CRASSIANS; case 25: return Native950ArcInhabitants.Camp.DEATH_LOTUS;
            case 26: return Native950ArcInhabitants.Camp.EASTERN_SOLDIERS; case 27: return Native950ArcInhabitants.Camp.GHOSTS;
            case 28: return Native950ArcInhabitants.Camp.GU; case 29: return Native950ArcInhabitants.Camp.JELLYFISH;
            case 30: return Native950ArcInhabitants.Camp.SCORPIONS; case 31: return Native950ArcInhabitants.Camp.SEASINGERS;
            case 32: return Native950ArcInhabitants.Camp.SKELETONS; case 33: return Native950ArcInhabitants.Camp.SKULLS;
            case 34: return Native950ArcInhabitants.Camp.ZOMBIES; default: return null;
        }
    }

    /** PASS 2: the contract-only feature object a skilling contract uses (kinds 35-42), or -1. */
    static int featureObject(int kind) {
        switch (kind) {
            case 35: return Native950ArcIsleFeatures.HERB_BURNER; case 36: return Native950ArcIsleFeatures.SAFE;
            case 37: return Native950ArcIsleFeatures.NEST; case 38: return Native950ArcIsleFeatures.BRAZIER;
            case 39: return Native950ArcIsleFeatures.TORTEM; case 40: return Native950ArcIsleFeatures.RITUAL_CIRCLE;
            case 41: return Native950ArcIsleFeatures.GONG; case 42: return Native950ArcIsleFeatures.SHRINE;
            default: return -1;
        }
    }

    /** PASS 2: one unit of progress on the active contract when it is {@code kind}; true when counted. */
    static boolean progress(Player p, int kind) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.contractGiver == 0 || s.contractKind != kind || s.contractProgress >= s.contractRequired) return false;
        s.contractProgress++; s.save(p);
        if (s.contractProgress == s.contractRequired) p.sendMessage("<col=00ff00>Your contract is complete. Return to " + npcName(giverNpc(s.contractGiver)) + ".");
        return true;
    }
    static final int[] HUBBUB_KINDS = {5, 6, 18}, LING_KINDS = {13};

    /** Backpack count of the contract's items last seen (per player, not saved). */
    private static final WeakHashMap<Player, Long> SEEN = new WeakHashMap<>();

    private Native950ArcContracts() { }

    static boolean isGiver(int id) { return id == SOJOBO || id == LING || id == HUBBUB; }
    static int[] objectIds() { return new int[]{COMBAT_BOARD, TOGGLE_BOARD}; }
    static int[] itemIds() { return new int[]{CONTRACT_ITEM}; }
    static int giverNpc(int giver) { return giver == GIVER_LING ? LING : giver == GIVER_HUBBUB ? HUBBUB : SOJOBO; }
    static int giverOf(int npc) { return npc == LING ? GIVER_LING : npc == HUBBUB ? GIVER_HUBBUB : GIVER_SOJOBO; }

    /** The tier's Slayer points for an acolyte contract of {@code count} (wiki: 35-41 2, 42-55 3, 56-69 4, 70-83 6, 84-97 7, 98-100 8). */
    static int slayerPoints(int count) { return count <= 41 ? 2 : count <= 55 ? 3 : count <= 69 ? 4 : count <= 83 ? 6 : count <= 97 ? 7 : 8; }

    /** Reroll price: 1 with none completed today, otherwise 10 per contract completed (halved by the guru unlock). */
    static int rerollCost(Native950ArcState s) {
        if (s.contractsToday <= 0) return 1;
        int cost = 10 * Math.min(s.contractsToday, 6);
        return s.unlocked(Native950ArcState.UNLOCK_GURU) ? cost / 2 : cost;
    }

    static List<Kind> offers(Player p, int giver) {
        List<Kind> out = new ArrayList<>();
        int[] allowed = giver == GIVER_LING ? LING_KINDS : giver == GIVER_HUBBUB ? HUBBUB_KINDS : null;
        for (Kind k : KINDS) {
            if (allowed != null) { boolean ok = false; for (int a : allowed) ok |= a == k.index; if (!ok) continue; }
            if (p.getSkills().getLevelForXp(k.skill) < k.level) continue;
            out.add(k);
        }
        return out;
    }

    /** The wiki's "Appears with charted island contracts toggled off" column. */
    static boolean unchartedRow(int index) {
        if (index >= 24 && index <= 42) return true; // PASS 2: every uncharted combat and contract-only feature row
        switch (index) { case 8: case 10: case 14: case 15: case 16: case 17: case 18: case 19: case 20: case 21: return true; default: return false; }
    }

    static String describe(Native950ArcState s) {
        if (s.contractGiver == 0) return "No active contract.";
        Kind k = KINDS[Math.max(0, Math.min(KINDS.length - 1, s.contractKind))];
        return "Contract: " + k.verb + " " + s.contractRequired + " " + k.noun + " (" + Math.min(s.contractProgress, s.contractRequired) + " done) for "
                + npcName(giverNpc(s.contractGiver)) + ".";
    }

    static String npcName(int id) { return id == LING ? "Ling" : id == HUBBUB ? "Hubbub" : "Sojobo"; }

    // ------------------------------------------------------------------ giving and handing in

    /** Draws a new contract from this giver; null (with a message) when none is possible. */
    static String assign(Player p, int giver, java.util.function.IntUnaryOperator rolls) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.contractGiver != 0) return "You already have a contract: " + describe(s);
        if (s.contractsToday >= s.contractsPerDay()) return "You have completed all " + s.contractsPerDay() + " of today's contracts. Come back after the daily reset.";
        if (giver == GIVER_HUBBUB && p.getSkills().getLevelForXp(Skills.FISHING) < 91) return "Hubbub only gives contracts to fishers of level 91 or more.";
        if (giver == GIVER_LING && p.getSkills().getLevelForXp(Skills.SLAYER) < 90) return "Ling only gives contracts to slayers of level 90 or more.";
        List<Kind> list = offers(p, giver);
        if (s.unchartedOnly) {
            list.removeIf(k -> !unchartedRow(k.index));
            if (list.isEmpty()) return "Your contract board is set to uncharted islands only, and " + npcName(giverNpc(giver)) + " has no such contract for you. Toggle the board behind Sojobo.";
        }
        if (list.isEmpty()) return "You don't have the skills for any of " + npcName(giverNpc(giver)) + "'s contracts yet.";
        Kind k = list.get(rolls.applyAsInt(list.size()));
        int count = k.min + rolls.applyAsInt(k.max - k.min + 1);
        s.contractGiver = giver; s.contractKind = k.index; s.contractRequired = count; s.contractProgress = 0;
        s.contractSkill = k.skill; s.contractXp = k.xpEach * count; s.contractChimes = k.chimes; s.contractTarget = k.slay ? slayerPoints(count) : 0;
        if (killCamp(k.index) != null) {
            // PASS 2: "Players can choose between Attack, Strength, Ranged, Magic, Defence, and Constitution experience
            // gained for completing combat contracts at the contract board"; the Constitution figure is a quarter.
            int[] skills = {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.RANGE, Skills.MAGIC, Skills.HITPOINTS};
            s.contractSkill = skills[Math.max(0, Math.min(5, s.combatSkill))];
            if (s.contractSkill == Skills.HITPOINTS) s.contractXp = k.xpEach * count / 4;
        }
        s.save(p);
        SEEN.remove(p);
        return null;
    }

    /** Hands in a finished contract; returns the message to show. */
    static String handIn(Player p, int giver, java.util.function.IntUnaryOperator rolls) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.contractGiver == 0) return null;
        if (s.contractGiver != giver) return "Your contract is for " + npcName(giverNpc(s.contractGiver)) + ".";
        if (s.contractProgress < s.contractRequired) return describe(s);
        Kind k = KINDS[s.contractKind];
        int taijitu = rolls.applyAsInt(4) == 0 ? 1 + rolls.applyAsInt(2) : 0;
        s.chimes += s.contractChimes; s.taijitu += taijitu; s.contractsToday++;
        double xp = s.contractXp; int skill = s.contractSkill; int points = k.slay ? s.contractTarget : 0; int chimes = s.contractChimes;
        s.contractGiver = 0; s.contractKind = 0; s.contractRequired = 0; s.contractProgress = 0; s.contractXp = 0; s.contractChimes = 0; s.contractTarget = 0;
        s.save(p);
        p.getSkills().addXp(skill, xp);
        if (points > 0) p.getNative950Slayer().grantPoints(points);
        if (p.getInventory().containsItem(CONTRACT_ITEM, 1)) Native950Skilling.consumeItem(p, CONTRACT_ITEM, 1);
        return "Contract complete! You receive " + chimes + " chimes" + (taijitu > 0 ? ", " + taijitu + " taijitu" : "")
                + (points > 0 ? ", " + points + " Slayer points" : "") + (xp > 0 ? " and " + String.format("%,.0f", xp) + " " + Skills.SKILL_NAME[skill] + " XP." : ".");
    }

    static String reroll(Player p, int giver, java.util.function.IntUnaryOperator rolls) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.contractGiver == 0) return "You have no contract to reroll.";
        int cost = rerollCost(s);
        if (s.chimes < cost) return "A reroll costs " + cost + " chimes.";
        s.chimes -= cost; s.contractGiver = 0; s.save(p);
        String refused = assign(p, giver, rolls);
        if (refused != null) { Native950ArcState back = Native950ArcState.get(p); back.chimes += cost; back.save(p); return refused; }
        return "For " + cost + " chimes you get a new contract. " + describe(Native950ArcState.get(p));
    }

    static void interact(Player p, NPC n, String label) {
        int giver = giverOf(n.getId());
        if ("Get scroll from".equalsIgnoreCase(label)) { scroll(p); return; }
        java.util.function.IntUnaryOperator rolls = Native950ArcGathering.random;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ArcState s = Native950ArcState.get(p);
            if (s.contractGiver == giver && s.contractProgress >= s.contractRequired)
                return steps(say(n.getId(), "Good work. Here is what we agreed."), act(() -> steps(box(handIn(p, giver, rolls)))));
            if (s.contractGiver != 0)
                return steps(say(n.getId(), describe(s)),
                        menu("Select an option", labels("Reroll it (" + rerollCost(s) + " chimes).", "I'll get on with it."),
                                steps(act(() -> steps(box(reroll(p, giver, rolls))))), steps(END)));
            return steps(say(n.getId(), "Looking for work? I have contracts for those with the skills."),
                    menu("Select an option", labels("Give me a contract.", "Not right now."),
                            steps(act(() -> { String refused = assign(p, giver, rolls); return steps(box(refused != null ? refused : describe(Native950ArcState.get(p)))); })),
                            steps(END)));
        }, () -> p.withinDistance(n, 4) && !n.hasFinished()));
    }

    static void scroll(Player p) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.contractGiver == 0) { p.sendMessage("You have no active contract."); return; }
        if (p.getInventory().containsItem(CONTRACT_ITEM, 1)) { p.sendMessage("You already have your contract scroll."); return; }
        if (!Native950Skilling.giveItem(p, CONTRACT_ITEM, 1)) p.sendMessage("You need a free backpack space.");
    }

    static boolean handlesItem(int id, String option) { return id == CONTRACT_ITEM && "Read".equalsIgnoreCase(option); }
    static void useItem(Player p, int slot, int id, String option) { p.sendMessage(describe(Native950ArcState.get(p))); }

    // ------------------------------------------------------------------ boards

    static boolean acceptsObject(WorldObject o, int option) {
        return (o.getId() == COMBAT_BOARD || o.getId() == TOGGLE_BOARD) && option == 1;
    }

    static void useObject(Player p, WorldObject o, int option) {
        Native950ArcState s = Native950ArcState.get(p);
        if (o.getId() == TOGGLE_BOARD) {
            s.unchartedOnly = !s.unchartedOnly; s.save(p);
            p.sendMessage(s.unchartedOnly ? "You will now only receive contracts for the uncharted islands." : "You will now receive contracts for both charted and uncharted islands.");
            return;
        }
        int[] skills = {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.RANGE, Skills.MAGIC, Skills.HITPOINTS};
        s.combatSkill = (s.combatSkill + 1) % skills.length; s.save(p);
        p.sendMessage("Combat contracts will now reward " + Skills.SKILL_NAME[skills[s.combatSkill]] + " experience.");
    }

    // ------------------------------------------------------------------ progress

    /** Direct gather notifications are not used: progress is observed (see {@link #tick}). Kept as a stable seam. */
    static void gathered(Player p, int item, int amount) { }

    static void onKill(Player killer, NPC n) {
        if (killer == null || n == null) return;
        Native950ArcInhabitants.Camp camp = Native950ArcInhabitants.Camp.of(n.getId());
        if (camp != null) { // PASS 2: an uncharted combat contract
            Native950ArcState st = Native950ArcState.get(killer);
            if (st.contractGiver != 0 && killCamp(st.contractKind) == camp) progress(killer, st.contractKind);
            return;
        }

        boolean acolyte = false; for (int id : ACOLYTES) acolyte |= id == n.getId();
        if (!acolyte) return;
        Native950ArcState s = Native950ArcState.get(killer);
        if (s.contractGiver == 0 || !KINDS[s.contractKind].slay || s.contractProgress >= s.contractRequired) return;
        s.contractProgress++; s.save(killer);
        if (s.contractProgress == s.contractRequired) killer.sendMessage("<col=00ff00>Your contract is complete. Return to " + npcName(giverNpc(s.contractGiver)) + ".");
    }

    /** Collect contracts count items picked up (no skilling action runs while taking ground items). */
    static boolean collect(Native950ArcState s) { return s.contractKind == 22 || s.contractKind == 23; }

    static long held(Player p, int[] items) {
        long n = 0;
        for (int id : items) { n += p.getInventory().getAmountOf(id); int note = Native950ArcMerchants.noted(id); if (note > 0) n += p.getInventory().getAmountOf(note); }
        return n;
    }

    /** Once per tick: target items that arrived while the player was skilling in the Arc count towards the contract. */
    static void tick(Player p) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.contractGiver == 0 || KINDS[s.contractKind].slay) { SEEN.remove(p); return; }
        long now = held(p, KINDS[s.contractKind].items);
        Long before = SEEN.put(p, now);
        if (before == null || now <= before || s.contractProgress >= s.contractRequired) return;
        if (!(Native950ArcTravel.inArc(p) || Native950ArcUncharted.visit(p) != null) || p.getActionManager().getAction() == null && !collect(s)) return;
        s.contractProgress = (int) Math.min(s.contractRequired, s.contractProgress + (now - before));
        s.save(p);
        if (s.contractProgress == s.contractRequired) p.sendMessage("<col=00ff00>Your contract is complete. Return to " + npcName(giverNpc(s.contractGiver)) + ".");
    }
}

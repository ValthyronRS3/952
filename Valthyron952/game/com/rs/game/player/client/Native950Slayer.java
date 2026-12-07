package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Native Slayer: retail master tables, cache-authoritative task families and wiki Slayer XP/levels.
 *
 * <p>A task is a 950 cache Slayer category (NPC definition param 50, named by enum 1563), not an
 * English monster-name list, so every creature id the cache puts in a family credits the task. The
 * assignment weights, amounts and requirements come from {@code Module:Slayer assignments/*} and the
 * per-kill base XP and level gates from each monster's {@code {{Infobox Monster}}}; all of it is
 * loaded and bounds-checked by {@link Native950SlayerAssets}.
 */
public final class Native950Slayer {
    private Native950Slayer() { }
    public static final String TASK = "slayerTask", REMAINING = "slayerRemaining", MASTER = "slayerMaster",
            COMPLETED = "slayerCompleted", STREAK = "slayerStreak", POINTS = "slayerPoints";
    /** Retail Slayer Rewards prices ([[Slayer Rewards]] stock table). */
    public static final int CANCEL_COST = 30, BLOCK_COST = 100, PREFER_COST = 100, EXTEND_COST = 30, XP_COST = 400;
    /** [[Slayer Rewards]] "Extend task": +20 % of the initial amount, once. */
    static final int EXTEND_PERCENT = 20;

    public static Native950SlayerAssets.Master master(int npcId) {
        Native950SlayerAssets.Master master = Native950SlayerAssets.master(npcId);
        return master != null && master.enabled ? master : null;
    }

    public static void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Slayer requires selected950 cache");
        String unverified = Native950SlayerAssets.firstUnverified();
        if (unverified != null) throw new IllegalStateException("Unavailable950 Slayer cache pin " + unverified);
        for (Native950SlayerAssets.Master master : Native950SlayerAssets.masters().values()) {
            if (!master.enabled) continue;
            int id = master.npcId;
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            // npccombat (round 6): a master a pinned wiki table places (Jacquelyn 27734, Lumbridge) is
            // a verified 950 identity even though the 910 comparison cannot speak for it.
            if (raw == null || !Native950PlacedIdentities.admitted(id)
                    || !verifiedMaster(id, NPCDefinitions.decodeStrict947(id, raw, null)))
                throw new IllegalStateException("Unavailable950 Slayer master " + id);
        }
        Native950DropCleaners.verifyCacheBindings();
    }

    public static boolean masterCandidate(int npcId) { return master(npcId) != null; }

    /** Population hook; callers still retain their normal current-cache identity and clear-tile gates. */
    public static boolean verifiedMaster(int npcId, NPCDefinitions definition) {
        Native950SlayerAssets.Master master = master(npcId);
        return master != null && definition != null && definition.decodeFailure == null
                && definition.transformTo == null && definition.models != null && definition.models.length > 0
                && definition.size >= 1 && definition.size <= 255
                && master.name.equalsIgnoreCase(definition.name)
                && !definition.hasOption("Attack")
                && hasMasterOption(definition);
    }
    static boolean isTalkOption(String option) {
        return "Talk to".equalsIgnoreCase(option) || "Talk-to".equalsIgnoreCase(option);
    }
    static boolean isAssignmentOption(String option) {
        return "Get task".equalsIgnoreCase(option) || "Get-task".equalsIgnoreCase(option) || "Assignment".equalsIgnoreCase(option);
    }
    private static boolean hasMasterOption(NPCDefinitions definition) {
        if (definition.menuOptions != null) for (String option : definition.menuOptions)
            if (isTalkOption(option) || isAssignmentOption(option)) return true;
        return false;
    }
    static boolean liveMaster(NPC npc) {
        if (npc == null || !npc.isNative950() || npc.hasFinished() || npc.isDead() || npc.isCantInteract()
                || !masterCandidate(npc.getId()) || Cache.STORE == null || !Cache.isFlatReadOnly()
                || !Native950PlacedIdentities.admitted(npc.getId())) return false;
        try {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(npc.getId() >>> 7, npc.getId() & 127);
            return raw != null && verifiedMaster(npc.getId(), NPCDefinitions.decodeStrict947(npc.getId(), raw, null));
        } catch (RuntimeException invalid) { return false; }
    }
    public static boolean handles(NPC npc, int option) {
        if (Native950SlayerStrykewyrms.handles(npc, option)) return true; // SKILLS11 slayer: strykewyrm mounds
        if (Native950SlayerFinishingBlows.handlesOption(npc, option)) return true; // SKILLS11P2 slayer: Salt / Cool off / Smash / Spray fungicide
        if (!liveMaster(npc)) return false;
        String label = npc.getNative950MenuOption(option);
        return isTalkOption(label) || isAssignmentOption(label) || "Rewards".equalsIgnoreCase(label);
    }
    /** Call after the normal visible-NPC, controller and route-arrival checks. */
    public static void interact(Player player, NPC npc, int option) {
        if (player != null && player.isNative950() && Native950SlayerStrykewyrms.handles(npc, option)) { // SKILLS11 slayer
            String refusal = Native950SlayerStrykewyrms.investigate(player, npc);
            if (refusal != null) player.sendMessage(refusal);
            return;
        }
        if (player != null && player.isNative950() && Native950SlayerFinishingBlows.handlesOption(npc, option)) { // SKILLS11P2 slayer
            Native950SlayerFinishingBlows.option(player, npc);
            return;
        }
        if (player == null || !player.isNative950() || !handles(npc, option) || !nearMaster(player, npc)) return;
        boolean quick = isAssignmentOption(npc.getNative950MenuOption(option));
        player.getDialogueManager().startDialogue(new Native950SlayerDialogue(npc, quick));
    }
    static boolean nearMaster(Player player, NPC npc) {
        return player != null && !player.hasFinished() && !player.isDead() && !player.isLocked()
                && npc != null && player.getPlane() == npc.getPlane() && player.withinDistance(npc, 3)
                && npc.getIndex() >= 0 && World.getNPCs().get(npc.getIndex()) == npc && liveMaster(npc);
    }

    /**
     * Cache categories a master may hand out: at least one creature of that family the shipped
     * placement tables put in the world and the combat catalogue admits, whose Slayer level the player
     * already meets. npccombat (round 6): a static index of the tables
     * ({@link Native950PlacedCreatureIndex}), no longer {@code World.getNPCs()} - that held only the
     * regions loaded since boot, so the pool depended on where players had walked.
     */
    static Set<Integer> populatedCategories(int slayerLevel) {
        return Native950PlacedCreatureIndex.populatedCategories(slayerLevel);
    }
    /** SKILLS11 slayer: the populated pool minus the rows this player's unlocks/quests/fire cape do not meet. */
    static Set<Integer> pool(Player player, Native950SlayerAssets.Master master, int slayerLevel) {
        Set<Integer> pool = new java.util.HashSet<>(populatedCategories(slayerLevel));
        pool.removeAll(Native950SlayerRequirements.locked(player, master));
        return pool;
    }

    /** Every retail row this master could roll for the player right now. */
    static List<Native950SlayerAssets.Assignment> eligible(Native950SlayerAssets.Master master, int slayerLevel,
            int combatLevel, Set<Integer> populatedCategories, Set<Integer> blocked) {
        List<Native950SlayerAssets.Assignment> result = new ArrayList<>();
        if (master == null || !master.enabled || populatedCategories == null
                || slayerLevel < master.slayerRequirement || combatLevel < master.combatRequirement) return result;
        for (Native950SlayerAssets.Assignment row : Native950SlayerAssets.assignments(master.npcId)) {
            if (row.weight <= 0 || slayerLevel < row.slayerRequirement || combatLevel < row.combatRequirement) continue;
            if (blocked != null && blocked.contains(row.categoryId)) continue;
            if (!populatedCategories.contains(row.categoryId)) continue;
            result.add(row);
        }
        return result;
    }

    /**
     * Weighted roll with the retail "prefer" second roll: a preferred category on either roll wins,
     * biased to the first ([[Slayer Rewards]] "Prefer task").
     */
    static boolean assign(State state, Native950SlayerAssets.Master master, int slayerLevel, int combatLevel,
            Set<Integer> populatedCategories, IntUnaryOperator random) {
        if (state == null || state.hasTask() || master == null) return false;
        List<Native950SlayerAssets.Assignment> rows =
                eligible(master, slayerLevel, combatLevel, populatedCategories, blockedFor(state, master));
        Native950SlayerAssets.Assignment chosen = roll(rows, random);
        if (chosen == null) return false;
        if (!ignoresLists(master) && !state.preferredSet().contains(chosen.categoryId)) { // SKILLS11P2 slayer: Mandrith
            Native950SlayerAssets.Assignment second = roll(rows, random);
            if (second != null && state.preferredSet().contains(second.categoryId)) chosen = second;
        }
        int amount = chosen.minAmount + boundedRandom(random, chosen.maxAmount - chosen.minAmount + 1);
        state.set(chosen.categoryId, master.npcId, amount);
        return true;
    }
    /** SKILLS11P2 slayer: Mandrith (6537). */
    public static final int MANDRITH = 6537;
    /**
     * [[Mandrith]]: "Unlike other Slayer Masters, Mandrith assigns tasks irrespective of whether the player
     * has blocked or preferred them" - his roll uses neither list.
     */
    static boolean ignoresLists(Native950SlayerAssets.Master master) { return master != null && master.npcId == MANDRITH; }
    static Set<Integer> blockedFor(State state, Native950SlayerAssets.Master master) {
        return ignoresLists(master) ? Collections.<Integer>emptySet() : state.blockedSet();
    }
    private static Native950SlayerAssets.Assignment roll(List<Native950SlayerAssets.Assignment> rows, IntUnaryOperator random) {
        int total = 0;
        for (Native950SlayerAssets.Assignment row : rows) total = Math.addExact(total, row.weight);
        if (total == 0) return null;
        int roll = boundedRandom(random, total);
        for (Native950SlayerAssets.Assignment row : rows) {
            if (roll < row.weight) return row;
            roll -= row.weight;
        }
        throw new IllegalStateException("Slayer weighted selection exhausted");
    }
    private static int boundedRandom(IntUnaryOperator random, int bound) {
        int value = random.applyAsInt(bound);
        if (value < 0 || value >= bound) throw new IllegalArgumentException("Slayer random value exceeds its bound");
        return value;
    }
    /**
     * npccombat (round 6): acceptance seam for the master's weighted roll; null (production) means
     * ThreadLocalRandom. The static pool made the roll's candidate list the whole placed world, so an
     * acceptance that needs one particular family pins the draw instead of emptying the world.
     */
    static volatile IntUnaryOperator rollSource;
    private static IntUnaryOperator threadRandom() {
        IntUnaryOperator source = rollSource;
        return source != null ? source : bound -> ThreadLocalRandom.current().nextInt(bound);
    }

    static String assign(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return "Please speak to the Slayer master nearby.";
        State state = player.getNative950Slayer();
        if (state.hasTask()) return state.description();
        Native950SlayerAssets.Master master = master(npc.getId());
        String refusal = masterRefusal(player, master);
        if (refusal != null) return refusal;
        int slayer = player.getSkills().getLevelForXp(Skills.SLAYER);
        int combat = player.getSkills().getCombatLevelWithSummoning();
        if (!assign(state, master, slayer, combat, pool(player, master, slayer), threadRandom()))
            return "I have no suitable creatures available in the currently populated world. Try Turael in Burthorpe.";
        Native950ArchaeologySlayerIntrospection.assigned(player, state); // BIG8P2 archaeology: Slayer Introspection relic
        Native950LeagueRelics.slayerAssigned(player, state);
        Native950LeaguesKaramja.slayer(player, master.npcId);
        return state.description();
    }
    static String masterRefusal(Player player, Native950SlayerAssets.Master master) {
        if (master == null) return "That Slayer master has no assignments for you.";
        int slayer = player.getSkills().getLevelForXp(Skills.SLAYER);
        int combat = player.getSkills().getCombatLevelWithSummoning();
        if (slayer < master.slayerRequirement || combat < master.combatRequirement)
            return "You need Slayer level " + master.slayerRequirement + " and combat level "
                    + master.combatRequirement + " to receive my assignments.";
        // The original Morvran dialogue also requires access to Prifddinas.
        if (master.npcId == 20112 && !player.hasAccessToPrifddinas())
            return "You need access to Prifddinas to receive Morvran's assignments.";
        return Native950SlayerRequirements.masterRefusal(player, master); // SKILLS11 slayer: master quest gate (native quests only)
    }

    /**
     * The two distinct assignments a Slayer VIP ticket (31187) buys; null when not near a master,
     * already assigned, refused, or fewer than two different families are eligible. The ticket is
     * consumed by the dialogue that presents the choice, never here.
     */
    static Native950SlayerAssets.Assignment[] ticketOffers(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return null;
        State state = player.getNative950Slayer();
        if (state.hasTask()) return null;
        Native950SlayerAssets.Master master = master(npc.getId());
        if (masterRefusal(player, master) != null) return null;
        int slayer = player.getSkills().getLevelForXp(Skills.SLAYER);
        int combat = player.getSkills().getCombatLevelWithSummoning();
        List<Native950SlayerAssets.Assignment> rows =
                eligible(master, slayer, combat, pool(player, master, slayer), blockedFor(state, master));
        Native950SlayerAssets.Assignment first = roll(rows, threadRandom());
        if (first == null) return null;
        for (int attempt = 0; attempt < 8; attempt++) {
            Native950SlayerAssets.Assignment second = roll(rows, threadRandom());
            if (second != null && second.categoryId != first.categoryId)
                return new Native950SlayerAssets.Assignment[] { first, second };
        }
        return null;
    }

    /**
     * SKILLS11P2 slayer: every assignment this master could roll for the player now (the Slayer master cape choice);
     * empty when not near the master, already assigned or refused.
     */
    static List<Native950SlayerAssets.Assignment> choosable(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return Collections.emptyList();
        State state = player.getNative950Slayer();
        if (state.hasTask()) return Collections.emptyList();
        Native950SlayerAssets.Master master = master(npc.getId());
        if (masterRefusal(player, master) != null) return Collections.emptyList();
        int slayer = player.getSkills().getLevelForXp(Skills.SLAYER);
        int combat = player.getSkills().getCombatLevelWithSummoning();
        return eligible(master, slayer, combat, pool(player, master, slayer), blockedFor(state, master));
    }

    /** Commits one of the two VIP offers; the caller consumes the ticket ([[Slayer VIP ticket]]). */
    static String assign(Player player, Native950SlayerAssets.Assignment chosen) {
        if (chosen == null) return "That assignment is no longer available.";
        State state = player.getNative950Slayer();
        if (state.hasTask()) return state.description();
        int amount = chosen.minAmount + boundedRandom(threadRandom(), chosen.maxAmount - chosen.minAmount + 1);
        state.set(chosen.categoryId, chosen.masterNpcId, amount);
        Native950ArchaeologySlayerIntrospection.assigned(player, state); // BIG8P2 archaeology: Slayer Introspection relic
        Native950LeagueRelics.slayerAssigned(player, state);
        Native950LeaguesKaramja.slayer(player, chosen.masterNpcId);
        return state.description();
    }

    /**
     * Turael/Spria replacement task: free, and it resets the completion streak to 0
     * ([[Slayer Masters]] Turael/Spria, [[Slayer points]]). Refused when the novice master would
     * normally assign that family themselves.
     */
    static String replaceTask(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return "Speak to a Slayer master nearby.";
        Native950SlayerAssets.Master master = master(npc.getId());
        if (master == null || !master.novice()) return "Only Turael and Spria will replace an assignment.";
        State state = player.getNative950Slayer();
        if (!state.hasTask()) return "You have no task to replace.";
        if (state.masterNpcId() == master.npcId) return "I will not replace an assignment I gave you myself.";
        if (Native950SlayerAssets.assignment(master.npcId, state.categoryId()) != null)
            return "I assign those myself, so I will not replace that assignment.";
        int slayer = player.getSkills().getLevelForXp(Skills.SLAYER);
        int combat = player.getSkills().getCombatLevelWithSummoning();
        State.Snapshot previous = state.snapshot();
        state.clearTask();
        if (!assign(state, master, slayer, combat, pool(player, master, slayer), threadRandom())) {
            state.restoreSnapshot(previous);
            return "I have no easier creatures available in the currently populated world.";
        }
        Native950SlayerHistory.ended(player, previous.categoryId, previous.extended);
        state.resetStreak();
        return state.description() + " Your task streak has been reset.";
    }

    /**
     * npccombat (round 6) development route {@code ;;nxt slayertask <categoryId> [amount]} (local
     * development connections only, like {@code ;;nxt level}): gives the player a task of that cache
     * family from the first enabled master who assigns it - Jacquelyn first - so a live tester can
     * check kill credit for one particular family without re-rolling a random master. It never
     * assigns a family no enabled master's retail table contains.
     */
    static String developmentTask(Player player, String[] parts) {
        if (player == null || parts == null || parts.length < 3) return "Usage: ;;nxt slayertask <categoryId> [amount]";
        int category, amount = -1;
        try { category = Integer.parseInt(parts[2]); if (parts.length > 3) amount = Integer.parseInt(parts[3]); }
        catch (NumberFormatException bad) { return "Usage: ;;nxt slayertask <categoryId> [amount]"; }
        Native950SlayerAssets.Assignment chosen = null;
        Native950SlayerAssets.Assignment jacquelyn = Native950SlayerAssets.assignment(27734, category);
        if (jacquelyn != null && master(27734) != null) chosen = jacquelyn;
        for (Native950SlayerAssets.Master master : Native950SlayerAssets.masters().values()) {
            if (chosen != null) break;
            if (master.enabled) chosen = Native950SlayerAssets.assignment(master.npcId, category);
        }
        if (chosen == null) return "No enabled Slayer master assigns category " + category + ".";
        int count = amount > 0 ? Math.min(amount, chosen.maxAmount) : chosen.minAmount;
        player.getNative950Slayer().set(category, chosen.masterNpcId, count);
        return player.getNative950Slayer().description() + " (from " + master(chosen.masterNpcId).name + ")";
    }

    static String cancelTask(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return "Speak to a Slayer master nearby.";
        State state = player.getNative950Slayer();
        if (!state.hasTask()) return "You have no task to cancel.";
        int endedCategory = state.categoryId(); boolean endedExtended = state.extended();
        if (!state.cancelForPoints()) return "Cancelling a task costs " + CANCEL_COST + " Slayer points.";
        Native950SlayerHistory.ended(player, endedCategory, endedExtended);
        return "Your task is cancelled for " + CANCEL_COST + " Slayer points. Your task streak is preserved.";
    }
    static String blockTask(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return "Speak to a Slayer master nearby.";
        State state = player.getNative950Slayer();
        if (!state.hasTask()) return "You have no task to block.";
        String name = categoryLabel(state.categoryId());
        int endedCategory = state.categoryId(); boolean endedExtended = state.extended();
        int slots = listSlots(player);
        boolean free = Native950LeagueRelics.assassinsInsight(player);
        int result = state.blockCurrent(slots, free);
        if (result == State.LIST_FULL) return listFull("block", slots);
        if (result == State.LIST_OK) Native950SlayerHistory.ended(player, endedCategory, endedExtended);
        if (result == State.LIST_DUPLICATE) return "That assignment is already blocked.";
        if (result == State.LIST_POOR) return "Blocking a task costs " + BLOCK_COST + " Slayer points.";
        return free ? "You block " + name + " for free and are given no new task."
                : "You block " + name + " for " + BLOCK_COST + " Slayer points and are given no new task.";
    }
    static String preferTask(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return "Speak to a Slayer master nearby.";
        State state = player.getNative950Slayer();
        if (!state.hasTask()) return "You have no task to prefer.";
        String name = categoryLabel(state.categoryId());
        int slots = listSlots(player);
        boolean free = Native950LeagueRelics.assassinsInsight(player);
        int result = state.preferCurrent(slots, free);
        if (result == State.LIST_FULL) return listFull("prefer", slots);
        if (result == State.LIST_DUPLICATE) return "That assignment is already preferred.";
        if (result == State.LIST_POOR) return "Preferring a task costs " + PREFER_COST + " Slayer points.";
        return free ? "You prefer " + name + " for free; it will be rolled twice as often."
                : "You prefer " + name + " for " + PREFER_COST + " Slayer points; it will be rolled twice as often.";
    }
    static String extendTask(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return "Speak to a Slayer master nearby.";
        State state = player.getNative950Slayer();
        if (!state.hasTask()) return "You have no task to extend.";
        if (Native950SlayerHistory.repeatOfExtended(player, state.categoryId()))
            return "You cannot extend a task that is the same as your previous task when that task was extended.";
        int added = state.extendCurrent();
        if (added == State.LIST_DUPLICATE) return "This assignment has already been extended.";
        if (added == State.LIST_POOR) return "Extending a task costs " + EXTEND_COST + " Slayer points.";
        return "Your assignment is extended by " + added + " kills for " + EXTEND_COST + " Slayer points. " + state.description();
    }

    /**
     * [[Slayer Rewards]] Block/Prefer: "a current maximum limit of 8 types of assignments ... one for every 50
     * quest points, up to a maximum of 400 quest points". Lists already over the limit are kept; only new
     * entries are refused.
     */
    static int listSlots(Player player) {
        java.util.function.ToIntFunction<Player> source = questPointSource;
        int points = source != null ? source.applyAsInt(player) : Native950QuestRegistry.questPoints(player);
        return Math.max(0, Math.min(Native950SlayerAssets.BLOCK_SLOTS, points / 50));
    }
    /** Acceptance seam (like {@link #rollSource}): null in production, where the quest registry answers. */
    static volatile java.util.function.ToIntFunction<Player> questPointSource;
    private static String listFull(String verb, int slots) {
        return slots == 0 ? "You need at least 50 quest points to " + verb + " an assignment (one slot per 50 quest points)."
                : "You may only " + verb + " " + slots + " assignment" + (slots == 1 ? "" : "s") + " at once (one per 50 quest points, up to 8).";
    }
    /** Assignment tab: removing a blocked or preferred assignment is free and refunds nothing. */
    static String unblock(Player player, NPC npc, int categoryId) {
        if (!nearMaster(player, npc)) return "Speak to a Slayer master nearby.";
        return player.getNative950Slayer().removeBlocked(categoryId)
                ? "You allow " + categoryLabel(categoryId) + " to be assigned again." : "That assignment is not blocked.";
    }
    static String unprefer(Player player, NPC npc, int categoryId) {
        if (!nearMaster(player, npc)) return "Speak to a Slayer master nearby.";
        return player.getNative950Slayer().removePreferred(categoryId)
                ? "You remove your preference for " + categoryLabel(categoryId) + "." : "That assignment is not preferred.";
    }

    /**
     * [[Slayer Rewards]] "Slayer XP" for 400 points: a level-scaled amount from 250 at level 1
     * to 10,000 from level 35. Values are the published breakdown table, indexed by level.
     */
    private static final int[] XP_REWARD = {0,
            250, 250, 250, 250, 250, 250, 290, 357, 432, 515,
            606, 706, 818, 940, 1076, 1225, 1390, 1572, 1773, 1995,
            2239, 2510, 2807, 3136, 3499, 3900, 4342, 4830, 5369, 5964,
            6620, 7344, 8143, 9026, 10000};
    static int purchasedExperience(int slayerLevel) {
        if (slayerLevel < 1) return XP_REWARD[1];
        return slayerLevel >= XP_REWARD.length ? XP_REWARD[XP_REWARD.length - 1] : XP_REWARD[slayerLevel];
    }
    static String buyExperience(Player player, NPC npc) {
        if (!nearMaster(player, npc)) return "Speak to a Slayer master nearby.";
        if (player.getSkills().getXp(Skills.SLAYER) >= Native950Save.MAX_XP) return "You have reached the Slayer XP limit.";
        int reward = purchasedExperience(player.getSkills().getLevelForXp(Skills.SLAYER));
        if (!player.getNative950Slayer().spend(XP_COST)) return "This reward costs " + XP_COST + " Slayer points.";
        player.getSkills().addXp(Skills.SLAYER, reward);
        return "You exchange " + XP_COST + " Slayer points for " + reward + " base Slayer XP.";
    }
    static int taskPoints(Native950SlayerAssets.Master master, int streak) {
        return master == null ? 0 : master.points(streak);
    }
    static String categoryLabel(int categoryId) {
        String name = Native950SlayerAssets.categoryName(categoryId);
        return name == null ? "that creature" : name;
    }

    /**
     * Read-only native attack gate: the wiki Slayer level for the creature, then the retail
     * protective equipment for its family ([[Slayer equipment]]).
     */
    public static String attackRefusal(Player player, NPC npc) {
        if (player == null || npc == null || !player.isNative950() || !npc.isNative950()) return null;
        Native950NpcCombatProfile profile = npc.getNative950CombatProfile();
        if (profile == null || profile.npcId != npc.getId()) return null;
        if(profile.npcId==24765)return Native950BTheMagister.slayerRefusal(player);
        int required = requiredLevel(profile.npcId, profile.name);
        if (player.getSkills().getLevelForXp(Skills.SLAYER) < required)
            return "You need Slayer level " + required + " to fight this creature.";
        return equipmentRefusal(player, profile.npcId);
    }
    /** Retail protective gear for the creature's family, or null when it needs none / is not worn. */
    static String equipmentRefusal(Player player, int npcId) {
        return Native950SlayerEquipment.refusal(player, npcId);
    }
    /** Retail finishing item for the creature's family, or null when it needs none / is carried. */
    static String finishingRefusal(Player player, int npcId) {
        Native950SlayerAssets.Monster monster = Native950SlayerAssets.monster(npcId);
        if (monster == null) return null;
        Native950SlayerAssets.Gear gear = Native950SlayerAssets.gear(monster.categoryId);
        if (gear == null || gear.finishing.length == 0) return null;
        return holds(player, gear.finishing) ? null : gear.message;
    }
    /** Worn, carried or belted - the modern shakers live on the tool belt. */
    static boolean holds(Player player, int[] itemIds) {
        if (player == null || itemIds.length == 0) return true;
        for (int id : itemIds) if (Native950Toolbelt.has(player, id)) return true;
        try {
            if (player.getEquipment() != null && player.getEquipment().containsOneItem(itemIds)) return true;
            return player.getInventory() != null && player.getInventory().containsOneItem(itemIds);
        } catch (RuntimeException unavailable) { return false; }
    }

    /** Documented Wiki requirements override stale legacy gates; inferred rows retain the fallback. */
    static int requiredLevel(int identitySafeNpcId, String cacheName) {
        int table = Native950SlayerAssets.slayerLevel(identitySafeNpcId);
        Native950SlayerAssets.Monster monster = Native950SlayerAssets.monster(identitySafeNpcId);
        if (table > 0 && (monster == null || (monster.xpSource.startsWith("wiki-")
                && !monster.xpSource.contains("category-min")))) return table;
        int legacy = com.rs.game.player.content.Combat.getSlayerLevelForNPC(identitySafeNpcId);
        return Math.max(1, Math.max(table, legacy));
    }

    /** Invoke once per committed death with the native melee damage-credit winner, never per hit. */
    public static void onDeath(Player player, NPC npc) {
        if (player == null || !player.isNative950() || player.hasFinished() || npc == null || !npc.isNative950()
                || !npc.isDead() || !npc.isNative950DeathVisible() || npc.hasFinished()
                || npc.getIndex() < 0 || World.getNPCs().get(npc.getIndex()) != npc) return;
        Native950SlayerStrykewyrms.died(npc); // SKILLS11 slayer: an emerged strykewyrm leaves after dying
        Native950SlayerMogres.died(npc); // SKILLS11P2 slayer: a lured mogre leaves after dying
        Native950SlayerMasks.killed(player, npc); // SKILLS11P2 slayer: Slayer mask kill count / extra XP
        creditTask(player,npc);
    }
    /** Object-completed boss encounters call through the rewards owner's one-use completion guard. */
    static void onBossCompletion(Player player,NPC npc,Native950BossBattle battle){
        if(player==null||!player.isNative950()||player.hasFinished()||npc==null||!npc.isNative950()||npc.hasFinished()
                ||npc.getIndex()<0||World.getNPCs().get(npc.getIndex())!=npc||!Native950BossRewards.claimSlayerCompletion(battle,npc,player))return;
        creditTask(player,npc);
    }
    private static void creditTask(Player player,NPC npc){        Native950NpcCombatProfile profile = npc.getNative950CombatProfile();
        State state = player.getNative950Slayer();
        if (profile == null || profile.npcId != npc.getId() || !state.hasTask()) return;
        // Combat checked equipment before launching the killing hit. Rechecking here loses
        // valid credit after the final arrow/bolt is consumed or equipment changes in flight.
        if (profile.npcId == 24765 ? Native950BTheMagister.slayerRefusal(player) != null
                : player.getSkills().getLevelForXp(Skills.SLAYER) < requiredLevel(profile.npcId, profile.name)) return;
        Native950SlayerAssets.Monster monster = Native950SlayerAssets.monster(profile.npcId);
        // npccombat (round 6): a family the task names through npccombat-slayer-credit-950.tsv counts
        // (an abyssal demon, family 42, credits the masters' "Abyssal demons" task 180).
        // SKILLS11 slayer: the wiki's |slayercat= lists also credit other tasks by creature id (Native950SlayerTaskCredit).
        if (monster == null || !(Native950SlayerAssets.credits(state.categoryId(), monster.categoryId)
                || Native950SlayerTaskCredit.credits(state.categoryId(), profile.npcId))) return;
        if (profile.npcId!=24765 && player.getSkills().getLevelForXp(Skills.SLAYER) < monster.slayerLevel) return;
        String finishing = Native950SlayerFinishingBlows.creditNeedsNoItem(profile.npcId) ? null // SKILLS11P2 slayer: finishing blows
                : finishingRefusal(player, profile.npcId);
        if (finishing != null) { player.sendMessage(finishing); return; }
        int taskCategory = state.categoryId(), taskMaster = state.masterNpcId(); boolean taskExtended = state.extended();
        // BIG8 invention: Trophy-taker's - 0 kills (XP still earned) or 2 kills, only while more than one kill remains.
        int trophy = Native950InventionCombatPerks.trophyKills(player, state.remaining());
        if (trophy == 0) { double xp0 = profile.npcId==24765?8000:monster.baseXp(); if (eliteCreature(player, profile.name)) xp0 *= 5; if (xp0 > 0) player.getSkills().addXp(Skills.SLAYER, xp0); return; }
        if (trophy == 2) state.killed(player, state.categoryId(), 0, 1);
        Kill result = state.killed(player, state.categoryId(), profile.npcId==24765?8000:monster.baseXp(),
                taskCount(state.categoryId(), profile.npcId)); // SKILLS11P2 slayer: abyssal beasts 2 / lords 5
        if (!result.matched) return;
        if (result.completed) { Native950SlayerHistory.ended(player, taskCategory, taskExtended); Native950AchievementEvents.slayerTaskCompleted(player,taskMaster); Native950Prifddinas.slayerTask(player,taskMaster,taskCategory); Native950LeaguesLumbridge.slayer(player,taskMaster); Native950LeaguesGlobal.slayer(player); }
        if (result.baseXp > 0) {
            double paid = eliteCreature(player, profile.name) ? result.baseXp * 5 : result.baseXp;
            player.getSkills().addXp(Skills.SLAYER, paid);
            Native950SkillingPets.experience(player,Skills.SLAYER,paid);
        }
        if (result.completed) player.sendMessage("You have finished your Slayer task. Speak to a Slayer master for another."
                + (result.points > 0 ? " You receive " + result.points + " Slayer points." : ""));
        else if (state.remaining() == 1 || state.remaining() == 5 || state.remaining() % 10 == 0)
            player.sendMessage(state.description());
    }

    /** SKILLS11P2 slayer: abyssal beast / lord ids (cache 2721; wiki infobox ids). */
    static final int[] ABYSSAL_BEASTS = {28781, 29351}, ABYSSAL_LORDS = {28783, 29353};
    static final int TASK_ABYSSAL_DEMONS = 180, TASK_DEMONS = 174;
    /**
     * How much one kill removes from the task. [[Abyssal beast]]: "When killed on an abyssal demons task or a
     * demon cluster task, each kill reduces the count by 2"; [[Abyssal lord]]: "... by 5. When killed on an
     * abyssal lords slayer assignment, each kill reduces the count by 1" ([[Mandrith]]: his individual beast/lord
     * assignments count one each). Every other kill counts 1.
     */
    /** Elite creatures already in the world. This port has no separate elite spawn table to multiply. */
    private static boolean eliteCreature(Player player, String name) {
        return Native950LeagueRelics.assassinsInsight(player) && name != null && name.toLowerCase(java.util.Locale.ROOT).contains("elite");
    }
    static int taskCount(int taskCategory, int npcId) {
        if (taskCategory != TASK_ABYSSAL_DEMONS && taskCategory != TASK_DEMONS) return 1;
        for (int id : ABYSSAL_BEASTS) if (id == npcId) return 2;
        for (int id : ABYSSAL_LORDS) if (id == npcId) return 5;
        return 1;
    }

    /** Enchanted gem 4155 and ring of slaying 13281 report the task through the bound inventory menu. */
    public static boolean handlesItem(int itemId, String option) {
        if (Native950SlayerTeleports.handlesItem(itemId, option)) return true; // SKILLS11 slayer: ring of slaying Rub, Slayer cape Teleport
        if (Native950SlayerMasks.handlesItem(itemId, option)) return true; // SKILLS11P2 slayer: mask Check kills
        return (itemId == 4155 || itemId == 13281) && option != null
                && ("Kills-left".equalsIgnoreCase(option) || "Activate".equalsIgnoreCase(option) || "Operate".equalsIgnoreCase(option));
    }
    public static void item(Player player, int itemId, String option) {
        if (player == null || !player.isNative950() || !handlesItem(itemId, option)) return;
        if (Native950SlayerTeleports.handlesItem(itemId, option)) { Native950SlayerTeleports.item(player, itemId, option); return; } // SKILLS11 slayer
        if (Native950SlayerMasks.handlesItem(itemId, option)) { Native950SlayerMasks.item(player, itemId, option); return; } // SKILLS11P2 slayer
        player.sendMessage(player.getNative950Slayer().description());
    }

    public static final class State {
        private int categoryId, masterNpcId, remaining, initialAmount, completed, streak, points;
        private boolean extended;
        private final Set<Integer> blocked = new TreeSet<>(), preferred = new TreeSet<>();
        static final int LIST_OK = 0, LIST_FULL = -1, LIST_DUPLICATE = -2, LIST_POOR = -3;
        public State() { }
        public boolean hasTask() { return categoryId > 0 && remaining > 0 && masterNpcId > 0; }
        public int remaining() { return remaining; }
        public int completed() { return completed; }
        public int streak() { return streak; }
        public int points() { return points; }
        public int categoryId() { return categoryId; }
        public int masterNpcId() { return masterNpcId; }
        public int initialAmount() { return initialAmount; }
        public boolean extended() { return extended; }
        public Set<Integer> blockedSet() { return Collections.unmodifiableSet(blocked); }
        public Set<Integer> preferredSet() { return Collections.unmodifiableSet(preferred); }
        public int[] blockedIds() { return toArray(blocked); }
        public int[] preferredIds() { return toArray(preferred); }
        private static int[] toArray(Set<Integer> source) {
            int[] result = new int[source.size()];
            int index = 0;
            for (int value : source) result[index++] = value;
            return result;
        }
        void set(int categoryId, int masterNpcId, int amount) {
            this.categoryId = categoryId; this.masterNpcId = masterNpcId;
            this.remaining = amount; this.initialAmount = amount; this.extended = false;
        }
        void clearTask() { categoryId = 0; remaining = 0; initialAmount = 0; extended = false; }
        void resetStreak() { streak = 0; }
        Snapshot snapshot() { return new Snapshot(categoryId, masterNpcId, remaining, initialAmount, extended, streak); }
        void restoreSnapshot(Snapshot previous) {
            categoryId = previous.categoryId; masterNpcId = previous.masterNpcId; remaining = previous.remaining;
            initialAmount = previous.initialAmount; extended = previous.extended; streak = previous.streak;
        }
        static final class Snapshot {
            final int categoryId, masterNpcId, remaining, initialAmount, streak;
            final boolean extended;
            Snapshot(int categoryId, int masterNpcId, int remaining, int initialAmount, boolean extended, int streak) {
                this.categoryId = categoryId; this.masterNpcId = masterNpcId; this.remaining = remaining;
                this.initialAmount = initialAmount; this.extended = extended; this.streak = streak;
            }
        }
        boolean spend(int cost) { if (cost < 1 || points < cost) return false; points -= cost; return true; }
        /** big8 arc: Slayer points paid by Ling's/Sojobo's acolyte contracts (capped like task points). */
        public void grantPoints(int n) { if (n > 0) points = (int) Math.min((long) Native950SlayerAssets.POINT_CAP, (long) points + n); }
        boolean cancelForPoints() {
            if (!hasTask() || !spend(CANCEL_COST)) return false;
            clearTask(); return true;
        }
        int blockCurrent() { return blockCurrent(Native950SlayerAssets.BLOCK_SLOTS); }
        int blockCurrent(int slots) { return blockCurrent(slots, false); }
        int blockCurrent(int slots, boolean free) {
            if (!hasTask()) return LIST_DUPLICATE;
            if (blocked.contains(categoryId)) return LIST_DUPLICATE;
            if (blocked.size() >= Math.min(slots, Native950SlayerAssets.BLOCK_SLOTS)) return LIST_FULL;
            if (!free && points < BLOCK_COST) return LIST_POOR;
            if (!free) spend(BLOCK_COST); blocked.add(categoryId); clearTask(); return LIST_OK;
        }
        int preferCurrent() { return preferCurrent(Native950SlayerAssets.BLOCK_SLOTS); }
        int preferCurrent(int slots) { return preferCurrent(slots, false); }
        int preferCurrent(int slots, boolean free) {
            if (!hasTask()) return LIST_DUPLICATE;
            if (preferred.contains(categoryId)) return LIST_DUPLICATE;
            if (preferred.size() >= Math.min(slots, Native950SlayerAssets.BLOCK_SLOTS)) return LIST_FULL;
            if (!free && points < PREFER_COST) return LIST_POOR;
            if (!free) spend(PREFER_COST); preferred.add(categoryId); return LIST_OK;
        }
        boolean removeBlocked(int id) { return blocked.remove(id); }
        boolean removePreferred(int id) { return preferred.remove(id); }
        /** Returns the added kills, or a LIST_* code. */
        int extendCurrent() {
            if (!hasTask() || extended) return LIST_DUPLICATE;
            if (points < EXTEND_COST) return LIST_POOR;
            int added = Math.max(1, initialAmount * EXTEND_PERCENT / 100);
            if (remaining + added > Native950SlayerAssets.MAX_AMOUNT) added = Native950SlayerAssets.MAX_AMOUNT - remaining;
            if (added <= 0) return LIST_DUPLICATE;
            spend(EXTEND_COST); remaining += added; extended = true; return added;
        }
        public String description() {
            if (!hasTask()) return "You have no Slayer task. Speak to a Slayer master for an assignment.";
            return "Your Slayer task is to kill " + remaining + " " + categoryLabel(categoryId) + ".";
        }
        public void writeSettings(Map<String, Integer> settings) {
            settings.put(TASK, hasTask() ? categoryId : 0);
            settings.put(REMAINING, hasTask() ? remaining : 0);
            settings.put(MASTER, masterNpcId);
            settings.put(COMPLETED, completed); settings.put(STREAK, streak); settings.put(POINTS, points);
        }
        /** Packet-free restoration. Invalid active tuples clear together; unrelated counters remain bounded. */
        public void restore(Map<String, Integer> settings) {
            clearTask(); masterNpcId = 0;
            completed = nonnegative(settings, COMPLETED); streak = Math.min(nonnegative(settings, STREAK), completed);
            points = Math.min(nonnegative(settings, POINTS), Native950SlayerAssets.POINT_CAP);
            Native950SlayerAssets.Master restoredMaster = Native950Slayer.master(nonnegative(settings, MASTER));
            if (restoredMaster == null) return;
            masterNpcId = restoredMaster.npcId;
            int category = nonnegative(settings, TASK);
            int count = nonnegative(settings, REMAINING);
            Native950SlayerAssets.Assignment row = Native950SlayerAssets.assignment(masterNpcId, category);
            if (row == null || count <= 0 || count > Native950SlayerAssets.MAX_AMOUNT) return;
            int cap = row.maxAmount + Math.max(1, row.maxAmount * EXTEND_PERCENT / 100);
            if (count > cap) return;
            categoryId = category; remaining = count;
            initialAmount = Math.min(count, row.maxAmount);
        }
        /** Version-5 skill-progress block: reward-shop lists and the extend bookkeeping. */
        public void restoreLists(int[] blockedIds, int[] preferredIds, int initial, boolean wasExtended) {
            blocked.clear(); preferred.clear();
            fill(blocked, blockedIds); fill(preferred, preferredIds);
            if (hasTask() && initial > 0 && initial <= Native950SlayerAssets.MAX_AMOUNT) initialAmount = initial;
            extended = hasTask() && wasExtended;
        }
        private static void fill(Set<Integer> target, int[] ids) {
            if (ids == null) return;
            for (int id : ids) {
                if (target.size() >= Native950SlayerAssets.BLOCK_SLOTS) break;
                if (Native950SlayerAssets.isCategory(id)) target.add(id);
            }
        }
        private static int nonnegative(Map<String, Integer> settings, String key) {
            Integer value = settings == null ? null : settings.get(key);
            return value == null || value < 0 ? 0 : value;
        }
        Kill killed(int killedCategory, double baseXp) { return killed(null, killedCategory, baseXp, 1); }
        /** SKILLS11P2 slayer: one kill that removes {@code count} from the task ({@link #taskCount}). */
        Kill killed(int killedCategory, double baseXp, int count) { return killed(null, killedCategory, baseXp, count); }
        Kill killed(Player player, int killedCategory, double baseXp, int count) {
            if (!hasTask() || killedCategory != categoryId || !(baseXp >= 0) || baseXp > 100000) return Kill.NONE;
            remaining -= Math.max(1, Math.min(count, remaining));
            int earned = 0;
            boolean finished = remaining == 0;
            if (finished) {
                Native950SlayerAssets.Master master = Native950Slayer.master(masterNpcId);
                clearTask();
                completed = increment(completed);
                if (master != null && !master.novice()) {
                    streak = increment(streak);
                    earned = master.points(streak) * Native950LeagueRelics.slayerPointsMultiplier(player);
                    // The retail cap is applied at award time: a task completed below it still pays in full.
                    earned = Math.min(earned, Math.max(0, Integer.MAX_VALUE - points));
                    points += earned;
                    if (points > Native950SlayerAssets.POINT_CAP) {
                        earned -= points - Native950SlayerAssets.POINT_CAP;
                        points = Native950SlayerAssets.POINT_CAP;
                    }
                }
            }
            return new Kill(true, finished, baseXp, earned);
        }
        private static int increment(int value) { return value == Integer.MAX_VALUE ? value : value + 1; }
    }
    static final class Kill {
        static final Kill NONE = new Kill(false, false, 0, 0);
        final boolean matched, completed;
        final double baseXp;
        final int points;
        Kill(boolean matched, boolean completed, double baseXp, int points) {
            this.matched = matched; this.completed = completed; this.baseXp = baseXp; this.points = points;
        }
    }
    static String tables() { return Native950SlayerAssets.describe(); }
}

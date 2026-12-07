package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/**
 * Current Vampyre Slayer on varbit 9655 (varp 2170 bits 0-1; cache started 1, completed 3).
 *
 * <p>Server stages: 0 not started; 1 Morgan asked for help (flag 1: Dr Harlow wants a beer first);
 * 2 Dr Harlow taught the player and handed over a stake and stake hammer (flag 1: Count Draynor has
 * been staked); 3 complete (flag 1: the combat lamp was delivered). Count Draynor is a private,
 * player-owned NPC on a quest-only combat profile; the kill is credited through the native combat
 * death chain and counts only when an ordinary stake is driven in with a stake hammer, otherwise his
 * dark magic regenerates him and he returns to the coffin.</p>
 */
public final class Native950VampyreSlayer {
    public static final int QUEST_KEY = 16, QUEST_DEFINITION = 258, QUEST_VARBIT = 9655, STARTED = 1, TAUGHT = 2, COMPLETE = 3, QUEST_POINTS = 3;
    public static final int MORGAN = 755, HARLOW = 756, BARTENDER = 733, COUNT = 9357;
    public static final int STAKE = 1549, HAMMER = 15417, GARLIC = 1550, BEER = 1917, LAMP = 41374, COINS = 995, BEER_PRICE = 2, LAMP_XP = 4825, LAMP_LEVEL = 10;
    /** Flag bit 1: at STARTED "Harlow asked for a beer", at TAUGHT "the count is slain", at COMPLETE "lamp delivered". */
    public static final int ASKED_BEER = 1, SLAIN = 1, REWARDED = 1;
    /** Wiki: 2,000 life points, attack 20, defence 20; the engine's life-point unit is ten retail points (as the Restless Ghost warlock's 500 -> 50). */
    static final int COUNT_HP = 200, COUNT_ATTACK = 20, COUNT_DEFENCE = 20;
    static final int COUNT_TAG = 2;
    static final WorldTile HARLOW_TILE = new WorldTile(3222, 3396, 0), COUNT_TILE = new WorldTile(3081, 9780, 0);
    static final int[] LAMP_SKILLS = {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY};
    private static final Object OPENING = new Object();
    private static Object verifiedStore; private static Native950NpcCombatProfile profile;
    private Native950VampyreSlayer() { }

    // ---- state ------------------------------------------------------------------------------------
    public static int stage(Player p) { return Native950QuestProgress.stage(p, QUEST_KEY); }
    static int rawFlags(Player p) { return Native950QuestProgress.flags(p, QUEST_KEY); }
    /** The only rows written: 0/0 and stages 1..3 with flag 0 or 1. */
    static boolean legal(int s, int f) { return s == 0 && f == 0 || s >= STARTED && s <= COMPLETE && (f == 0 || f == 1); }
    static boolean valid(Player p) { int s = stage(p), f = rawFlags(p); if (legal(s, f)) return true; Native950QuestStates.warnOnce(p, QUEST_KEY, s, f); return false; }
    public static int flags(Player p) { return valid(p) ? rawFlags(p) : 0; }
    static int status(int s, int f) { return legal(s, f) ? s == COMPLETE ? 2 : s > 0 ? 1 : 0 : Native950QuestStates.unsupportedStatus(s); }
    public static int status(Player p) { int s = stage(p), f = rawFlags(p); if (!legal(s, f)) Native950QuestStates.warnOnce(p, QUEST_KEY, s, f); return status(s, f); }
    static int publishedStage(int s, int f) { return legal(s, f) ? s : Native950QuestStates.unsupportedPublished(s, STARTED); }
    static boolean askedBeer(Player p) { return valid(p) && stage(p) == STARTED && rawFlags(p) == ASKED_BEER; }
    static boolean slain(Player p) { return valid(p) && stage(p) == TAUGHT && rawFlags(p) == SLAIN; }
    static boolean rewarded(Player p) { return valid(p) && stage(p) == COMPLETE && rawFlags(p) == REWARDED; }
    private static int word(Player p) { return stage(p) << 8 | rawFlags(p); }
    static Native950QuestRegistry.Native950Quest registryEntry() {
        return new Native950QuestRegistry.Native950Quest() {
            public int key() { return QUEST_KEY; }
            public int status(Player p) { return Native950VampyreSlayer.status(p); }
            public boolean start(Player p) { return Native950VampyreSlayer.start(p); }
            public List<String> journal(Player p) { return Native950VampyreSlayer.journal(p); }
            public void publish(Player p) { Native950VampyreSlayer.publish(p); }
            public String rewards(Player p) { return "4,825 combat XP lamp" + (rewarded(p) ? "" : "<br>Collect the lamp from Morgan after making room."); }
        };
    }
    static boolean ready(Player p) { return Native950QuestExchange.ready(p); }
    private static boolean start(Player p) {
        if (!ready(p) || stage(p) != 0 || !valid(p) || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(QUEST_KEY))) return false;
        verifyCacheBindings(); set(p, STARTED, 0); return true;
    }
    static final WorldTile MORGAN_TILE = new WorldTile(3098, 3267, 0), BARTENDER_TILE = new WorldTile(3223, 3399, 0),
            COFFIN_TILE = new WorldTile(3080, 9785, 0), GARLIC_TILE = new WorldTile(3096, 3270, 1);
    private static void set(Player p, int s, int f) { Native950QuestProgress.set(p, QUEST_KEY, s, f); publish(p); refreshGuide(p); }
    public static void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, QUEST_KEY, Native950VampyreSlayer::guideTarget);
    }
    static Native950QuestGuide.Target guideTarget(Player p) {
        switch (stage(p)) {
            case STARTED:
                if (askedBeer(p))
                    return Native950QuestGuide.Target.npc(BARTENDER_TILE, "Buy a beer for Dr Harlow at the Blue Moon Inn.", BARTENDER);
                return Native950QuestGuide.Target.npc(HARLOW_TILE, "Speak to Dr Harlow at the Blue Moon Inn in Varrock.", HARLOW);
            case TAUGHT:
                if (slain(p))
                    return Native950QuestGuide.Target.npc(MORGAN_TILE, "Tell Morgan you have slain Count Draynor.", MORGAN);
                if (!Native950QuestExchange.owns(p, GARLIC))
                    return Native950QuestGuide.Target.object(GARLIC_TILE, 46250, "Search Morgan's upstairs drawers for garlic.");
                return Native950QuestGuide.Target.object(COFFIN_TILE, 158, "Open Count Draynor's coffin and stake him with hammer and stake.");
            default:
                return null;
        }
    }
    public static void publish(Player p) {
        if (p == null || p.getVarsManager() == null || Cache.STORE == null) return;
        int value = publishedStage(stage(p), rawFlags(p));
        p.getVarsManager().setVarBit(QUEST_VARBIT, value);
        if (p.isNative950() && p.getRealChannel() != null && p.getRealChannel().isActive()) {
            p.getRealChannel().write(Native950Packets.varbitSmall(QUEST_VARBIT, value));
            int points = Native950QuestRegistry.questPoints(p); p.getVarsManager().setVar(1297, points); p.getRealChannel().write(Native950Packets.varp(1297, points));
        }
    }

    // ---- NPCs ------------------------------------------------------------------------------------
    static boolean morgan(NPC n) { return n != null && n.isNative950() && n.getId() == MORGAN && n.getPlane() == 0 && n.getX() >= 3094 && n.getX() <= 3106 && n.getY() >= 3262 && n.getY() <= 3274; }
    private static boolean inn(NPC n) { return n.getPlane() == 0 && n.getX() >= 3216 && n.getX() <= 3235 && n.getY() >= 3392 && n.getY() <= 3406; }
    static boolean harlow(NPC n) { return n != null && n.isNative950() && n.getId() == HARLOW && inn(n); }
    static boolean bartender(NPC n) { return n != null && n.isNative950() && n.getId() == BARTENDER && inn(n); }
    static boolean count(NPC n) { return n != null && n.getId() == COUNT && Native950QuestNpcs.owned(n); }
    private static boolean talker(NPC n) { return morgan(n) || harlow(n) || bartender(n); }
    public static boolean handlesNpc(NPC n, int option) { return talker(n) && option == 1 && "Talk to".equals(n.getNative950MenuOption(option)); }
    static boolean near(Player p, NPC n) {
        return ready(p) && talker(n) && World.containsNPC(n) && !n.hasFinished() && !n.isDead() && !n.isCantInteract() && p.getPlane() == n.getPlane() && p.withinDistance(n, 2)
                && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new EntityStrategy(n), false) == 0 && !RouteFinder.lastIsAlternative();
    }
    public static void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(n, option) || !near(p, n) || p.getTemporaryAttributtes().containsKey(OPENING)) return;
        verifyCacheBindings();
        Object channel = p.getRealChannel(), controller = p.getControlerManager().getControler(), dialogue = p.getDialogueManager().getDialogue();
        WorldTile origin = new WorldTile(p), target = new WorldTile(n); int id = n.getId();
        p.getTemporaryAttributtes().put(OPENING, Boolean.TRUE);
        try {
            if (!p.getControlerManager().processNPCClick1(n) || !near(p, n) || n.getId() != id || !origin.matches(p) || !target.matches(n)
                    || p.getRealChannel() != channel || p.getControlerManager().getControler() != controller || p.getDialogueManager().getDialogue() != dialogue) return;
            Native950FaceLock.lock(p,n);
            p.getDialogueManager().startDialogue(new Native950VampyreSlayerDialogue(n));
        } finally { p.getTemporaryAttributtes().remove(OPENING); }
    }
    /** Dr Harlow's wiki pin 3222,3397 is clipped by scenery in the paired map; the adjacent free tile inside the inn is used. */
    /** True when this exact (id, tile) is the quest NPC {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        return npcId==HARLOW&&plane==HARLOW_TILE.getPlane()&&x==HARLOW_TILE.getX()&&y==HARLOW_TILE.getY();
    }

    public static int populateRegion(int region) {
        if (region != HARLOW_TILE.getRegionId()) return 0;
        verifyCacheBindings();
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == HARLOW && n.getPlane() == 0 && n.withinDistance(HARLOW_TILE, 8)) return 0;
        if (!Native950World.getInstance().hasAuthoredNpcCapacity()) return 0;
        if (!World.isFloorFree(0, HARLOW_TILE.getX(), HARLOW_TILE.getY(), 1)) throw new IllegalStateException("Dr Harlow's tile is blocked " + HARLOW_TILE);
        NPC n = NPC.createNative950Diagnostic(HARLOW, HARLOW_TILE); return Native950AuthoredSources.placeAuthored(n, null, 0, "vampyreSlayer") ? 1 : 0;
    }

    // ---- Morgan / Harlow / bartender transactions ----------------------------------------------------
    static void askBeer(Player p) { if (valid(p) && stage(p) == STARTED && rawFlags(p) == 0) set(p, STARTED, ASKED_BEER); }
    /** One ordinary beer for the stake and the stake hammer, in one step; the quest reaches stage 2. */
    static boolean teach(Player p, NPC n) {
        if (!near(p, n) || !harlow(n) || !valid(p) || stage(p) != STARTED) return false;
        return Native950QuestExchange.exchange(p, new Item[] {new Item(BEER)}, new Item[] {new Item(STAKE), new Item(HAMMER)}, () -> word(p),
                () -> near(p, n) && harlow(n) && valid(p) && stage(p) == STARTED, () -> set(p, TAUGHT, 0));
    }
    static boolean hammer(Player p) {
        if (Native950QuestExchange.ordinaryHeld(p, HAMMER, 1)) return true;
        Item wielded = p.getEquipment().getItems().get(Equipment.SLOT_WEAPON);
        return wielded != null && wielded.getId() == HAMMER && Native950QuestExchange.ordinary(wielded);
    }
    /** Replacements before the count is slain; an item in the bank or backpack is never duplicated. Returns Harlow's line. */
    static String replace(Player p, NPC n) {
        if (!near(p, n) || !harlow(n) || !valid(p) || stage(p) != TAUGHT || slain(p)) return null;
        StringBuilder out = new StringBuilder();
        for (final int id : new int[] {STAKE, HAMMER}) {
            String name = id == STAKE ? "stake" : "hammer";
            if (id == STAKE ? Native950QuestExchange.ordinaryHeld(p, STAKE, 1) : hammer(p)) { out.append("You've still gotsh your ").append(name).append(". "); continue; }
            if (Native950QuestExchange.owns(p, id)) { out.append("You haven't lost your ").append(name).append(", it's in your bank. "); continue; }
            if (Native950QuestExchange.exchange(p, new Item[0], new Item[] {new Item(id)}, () -> word(p), () -> near(p, n) && harlow(n) && valid(p) && stage(p) == TAUGHT && !slain(p) && !Native950QuestExchange.owns(p, id), () -> { }))
                out.append("Dr Harlow hands you a ").append(id == STAKE ? "stake" : "stake hammer").append(". ");
            else out.append("Yoush don't have roomsh for the ").append(name).append("! ");
        }
        return out.toString().trim();
    }
    static boolean buyBeer(Player p, NPC n) {
        if (!near(p, n) || !bartender(n)) return false;
        return Native950QuestExchange.exchange(p, new Item[] {new Item(COINS, BEER_PRICE)}, new Item[] {new Item(BEER)}, () -> 0, () -> near(p, n) && bartender(n), () -> { });
    }
    /** Morgan closes the quest once the count is staked; the lamp is paid at once or kept pending. */
    static boolean complete(Player p, NPC n) {
        if (!near(p, n) || !morgan(n) || !valid(p) || stage(p) != TAUGHT || !slain(p)) return false;
        set(p, COMPLETE, 0); claimRewards(p, n); return true;
    }
    static boolean claimRewards(Player p, NPC n) {
        if (!ready(p) || !valid(p) || stage(p) != COMPLETE || rewarded(p) || n != null && (!near(p, n) || !morgan(n))) return false;
        boolean okay = Native950QuestExchange.exchange(p, new Item[0], new Item[] {new Item(LAMP)}, () -> word(p),
                () -> (n == null || near(p, n)) && valid(p) && stage(p) == COMPLETE && !rewarded(p), () -> set(p, COMPLETE, REWARDED));
        if (!okay) p.sendMessage("You need to clear a space in your backpack to accept your reward. Morgan keeps it for you.");
        return okay;
    }

    // ---- objects: garlic drawers and the coffin ----------------------------------------------------------
    static boolean drawers(WorldObject o) { return o != null && o.getId() == 46250 && o.getX() == 3096 && o.getY() == 3270 && o.getPlane() == 1 && o.getType() == 10 && o.getRotation() == 3; }
    static boolean coffin(WorldObject o) { return o != null && o.getId() == 158 && o.getX() == 3080 && o.getY() == 9785 && o.getPlane() == 0 && o.getType() == 10 && o.getRotation() == 0; }
    private static boolean beside(Player p, WorldObject o) {
        return ready(p) && o != null && World.getRegion(o.getRegionId()).getObjectWithType(o.getPlane(), o.getXInRegion(), o.getYInRegion(), o.getType()) == o && Native950Mining.inReach(p, o);
    }
    public static boolean accepts(Player p, WorldObject o, int option) { return option == 1 && (drawers(o) || coffin(o)); }
    public static void useObject(Player p, WorldObject o, int option) {
        if (!accepts(p, o, option) || !beside(p, o)) return;
        verifyCacheBindings();
        if (!valid(p)) { p.sendMessage("Your saved quest progress is unavailable."); return; }
        if (drawers(o)) { garlic(p, o); return; }
        int s = stage(p);
        if (s < TAUGHT) { p.sendMessage(s == 0 ? "The coffin is sealed shut. Something inside stirs as you touch it." : "Something evil sleeps in this coffin. Dr Harlow's advice would help before opening it."); return; }
        if (s == COMPLETE || slain(p)) { p.sendMessage("The coffin is empty. Count Draynor will trouble Draynor Village no more."); return; }
        NPC count = Native950QuestNpcs.summon(p, COUNT_TAG, COUNT, COUNT_TILE, countProfile(), 0);
        if (count == null) { p.sendMessage("The vampyre cannot rise here right now. Please try again shortly."); return; }
        boolean stake = Native950QuestExchange.findOrdinary(p, STAKE) >= 0;
        p.sendMessage(stake ? "You push the lid open and try to stake the sleeping vampyre, but it does not go deep enough. Count Draynor pushes you away and rises!"
                : "You push the lid open. Count Draynor rises from his coffin!");
        // The wiki states garlic weakens him without a retail number; the message is the only effect (see report).
        if (Native950QuestExchange.ordinaryHeld(p, GARLIC, 1)) p.sendMessage("The garlic in your pack weakens the vampyre.");
        String refusal = Native950World.getInstance().nativeCombat().provoke(p, count);
        if (refusal != null) p.sendMessage(refusal);
    }
    private static void garlic(Player p, WorldObject o) {
        if (stage(p) == 0 || stage(p) == COMPLETE) { p.sendMessage("The drawers hold old clothes and nothing you need."); return; }
        if (Native950QuestExchange.owns(p, GARLIC)) { p.sendMessage("You search the drawers. You already have Morgan's garlic; there is none left."); return; }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[] {new Item(GARLIC)}, () -> word(p),
                () -> beside(p, o) && drawers(o) && valid(p) && stage(p) > 0 && stage(p) < COMPLETE && !Native950QuestExchange.owns(p, GARLIC), () -> { }))
            p.sendMessage("You search the drawers and find a clove of garlic.");
        else p.sendMessage("Make room in your backpack for the garlic.");
    }

    // ---- Count Draynor ---------------------------------------------------------------------------------
    static NPC count(Player p) { return Native950QuestNpcs.find(p, COUNT_TAG); }
    /** Cache melee ratings (29/641/2865/14) with the wiki's attack/defence 20 and 2,000 LP; no guessed animations. */
    static Native950NpcCombatProfile countProfile() {
        verifyCacheBindings();
        if (profile != null) return profile;
        NPCDefinitions n = NPCDefinitions.getNPCDefinitions(COUNT);
        return profile = new Native950NpcCombatProfile(COUNT, n.size, n.combatLevel, COUNT_HP, COUNT_ATTACK, COUNT_DEFENCE, param(n, 641) / 100, param(n, 14), 1, 100000, -1, -1, -1,
                (int) Math.round(param(n, 29) / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                (int) Math.round(param(n, 2865) / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                n.name, true, true, true, 0, param(n, 2865), param(n, 29), param(n, 26), param(n, 2848), null, Native950CombatStyles.MELEE, 1, false);
    }
    private static int param(NPCDefinitions n, int key) { Object v = n.clientScriptData == null ? null : n.clientScriptData.get(key); if (!(v instanceof Integer)) throw new IllegalStateException("Missing Count Draynor parameter " + key); return (Integer) v; }
    /** The native combat owner's death chain: the credited kill of the owner's private count. */
    public static void onNpcDeath(Player killer, NPC npc) {
        if (killer == null || npc == null || npc.getId() != COUNT || Native950QuestNpcs.owner(npc) != killer || count(killer) != npc) return;
        verifyCacheBindings();
        if (valid(killer) && stage(killer) == TAUGHT && !slain(killer) && stake(killer)) {
            killer.sendMessage("You drive the stake through the vampyre's heart and hammer it home. Count Draynor slumps to the ground and turns to stone.");
            killer.sendMessage("You have slain the vampyre. You should tell Morgan!");
        } else killer.sendMessage("The vampyre's dark magic regenerates him. Without a stake to drive in and a stake hammer to strike it, he retreats to his coffin.");
    }
    /** Consumes exactly one ordinary backpack stake while a stake hammer is carried or wielded; runs inside the combat tick, so no dialogue callbacks. */
    private static boolean stake(Player p) {
        int slot = Native950QuestExchange.findOrdinary(p, STAKE);
        if (slot < 0 || !hammer(p)) return false;
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return false;
        Item item = p.getInventory().getItem(slot);
        Native950Containers.EquipmentChange plan;
        try { plan = c.prepareItemExchange(new int[] {slot}, new int[] {STAKE}, new int[] {1}, new Item[0]); } catch (IllegalArgumentException | IllegalStateException bad) { return false; }
        if (plan == null || plan.result.moved == 0) return false;
        int word = word(p);
        if (!p.getControlerManager().canDeleteInventoryItem(STAKE, 1)) return false;
        if (word(p) != word || p.getInventory().getItem(slot) != item || !Native950QuestExchange.ordinary(item) || Native950Skilling.containers(p) != c || !c.ownsInventory(p) || !hammer(p)) return false;
        try { if (plan.commit().moved == 0) return false; } catch (IllegalArgumentException | IllegalStateException bad) { return false; }
        set(p, TAUGHT, SLAIN); return true;
    }

    // ---- the combat lamp ----------------------------------------------------------------------------------
    public static boolean handlesItem(int id, String option) { return id == LAMP && "Rub".equalsIgnoreCase(option); }
    public static boolean useInventory(Player p, int slot, int id) {
        if (id != LAMP) return false;
        if (!ready(p) || !rewarded(p)) { if (p != null && p.isNative950()) p.sendMessage("This lamp belongs to a completed Vampyre Slayer quest."); return true; }
        Item item = slot >= 0 && slot < 28 ? p.getInventory().getItem(slot) : null;
        if (item == null || item.getId() != LAMP) return true;
        verifyCacheBindings();
        // DIALOGUE-UI: the retail lamp skill screen (1263) for the combat lamp's seven skills; its own message on a choice.
        int[] combat = {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY};
        Native950DndSkillChoice.open(p, slot, LAMP, "Claim " + String.format(java.util.Locale.US, "%,d", LAMP_XP) + " XP in which skill?", combat, skill -> {
            boolean level = p.getSkills().getLevelForXp(skill) >= LAMP_LEVEL, made = level && rubLamp(p, slot, item, skill);
            p.sendMessage(made ? "The lamp grants you " + String.format(java.util.Locale.US, "%,d", LAMP_XP) + " " + skillName(skill) + " XP."
                    : !level ? "You need level " + LAMP_LEVEL + " " + skillName(skill) + " to claim the lamp in that skill."
                    : "The lamp stays unrubbed; your experience may be locked or the lamp changed.");
        });
        return true;
    }
    static String skillName(int skill) { return skill == Skills.HITPOINTS ? "Constitution" : skill == Skills.RANGE ? "Ranged" : Skills.SKILL_NAME[skill]; }
    /** 4,825 XP in one chosen combat skill of level 10 or more, consuming the exact lamp instance claimed. */
    static boolean rubLamp(Player p, int slot, Item claim, int skill) {
        boolean allowed = false; for (int s : LAMP_SKILLS) if (s == skill) allowed = true;
        if (!allowed || !ready(p) || !rewarded(p) || claim == null || claim.getId() != LAMP || p.getInventory().getItem(slot) != claim || p.isXpLocked()) return false;
        if (p.getSkills().getLevelForXp(skill) < LAMP_LEVEL) return false;
        return Native950QuestExchange.exchangeSlot(p, slot, LAMP, new Item[0], () -> word(p),
                () -> !p.isXpLocked() && rewarded(p) && p.getInventory().getItem(slot) == claim && p.getSkills().getLevelForXp(skill) >= LAMP_LEVEL,
                () -> p.getSkills().addNative950RewardXp(skill, LAMP_XP));
    }

    // ---- journal ---------------------------------------------------------------------------------------------
    public static List<String> journal(Player p) {
        if (!valid(p)) return Arrays.asList("This saved quest state is not supported by the current quest implementation.", "It has been kept unchanged; the quest cannot be advanced, restarted or rewarded from it.");
        switch (stage(p)) {
            case 0: return Arrays.asList("Talk to Morgan in Draynor Village.", "The villagers live in terror of a vampyre in the manor to the north.");
            case STARTED: return askedBeer(p) ? Arrays.asList("Dr Harlow at the Blue Moon Inn in Varrock will only teach me once I buy him a beer.", "The bartender there sells a beer for 2 coins.")
                    : Arrays.asList("Morgan asked me to speak to Dr Harlow, a retired vampyre slayer.", "He drinks at the Blue Moon Inn in Varrock: enter Varrock from the south and it is the second building on the right.");
            case TAUGHT: return slain(p) ? Arrays.asList("I have slain Count Draynor!", "I should tell Morgan in Draynor Village.")
                    : Arrays.asList("Dr Harlow gave me a stake and a stake hammer.", "Count Draynor sleeps in a coffin in the basement of Draynor Manor. I must fight him until he is nearly dead and finish him with the stake and hammer, or his dark magic will regenerate him.",
                    "Garlic weakens vampyres. Morgan keeps some in the drawers upstairs in his house.", "If I lose the stake or hammer, Dr Harlow can replace them.");
            default: return Arrays.asList("Quest complete. Draynor Village is free of its vampyre.",
                    rewarded(p) ? "Rewards received: 3 Quest Points and a 4,825 combat XP lamp for Attack, Strength, Defence, Constitution, Ranged, Magic or Necromancy at level 10 or more."
                            : "Make a backpack space and collect the saved combat XP lamp from Morgan.");
        }
    }

    // ---- cache -----------------------------------------------------------------------------------------------
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        Native950QuestPins.verify();
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(QUEST_KEY);
        if (q == null || q.id != QUEST_DEFINITION || !"Vampyre Slayer".equals(q.name) || q.points != QUEST_POINTS || q.miniquest() || !q.varps.isEmpty() || q.varbits.size() != 1
                || !Arrays.equals(q.varbits.get(0), new int[] {QUEST_VARBIT, STARTED, COMPLETE}) || !q.skills.isEmpty() || !q.prerequisites.isEmpty() || q.pointRequirement != 0
                || !"4,825 combat XP lamp".equals(q.text(7818)) || q.number(887, -1) != BEER || !"You will need to defeat a level 28 enemy.".equals(q.text(7816)))
            throw new IllegalStateException("Vampyre Slayer identity/reward changed");
        VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (v == null || v.baseVar != 2170 || v.startBit != 0 || v.endBit != 1) throw new IllegalStateException("Vampyre Slayer varbit slice changed");
        int[] ids = {MORGAN, HARLOW, BARTENDER}; String[] names = {"Morgan", "Dr Harlow", "Bartender"};
        for (int i = 0; i < ids.length; i++) { NPCDefinitions n = NPCDefinitions.getNPCDefinitions(ids[i]); if (n.transformTo != null || n.models == null || n.models.length == 0 || !names[i].equals(n.name) || !"Talk to".equals(n.menuOptions[0])) throw new IllegalStateException("Vampyre Slayer NPC changed " + ids[i]); }
        NPCDefinitions c = NPCDefinitions.getNPCDefinitions(COUNT);
        if (c.transformTo != null || !"Count Draynor".equals(c.name) || c.combatLevel != 28 || c.size != 1 || !"Attack".equals(c.menuOptions[1]) || param(c, 641) != 3000 || param(c, 14) != 6 || param(c, 29) != 316 || param(c, 2865) != 316)
            throw new IllegalStateException("Count Draynor combat changed");
        ObjectDefinitions coffin = ObjectDefinitions.getObjectDefinitions(158), drawers = ObjectDefinitions.getObjectDefinitions(46250);
        if (!"Coffin".equals(coffin.name) || !"Open".equals(coffin.options[0]) || coffin.sizeX != 3 || coffin.sizeY != 3 || !"Drawers".equals(drawers.name) || !"Open".equals(drawers.options[0])) throw new IllegalStateException("Vampyre Slayer scenery changed");
        int[] items = {STAKE, HAMMER, GARLIC, BEER, LAMP}; String[] itemNames = {"Stake", "Stake hammer", "Garlic", "Beer", "Combat XP lamp"};
        for (int i = 0; i < items.length; i++) { ItemDefinitions d = Native950CacheItems.definition(items[i]); if (!itemNames[i].equals(d.getName()) || d.isNoted() || d.isStackable()) throw new IllegalStateException("Vampyre Slayer item changed " + items[i]); }
        ItemDefinitions lamp = Native950CacheItems.definition(LAMP);
        if (lamp.getCSOpcode(58) != LAMP_XP * 10 || lamp.getCSOpcode(124) != LAMP_LEVEL || !"Rub".equals(lamp.inventoryOptions[0])) throw new IllegalStateException("Vampyre Slayer lamp changed");
        profile = null; verifiedStore = Cache.STORE;
    }
}

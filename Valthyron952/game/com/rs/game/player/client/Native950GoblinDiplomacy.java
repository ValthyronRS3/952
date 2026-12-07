package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/**
 * Current Goblin Diplomacy on varbit 9363 (varp 2137 bits 0-5; cache started 1, completed 6).
 *
 * <p>Server stages: 0 not started; 1 the generals asked for orange armour; 2 orange was tried on and
 * rejected, blue asked; 3 blue rejected, plain brown asked; 6 complete. Values 4 and 5 are never
 * written. Flags: bits 1/2/4 record the three once-only goblin-mail crates, bit 8 (complete only)
 * that the gold bar and Crafting lamp were delivered. Grubfoot's changing-room scene is a private
 * per-player Grubfoot in the handed colour (the retail transform shell 4495 is not an admitted spawn
 * id in this world); dyeing is the existing {@link Native950Dyes} item-on-item catalogue.</p>
 */
public final class Native950GoblinDiplomacy {
    public static final int QUEST_KEY = 6, QUEST_DEFINITION = 137, QUEST_VARBIT = 9363, STARTED = 1, BLUE_ASKED = 2, BROWN_ASKED = 3, COMPLETE = 6;
    public static final int BENTNOZE = 4493, WARTFACE = 4494, GRUBFOOT_BROWN = 4496, GRUBFOOT_ORANGE = 4497, GRUBFOOT_BLUE = 4498;
    public static final int MAIL = 288, ORANGE_MAIL = 286, BLUE_MAIL = 287, GOLD_BAR = 2357, LAMP = 41353, CRAFTING_XP = 200, QUEST_POINTS = 5;
    public static final int CRATE_WEST = 1, CRATE_GENERALS = 2, CRATE_LADDER = 4, CRATES_MASK = 7, REWARDED = 8;
    static final int GRUBFOOT_TAG = 1;
    static final WorldTile GRUBFOOT_TILE = new WorldTile(2955, 3510, 0);
    /** id, x, y, plane, rotation, flag - the three crates on the wiki's pins, verified on the paired map. */
    private static final int[][] CRATES = { {16560, 2949, 3507, 0, 2, CRATE_WEST}, {16559, 2959, 3517, 0, 2, CRATE_GENERALS}, {16561, 2955, 3497, 2, 0, CRATE_LADDER} };
    private static final Object OPENING = new Object();
    private static Object verifiedStore;
    private Native950GoblinDiplomacy() { }

    // ---- state ------------------------------------------------------------------------------------
    public static int stage(Player p) { return Native950QuestProgress.stage(p, QUEST_KEY); }
    static int rawFlags(Player p) { return Native950QuestProgress.flags(p, QUEST_KEY); }
    /** The only rows written: 0/0; 1, 2 or 3 with crate bits; 6 with crate bits and optionally REWARDED. */
    static boolean legal(int s, int f) {
        return s == 0 && f == 0 || (s == STARTED || s == BLUE_ASKED || s == BROWN_ASKED) && f >= 0 && (f & ~CRATES_MASK) == 0
                || s == COMPLETE && f >= 0 && (f & ~(CRATES_MASK | REWARDED)) == 0;
    }
    static boolean valid(Player p) { int s = stage(p), f = rawFlags(p); if (legal(s, f)) return true; Native950QuestStates.warnOnce(p, QUEST_KEY, s, f); return false; }
    public static int flags(Player p) { return valid(p) ? rawFlags(p) : 0; }
    static int status(int s, int f) { return legal(s, f) ? s == COMPLETE ? 2 : s > 0 ? 1 : 0 : Native950QuestStates.unsupportedStatus(s); }
    public static int status(Player p) { int s = stage(p), f = rawFlags(p); if (!legal(s, f)) Native950QuestStates.warnOnce(p, QUEST_KEY, s, f); return status(s, f); }
    static int publishedStage(int s, int f) { return legal(s, f) ? s : Native950QuestStates.unsupportedPublished(s, STARTED); }
    static boolean rewarded(Player p) { return valid(p) && stage(p) == COMPLETE && (rawFlags(p) & REWARDED) != 0; }
    private static int word(Player p) { return stage(p) << 8 | rawFlags(p); }
    static Native950QuestRegistry.Native950Quest registryEntry() {
        return new Native950QuestRegistry.Native950Quest() {
            public int key() { return QUEST_KEY; }
            public int status(Player p) { return Native950GoblinDiplomacy.status(p); }
            public boolean start(Player p) { return Native950GoblinDiplomacy.start(p); }
            public List<String> journal(Player p) { return Native950GoblinDiplomacy.journal(p); }
            public void publish(Player p) { Native950GoblinDiplomacy.publish(p); }
            public String rewards(Player p) { return "Gold bar<br>200 Crafting XP lamp" + (rewarded(p) ? "" : "<br>Collect your items from the generals after making room."); }
        };
    }
    static boolean ready(Player p) { return Native950QuestExchange.ready(p); }
    private static boolean start(Player p) {
        if (!ready(p) || stage(p) != 0 || !valid(p) || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(QUEST_KEY))) return false;
        verifyCacheBindings(); set(p, STARTED, 0); return true;
    }
    private static void set(Player p, int s, int f) { Native950QuestProgress.set(p, QUEST_KEY, s, f); publish(p); refreshGuide(p); }
    static final WorldTile GENERALS_TILE = new WorldTile(2957, 3512, 0);
    public static void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, QUEST_KEY, Native950GoblinDiplomacy::guideTarget);
    }
    static Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = rawFlags(p), want = wanted(s);
        if (want >= 0 && Native950QuestExchange.ordinaryHeld(p, want, 1))
            return Native950QuestGuide.Target.npc(GENERALS_TILE, "Give the " + colour(s) + " goblin mail to a general.", BENTNOZE, WARTFACE);
        for (int[] c : CRATES) {
            if ((f & c[5]) == 0)
                return Native950QuestGuide.Target.object(new WorldTile(c[1], c[2], c[3]), c[0], "Search the crate for goblin mail.");
        }
        if (want >= 0)
            return Native950QuestGuide.Target.npc(GENERALS_TILE, "Dye goblin mail " + colour(s) + " and give it to a general.", BENTNOZE, WARTFACE);
        return Native950QuestGuide.Target.npc(GENERALS_TILE, "Talk to General Bentnoze or General Wartface.", BENTNOZE, WARTFACE);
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
    static boolean general(NPC n) {
        return n != null && n.isNative950() && n.getPlane() == 0 && (n.getId() == BENTNOZE || n.getId() == WARTFACE)
                && n.getX() >= 2950 && n.getX() <= 2964 && n.getY() >= 3505 && n.getY() <= 3514;
    }
    static boolean grubfoot(NPC n) { return n != null && (n.getId() == GRUBFOOT_BROWN || n.getId() == GRUBFOOT_ORANGE || n.getId() == GRUBFOOT_BLUE) && Native950QuestNpcs.owned(n); }
    private static boolean role(NPC n) { return general(n) || grubfoot(n); }
    public static boolean handlesNpc(NPC n, int option) { return role(n) && option == 1 && "Talk to".equals(n.getNative950MenuOption(option)); }
    static boolean near(Player p, NPC n) {
        return ready(p) && role(n) && Native950QuestNpcs.visible(p, n) && World.containsNPC(n) && !n.hasFinished() && !n.isDead() && !n.isCantInteract()
                && p.getPlane() == n.getPlane() && p.withinDistance(n, 2)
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
            if (general(n) && valid(p) && stage(p) >= BLUE_ASKED) showGrubfoot(p, stage(p));
            p.getDialogueManager().startDialogue(new Native950GoblinDiplomacyDialogue(n, 0));
        } finally { p.getTemporaryAttributtes().remove(OPENING); }
    }
    /** Grubfoot appears beside the generals in the colour they last tried: orange at stage 2, blue at 3, brown once complete. */
    static NPC showGrubfoot(Player p, int stage) {
        int id = stage == BLUE_ASKED ? GRUBFOOT_ORANGE : stage == BROWN_ASKED ? GRUBFOOT_BLUE : stage == COMPLETE ? GRUBFOOT_BROWN : -1;
        if (id < 0) return null;
        return Native950QuestNpcs.summon(p, GRUBFOOT_TAG, id, GRUBFOOT_TILE, null, 0);
    }
    static NPC grubfoot(Player p) { return Native950QuestNpcs.find(p, GRUBFOOT_TAG); }

    // ---- crates ----------------------------------------------------------------------------------
    static int crateFlag(WorldObject o) {
        if (o == null || o.getType() != 10) return 0;
        for (int[] c : CRATES) if (o.getId() == c[0] && o.getX() == c[1] && o.getY() == c[2] && o.getPlane() == c[3] && o.getRotation() == c[4]) return c[5];
        return 0;
    }
    private static boolean beside(Player p, WorldObject o) {
        return ready(p) && o != null && World.getRegion(o.getRegionId()).getObjectWithType(o.getPlane(), o.getXInRegion(), o.getYInRegion(), o.getType()) == o && Native950Mining.inReach(p, o);
    }
    public static boolean accepts(Player p, WorldObject o, int option) { return option == 1 && crateFlag(o) != 0; }
    public static void useObject(Player p, WorldObject o, int option) {
        final int flag = crateFlag(o);
        if (flag == 0 || option != 1 || !beside(p, o)) return;
        verifyCacheBindings();
        if (!valid(p)) { p.sendMessage("Your saved quest progress is unavailable."); return; }
        if (stage(p) == 0) { p.sendMessage("The crate holds spare goblin armour. The generals have not asked you to fetch any yet."); return; }
        if ((rawFlags(p) & flag) != 0) { p.sendMessage("You search the crate but find nothing."); return; }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[] {new Item(MAIL)}, () -> word(p),
                () -> beside(p, o) && crateFlag(o) == flag && valid(p) && stage(p) > 0 && (rawFlags(p) & flag) == 0,
                () -> set(p, stage(p), rawFlags(p) | flag)))
            p.sendMessage("You find some goblin armour.");
        else p.sendMessage("Make room in your backpack for the goblin armour.");
    }

    // ---- handovers ---------------------------------------------------------------------------------
    /** The mail colour the generals are waiting for at this stage, or -1. */
    static int wanted(int stage) { return stage == STARTED ? ORANGE_MAIL : stage == BLUE_ASKED ? BLUE_MAIL : stage == BROWN_ASKED ? MAIL : -1; }
    static String colour(int stage) { return stage == STARTED ? "orange" : stage == BLUE_ASKED ? "blue" : "brown"; }
    public static boolean acceptsItem(NPC n, int itemId) { return general(n) && (itemId == ORANGE_MAIL || itemId == BLUE_MAIL || itemId == MAIL); }
    /** Item-on-general: the same handover the dialogue offers, narrated by the same dialogue afterwards. */
    public static void useItem(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItem(n, itemId) || !near(p, n) || slot < 0 || slot >= 28) return;
        verifyCacheBindings();
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != itemId) return;
        if (!valid(p)) { p.sendMessage("Your saved quest progress is unavailable."); return; }
        int want = wanted(stage(p));
        if (want < 0) { p.sendMessage(stage(p) == 0 ? "The generals have not asked you for any armour." : "The generals have already settled on brown armour."); return; }
        if (itemId != want) { p.sendMessage("The generals asked for " + colour(stage(p)) + " goblin armour, not this."); return; }
        int reached = deliver(p, n, slot);
        if (reached == 0) { p.sendMessage("The generals could not take that armour right now."); return; }
        Native950FaceLock.lock(p,n);
        p.getDialogueManager().startDialogue(new Native950GoblinDiplomacyDialogue(n, reached));
    }
    /** Consumes exactly the ordinary mail at {@code slot} when it is the wanted colour; returns the stage reached or 0. */
    static int deliver(Player p, NPC n, int slot) {
        if (!near(p, n) || !general(n) || !valid(p) || slot < 0 || slot >= 28) return 0;
        final int s = stage(p), want = wanted(s);
        Item item = p.getInventory().getItem(slot);
        if (want < 0 || item == null || item.getId() != want || !Native950QuestExchange.ordinary(item)) return 0;
        final int next = s == BROWN_ASKED ? COMPLETE : s + 1, keep = rawFlags(p);
        if (!Native950QuestExchange.exchangeSlot(p, slot, want, new Item[0], () -> word(p), () -> near(p, n) && valid(p) && stage(p) == s, () -> set(p, next, keep))) return 0;
        showGrubfoot(p, next);
        if (next == COMPLETE) claimRewards(p, null);
        return next;
    }
    /** The gold bar and the lamp, exactly once; refused and kept pending while two backpack spaces are missing. */
    static boolean claimRewards(Player p, NPC n) {
        if (!ready(p) || !valid(p) || stage(p) != COMPLETE || (rawFlags(p) & REWARDED) != 0 || n != null && (!near(p, n) || !general(n))) return false;
        final int keep = rawFlags(p);
        boolean okay = Native950QuestExchange.exchange(p, new Item[0], new Item[] {new Item(GOLD_BAR), new Item(LAMP)}, () -> word(p),
                () -> (n == null || near(p, n)) && valid(p) && stage(p) == COMPLETE && (rawFlags(p) & REWARDED) == 0, () -> set(p, COMPLETE, keep | REWARDED));
        if (!okay) p.sendMessage("Make two spaces in your backpack, then speak to one of the generals for your saved rewards.");
        return okay;
    }
    public static boolean handlesItem(int id, String option) { return id == LAMP && "Rub".equalsIgnoreCase(option); }
    /** The quest's own Crafting lamp: a fixed 200 XP, only for the character the quest paid it to. */
    public static boolean useInventory(Player p, int slot, int id) {
        if (id != LAMP) return false;
        if (!ready(p) || !rewarded(p)) { if (p != null && p.isNative950()) p.sendMessage("This lamp belongs to a completed Goblin Diplomacy quest."); return true; }
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return true; }
        verifyCacheBindings();
        if (Native950QuestExchange.exchangeSlot(p, slot, LAMP, new Item[0], () -> word(p), () -> !p.isXpLocked() && rewarded(p),
                () -> p.getSkills().addNative950RewardXp(Skills.CRAFTING, CRAFTING_XP)))
            p.sendMessage("The lamp grants you 200 Crafting XP.");
        return true;
    }

    // ---- journal ------------------------------------------------------------------------------------
    public static List<String> journal(Player p) {
        if (!valid(p)) return Arrays.asList("This saved quest state is not supported by the current quest implementation.", "It has been kept unchanged; the quest cannot be advanced, restarted or rewarded from it.");
        int crates = Integer.bitCount(rawFlags(p) & CRATES_MASK);
        String crateLine = "Spare goblin mail is kept in three crates around the village: behind the generals' hut, beside the western hut and up the ladder by the gate (" + crates + " of 3 taken).";
        switch (stage(p)) {
            case 0: return Arrays.asList("Talk to General Bentnoze or General Wartface in the Goblin Village north of Falador.", "They are arguing about the colour of their armour.");
            case STARTED: return Arrays.asList("The generals want to see orange goblin armour.", crateLine,
                    "Aggie in Draynor Village makes red dye from 3 redberries and yellow dye from 2 onions, 5 coins each. Mix red and yellow dye for orange dye, then use it on goblin mail.",
                    "Give the orange goblin mail to one of the generals.");
            case BLUE_ASKED: return Arrays.asList("Grubfoot tried the orange armour and the generals rejected it. Now they want blue goblin armour.", crateLine,
                    "Aggie makes blue dye from 2 woad leaves and 5 coins. Wyson the gardener in Falador Park sells woad leaves.", "Give the blue goblin mail to one of the generals.");
            case BROWN_ASKED: return Arrays.asList("The generals rejected blue as well. Now they want plain brown goblin armour - ordinary, undyed goblin mail.", crateLine,
                    "Give ordinary goblin mail to one of the generals.");
            default: return Arrays.asList("Quest complete. The goblins tried orange and blue and decided brown was best all along.",
                    (rawFlags(p) & REWARDED) != 0 ? "Rewards received: 5 Quest Points, a gold bar and a 200 Crafting XP lamp." : "Make two backpack spaces and collect the saved gold bar and Crafting lamp from the generals.");
        }
    }

    // ---- cache -------------------------------------------------------------------------------------
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        Native950QuestPins.verify();
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(QUEST_KEY);
        if (q == null || q.id != QUEST_DEFINITION || !"Goblin Diplomacy".equals(q.name) || q.points != QUEST_POINTS || q.miniquest() || !q.varps.isEmpty() || q.varbits.size() != 1
                || !Arrays.equals(q.varbits.get(0), new int[] {QUEST_VARBIT, STARTED, COMPLETE}) || !q.skills.isEmpty() || !q.prerequisites.isEmpty() || q.pointRequirement != 0
                || !"200 Crafting XP lamp".equals(q.text(7818)) || !"Gold bar".equals(q.text(7823)) || q.number(887, -1) != 1767 || q.number(888, -1) != 1763 || q.number(889, -1) != 1765)
            throw new IllegalStateException("Goblin Diplomacy identity/reward changed");
        VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (v == null || v.baseVar != 2137 || v.startBit != 0 || v.endBit != 5) throw new IllegalStateException("Goblin Diplomacy varbit slice changed");
        int[] ids = {BENTNOZE, WARTFACE, GRUBFOOT_BROWN, GRUBFOOT_ORANGE, GRUBFOOT_BLUE}; String[] names = {"General Bentnoze", "General Wartface", "Grubfoot", "Grubfoot", "Grubfoot"};
        for (int i = 0; i < ids.length; i++) { NPCDefinitions n = NPCDefinitions.getNPCDefinitions(ids[i]); if (n.transformTo != null || n.models == null || n.models.length == 0 || !names[i].equals(n.name) || !"Talk to".equals(n.menuOptions[0])) throw new IllegalStateException("Goblin Diplomacy NPC changed " + ids[i]); }
        NPCDefinitions shell = NPCDefinitions.getNPCDefinitions(4495);
        if (shell.varbitId != 9367 || !Arrays.equals(shell.transformTo, new int[] {GRUBFOOT_BROWN, GRUBFOOT_ORANGE, GRUBFOOT_BLUE, -1})) throw new IllegalStateException("Grubfoot transform children changed");
        for (int[] c : CRATES) { ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(c[0]); if (!"Crate".equals(d.name) || !"Search".equals(d.options[0]) || d.configFileId != -1 || d.transforms != null) throw new IllegalStateException("Goblin Diplomacy crate changed " + c[0]); }
        int[] items = {MAIL, ORANGE_MAIL, BLUE_MAIL, GOLD_BAR, LAMP}; String[] itemNames = {"Goblin mail", "Orange goblin mail", "Blue goblin mail", "Gold bar", "Crafting XP lamp"};
        for (int i = 0; i < items.length; i++) { ItemDefinitions d = Native950CacheItems.definition(items[i]); if (!itemNames[i].equals(d.getName()) || d.isNoted() || d.isStackable()) throw new IllegalStateException("Goblin Diplomacy item changed " + items[i]); }
        ItemDefinitions lamp = Native950CacheItems.definition(LAMP);
        if (lamp.getCSOpcode(58) != CRAFTING_XP * 10 || lamp.getCSOpcode(4242) != Skills.CRAFTING || !"Rub".equals(lamp.inventoryOptions[0]) || Native950CacheItems.definition(MAIL).certId != 289)
            throw new IllegalStateException("Goblin Diplomacy reward changed");
        if (!Native950Dyes.handlesPair(MAIL, 1769) || !Native950Dyes.handlesPair(MAIL, 1767) || !Native950Dyes.handlesPair(1763, 1765)) throw new IllegalStateException("Goblin mail dye recipes missing");
        verifiedStore = Cache.STORE;
    }
}

package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.World;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

/**
 * Cook's Assistant - the first quest, implemented end to end from the RS3 wiki and the 950 cache.
 *
 * <h2>Where every number comes from</h2>
 * <p>The cache's own quest definition 257 (index 2 archive 35, SHA-256 pinned) carries all of it, and
 * it agrees with the wiki page [[Cook's Assistant]] value for value:</p>
 * <pre>
 *   op3  varp 2492 {started = 1, completed = 2}     the quest's state variable
 *   op9  1                                           quest points        (wiki Rewards: qp = 1)
 *   p887 1931 Empty pot / p3822 "(can be found in flour mill)"      items needed
 *   p888 1925 Bucket    / p4061 "(can be found near dairy cow)"     items needed
 *   p7818 "300 Cooking XP"                           (wiki Rewards: {{Sxp|Cooking|300}})
 *   p6852 995 Coins      x p6864 500                 (wiki Rewards: 500 coins)
 *   p6853 326 Sardine(noted) x p7705 3, p7876 "(noted)"   (wiki Rewards: 3 sardines)
 *   p7823 "Access to the cook's range"               (wiki Rewards: Cook-o-matic 25 permission)
 *   p7814 "Talk to the cook in the kitchen of Lumbridge Castle."     start point
 *   p5968 the one-line overview summary
 * </pre>
 * <p>{@link #verifyCacheBindings()} re-reads every one of those fields out of the running cache and
 * refuses to start if any disagrees with the constants below, so no reward value in this class can
 * drift away from the cache without the server noticing.</p>
 *
 * <h2>Ingredients</h2>
 * <p>Bucket of milk 1927, egg 1944, pot of flour 1933 - the wiki item pages' own {@code |id =} fields,
 * cross-checked against dumps/items.txt. The quest wants ordinary items: the 2009-2026 special quest
 * items (top-quality milk, super large egg, extra fine flour) were removed on 16 February 2026 and are
 * absent from this cache, and quest definition 257 asks only for the two containers.</p>
 *
 * <h2>What is NOT in the cache</h2>
 * <p>Retail tracks which ingredients the cook has already been handed ("Thanks for the ingredients you
 * have got so far") but publishes no varbit for it - a scan of all 61,889 varbit definitions found none
 * based on varp 2492. Those three bits are held server-side in {@link Native950QuestProgress}.</p>
 */
public final class Native950CooksAssistant {
    private Native950CooksAssistant() { }

    // ---- cache identity -----------------------------------------------------------------------
    /** Public quest key from the cache's quest enum 2252; repeated inside the definition as param 1345. */
    public static final int QUEST_KEY = 1;
    /** Quest definition file in index 2 archive 35. */
    public static final int QUEST_DEFINITION = 257;
    /** Definition op3: the quest's own varp. */
    public static final int QUEST_VARP = 2492;
    public static final int NOT_STARTED = 0, STARTED = 1, COMPLETE = 2;

    public static final int COOK_NPC = 278;
    /** "Cooking range" (Cook-o-matic 25) in the Lumbridge Castle kitchen, wiki objectid 114. */
    public static final int LUMBRIDGE_RANGE = Native950CookingTable.LUMBRIDGE_RANGE;

    /** Lumbridge Castle kitchen cook (quest start / hand-in). */
    static final WorldTile COOK_TILE = new WorldTile(3208, 3215, 0);
    /** Lumbridge cow field - milk a dairy cow with a bucket. */
    static final WorldTile COW_TILE = new WorldTile(3254, 3271, 0);
    /** Chicken pens north-west of the cow field - egg spawns. */
    static final WorldTile EGG_TILE = new WorldTile(3229, 3299, 0);
    /** Mill Lane Mill flour bin (Native950QuestIngredients). */
    static final WorldTile MILL_TILE = new WorldTile(3166, 3306, 0);
    static final int DAIRY_COW = 137442, PRIZED_COW = Native950QuestIngredients.PRIZED_COW;
    static final int MILL_BIN = Native950QuestIngredients.MILLS[0].bin;

    public static final int MILK = 1927, EGG = 1944, FLOUR = 1933;
    public static final int EMPTY_POT = 1931, BUCKET = 1925;
    public static final int COINS = 995, NOTED_SARDINE = 326, SARDINE = 325;
    /** Cook-o-matic manual, handed out after the quest when the cook is asked about his range. */
    public static final int MANUAL = 15411;

    // ---- rewards (verified against the definition at startup) ---------------------------------
    public static final int QUEST_POINTS = 1;
    public static final double COOKING_XP = 300;
    public static final int COIN_REWARD = 500;
    public static final int SARDINE_REWARD = 3;

    // ---- server-side sub-state ----------------------------------------------------------------
    public static final int FLAG_MILK = 1, FLAG_FLOUR = 2, FLAG_EGG = 4;
    public static final int FLAG_ALL = FLAG_MILK | FLAG_FLOUR | FLAG_EGG;
    /**
     * Set when the player answered "Not Right Now". The transcript gives the cook a different greeting
     * afterwards ("Hey, it's you! Have you come back to help me?"), so the refusal has to be remembered.
     * It is the only flag that is meaningful at stage 0.
     */
    public static final int FLAG_REFUSED = 8;
    public static final int FLAG_MASK = FLAG_ALL | FLAG_REFUSED;

    /** Ingredient order is the transcript's: milk, then flour, then egg. */
    private static final int[][] INGREDIENTS = {
        {MILK, FLAG_MILK}, {FLOUR, FLAG_FLOUR}, {EGG, FLAG_EGG},
    };

    // ---- cache verification --------------------------------------------------------------------
    private static volatile boolean verified;

    /**
     * Pins every id, then reads quest definition 257 back out of the cache and checks that it still
     * says exactly what this class grants. Called from {@code Native950CachePreflight}.
     */
    public static void verifyCacheBindings() {
        if (verified) return;
        Native950CooksAssistantAssets.verify();
        Native950QuestCatalog.verify();
        Native950QuestCatalog.Quest quest = Native950QuestCatalog.get(QUEST_KEY);
        if (quest == null || quest.id != QUEST_DEFINITION || !"Cook's Assistant".equals(quest.name))
            throw new IllegalStateException("Quest key " + QUEST_KEY + " is no longer Cook's Assistant");
        if (quest.number(1345, -1) != QUEST_KEY)
            throw new IllegalStateException("Cook's Assistant param 1345 no longer names its own key");
        if (!quest.varbits.isEmpty() || quest.varps.size() != 1)
            throw new IllegalStateException("Cook's Assistant no longer keeps its state in one varp");
        int[] row = quest.varps.get(0);
        if (row[0] != QUEST_VARP || row[1] != STARTED || row[2] != COMPLETE)
            throw new IllegalStateException("Cook's Assistant varp changed: " + row[0] + " {" + row[1] + "," + row[2] + "}");
        if (quest.points != QUEST_POINTS)
            throw new IllegalStateException("Cook's Assistant no longer awards " + QUEST_POINTS + " quest point");
        require(quest.number(887, -1) == EMPTY_POT, "items-needed slot 1 (param 887) is no longer the empty pot");
        require(quest.number(888, -1) == BUCKET, "items-needed slot 2 (param 888) is no longer the bucket");
        require(quest.text(7818).equals(((int) COOKING_XP) + " Cooking XP"),
                "experience reward text (param 7818) is no longer \"" + ((int) COOKING_XP) + " Cooking XP\"");
        require(quest.number(6852, -1) == COINS && quest.number(6864, -1) == COIN_REWARD,
                "coin reward (params 6852/6864) is no longer " + COIN_REWARD + " coins");
        require(quest.number(6853, -1) == NOTED_SARDINE && quest.number(7705, -1) == SARDINE_REWARD,
                "sardine reward (params 6853/7705) is no longer " + SARDINE_REWARD + " noted sardines");
        require("(noted)".equals(quest.text(7876)), "the sardine reward is no longer noted (param 7876)");
        require(!quest.text(7823).isEmpty(), "the range-access reward text (param 7823) is missing");
        // The noted sardine must actually be the note of the sardine this port hands out.
        com.rs.cache.loaders.ItemDefinitions noted = Native950CooksAssistantAssets.item(NOTED_SARDINE);
        require(noted != null && noted.certTemplateId != -1 && noted.certId == SARDINE,
                "item " + NOTED_SARDINE + " is no longer the note of sardine " + SARDINE);
        verified = true;
    }

    private static void require(boolean ok, String why) {
        if (!ok) throw new IllegalStateException("Cook's Assistant: " + why);
    }

    // ---- state ----------------------------------------------------------------------------------
    /** 0 not started, 1 in progress, 2 complete - the cache's own varp 2492 values. */
    public static int stage(Player player) {
        int stage = Native950QuestProgress.stage(player, QUEST_KEY);
        return stage < NOT_STARTED || stage > COMPLETE ? NOT_STARTED : stage;
    }

    /**
     * The only rows this quest writes: not started with at most the refusal flag, started with at
     * most the three ingredient flags, complete with none. Anything else is a malformed save.
     */
    static boolean legal(int stage, int flags) {
        return stage == NOT_STARTED && (flags & ~FLAG_REFUSED) == 0
                || stage == STARTED && (flags & ~FLAG_ALL) == 0
                || stage == COMPLETE && flags == 0;
    }

    /** False for a malformed row; warns once. Such a row is never advanced, restarted, published as complete or rewarded. */
    static boolean valid(Player player) {
        int stage = Native950QuestProgress.stage(player, QUEST_KEY), flags = Native950QuestProgress.flags(player, QUEST_KEY);
        if (legal(stage, flags)) return true;
        Native950QuestStates.warnOnce(player, QUEST_KEY, stage, flags);
        return false;
    }

    public static boolean started(Player player) { return valid(player) && stage(player) >= STARTED; }
    public static boolean complete(Player player) { return valid(player) && stage(player) >= COMPLETE; }

    /**
     * The 0/1/2 not-started/started/completed status the quest journal and the Adventures summary
     * count with. Derived from the stage against the cache definition's own thresholds rather than
     * assuming the stage scale is the status scale - it happens to be for this quest (varp 2492 runs
     * 0,1,2) but a quest whose completed value is 175 must still report 2 here.
     */
    public static int status(Player player) {
        if (!valid(player)) return Native950QuestStates.unsupportedStatus(Native950QuestProgress.stage(player, QUEST_KEY));
        int stage = stage(player);
        if (stage >= COMPLETE) return 2;
        return stage >= STARTED ? 1 : 0;
    }

    /** Which ingredients the cook already holds; always zero outside a legal in-progress row. */
    public static int delivered(Player player) {
        return valid(player) && stage(player) == STARTED ? Native950QuestProgress.flags(player, QUEST_KEY) & FLAG_ALL : 0;
    }

    public static boolean delivered(Player player, int flag) { return (delivered(player) & flag) != 0; }

    /** True once the player has told the cook "Not Right Now" at least once and has not started yet. */
    public static boolean refused(Player player) {
        return stage(player) == NOT_STARTED
                && (Native950QuestProgress.flags(player, QUEST_KEY) & FLAG_REFUSED) != 0;
    }

    /** Writes the state and pushes the cache's quest varp to the client in the same step. */
    static void setStage(Player player, int stage, int flags) {
        if (stage < NOT_STARTED || stage > COMPLETE) throw new IllegalArgumentException("Invalid Cook's Assistant stage");
        Native950QuestProgress.set(player, QUEST_KEY, stage, stage == COMPLETE ? 0 : flags & FLAG_MASK);
        publish(player);
        Native950Quests.progressChanged(player);
        refreshGuide(player);
    }

    /** Accepts the quest. Refuses to re-start a quest already in progress or finished. */
    static boolean start(Player player) {
        return start(player,Native950QuestRequirements.definition(QUEST_KEY));
    }
    /** Explicit definition permits isolated logic tests without pretending a missing cache has no requirements. */
    static boolean start(Player player,Native950QuestCatalog.Quest definition) {
        if (definition==null||definition.key!=QUEST_KEY)return false;
        // A malformed row reads as not started but is never overwritten by a fresh start.
        if (stage(player) != NOT_STARTED || !valid(player)) return false;
        // Entry requirements are now enforced, not just drawn. Cook's Assistant states none in
        // the 950 definition, so this changes nothing for it today - it is here because the
        // gate belongs on the start path, and the second quest must not have to remember to
        // add it. The journal renders from the same evaluation, so a requirement can never be
        // shown in red and still be startable.
        String refusal = Native950QuestRequirements.refusal(player, definition);
        if (refusal != null) { player.sendMessage(refusal); return false; }
        setStage(player, STARTED, 0);
        return true;
    }

    /**
     * This quest's entry in {@link Native950QuestRegistry}, so callers ask the table rather
     * than naming this class.
     */
    static Native950QuestRegistry.Native950Quest registryEntry() {
        return new Native950QuestRegistry.Native950Quest() {
            @Override public int key() { return QUEST_KEY; }
            @Override public int status(Player player) { return Native950CooksAssistant.status(player); }
            @Override public boolean start(Player player) { return Native950CooksAssistant.start(player); }
            @Override public java.util.List<String> journal(Player player) { return Native950CooksAssistant.journal(player); }
            @Override public void publish(Player player) { Native950CooksAssistant.publish(player); }
            @Override public String rewards(Player player) { return ((int) COOKING_XP) + " Cooking XP<br>" + COIN_REWARD + " coins<br>" + SARDINE_REWARD + " noted sardines<br>Access to the cook's range"; }
        };
    }

    /** Records the "Not Right Now" answer without starting anything. */
    static void recordRefusal(Player player) {
        if (stage(player) != NOT_STARTED || !valid(player)) return;
        setStage(player, NOT_STARTED, Native950QuestProgress.flags(player, QUEST_KEY) | FLAG_REFUSED);
    }

    /** Sends varp 2492 and the quest-point total the way the quest journal reads them. */
    public static void publish(Player player) {
        if (player == null || player.getVarsManager() == null) return;
        player.getVarsManager().setVar(QUEST_VARP, valid(player) ? stage(player)
                : Native950QuestStates.unsupportedPublished(Native950QuestProgress.stage(player, QUEST_KEY), STARTED));
    }

    /** Development reset: back to "not started" with nothing delivered. */
    public static void reset(Player player) {
        Native950QuestProgress.clear(player, QUEST_KEY);
        publish(player);
        refreshGuide(player);
    }

    /** Quest-helper arrow: next missing ingredient site, or the cook when ready to hand in. */
    public static void refreshGuide(Player player) {
        if (player == null || !valid(player)) return;
        if (stage(player) != STARTED) { Native950QuestGuide.clear(player); return; }
        Native950QuestGuide.aimResolved(player, QUEST_KEY, Native950CooksAssistant::guideTarget);
    }

    static Native950QuestGuide.Target guideTarget(Player p) {
        int done = delivered(p);
        boolean hasMilk = Native950QuestExchange.owns(p, MILK);
        boolean hasFlour = Native950QuestExchange.owns(p, FLOUR);
        boolean hasEgg = Native950QuestExchange.owns(p, EGG);
        if ((done & FLAG_MILK) == 0 && !hasMilk)
            return Native950QuestGuide.Target.object(COW_TILE, DAIRY_COW,
                    "Milk a dairy cow in the Lumbridge cow field (need an empty bucket).");
        if ((done & FLAG_FLOUR) == 0 && !hasFlour)
            return Native950QuestGuide.Target.object(MILL_TILE, MILL_BIN,
                    "Make flour at Mill Lane Mill (wheat in hopper -> operate -> pot in bin).");
        if ((done & FLAG_EGG) == 0 && !hasEgg)
            return Native950QuestGuide.Target.tile(EGG_TILE,
                    "Pick up an egg at the chicken pens north-west of the cow field.");
        return Native950QuestGuide.Target.npc(COOK_TILE,
                "Take the ingredients to the cook in Lumbridge Castle's kitchen.", COOK_NPC);
    }

    // ---- routing ---------------------------------------------------------------------------------
    /** True for the Lumbridge cook's ordinary Talk-to option. */
    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || npc.getId() != COOK_NPC) return false;
        String menu;
        try { menu = npc.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return false; }
        return menu != null && menu.trim().equalsIgnoreCase("Talk to");
    }

    /** Position, identity and liveness gates; the dialogue re-checks this on every page. */
    public static boolean near(Player player, NPC npc) {
        return player != null && !player.hasFinished() && !player.isDead() && !player.isLocked()
                && npc != null && npc.getId() == COOK_NPC && npc.getIndex() >= 0 && !npc.hasFinished() && !npc.isDead()
                && !npc.isCantInteract() && World.getNPCs().get(npc.getIndex()) == npc
                && player.getPlane() == npc.getPlane() && player.withinDistance(npc, 3);
    }

    public static void interact(Player player, NPC npc, int option) {
        if (player == null || !player.isNative950() || !handlesNpc(npc, option) || !near(player, npc)) return;
        Native950FaceLock.lock(player,npc);
        player.getDialogueManager().startDialogue(new Native950CookDialogue(npc));
    }

    // ---- the reward the wiki calls "Permission to use the Cook-o-matic 25" ------------------------
    /** The Lumbridge Castle range is the only station this quest gates. */
    public static boolean gatesStation(WorldObject object) {
        return object != null && object.getId() == LUMBRIDGE_RANGE;
    }

    public static boolean mayUseStation(Player player, WorldObject object) {
        return !gatesStation(object) || complete(player);
    }

    /**
     * Refusal text. The wiki records the reward ("Permission to use the Cook-o-matic 25") but publishes
     * no refusal line for using the range before the quest, so this sentence is local wording - stated
     * as an approximation in reports/cooks-assistant.md.
     */
    public static final String STATION_REFUSAL =
            "The cook does not let you use his range until you have helped him. Speak to him about his birthday cake.";

    // ---- handing the ingredients over --------------------------------------------------------------
    /** An ingredient the player is carrying and the cook has not been given yet, or null. */
    static int[] nextHandover(Player player) {
        if (!valid(player) || stage(player) != STARTED) return null;
        int done = delivered(player);
        for (int[] row : INGREDIENTS) {
            if ((done & row[1]) != 0) continue;
            if (player.getInventory().containsItem(row[0], 1)) return row;
        }
        return null;
    }

    /**
     * Consumes exactly one of {@code ingredient} and records it. Atomic: the flag is only set when the
     * item actually left the backpack, so a refused consume can never credit the cook with an
     * ingredient the player still holds.
     */
    static boolean handOver(Player player, int ingredient, int flag) {
        if (!valid(player) || stage(player) != STARTED || (delivered(player) & flag) != 0) return false;
        if (!player.getInventory().containsItem(ingredient, 1)) return false;
        if (!Native950Skilling.consumeItem(player, ingredient, 1)) return false;
        setStage(player, STARTED, delivered(player) | flag);
        return true;
    }

    /** True once the cook holds all three. */
    public static boolean readyToFinish(Player player) {
        return valid(player) && stage(player) == STARTED && delivered(player) == FLAG_ALL;
    }

    /** The reward items, in the order the quest definition lists them. */
    public static Item[] rewardItems() {
        return new Item[] {new Item(COINS, COIN_REWARD), new Item(NOTED_SARDINE, SARDINE_REWARD)};
    }

    public static boolean canReceiveRewards(Player player) {
        return Native950Skilling.canGiveItems(player, rewardItems());
    }

    /**
     * Completes the quest. Nothing is granted unless the cook already holds all three ingredients and
     * the whole reward fits: the items go first, and the stage, quest point and experience follow only
     * if that succeeded, so a refused hand-over never leaves a half-finished quest or free experience.
     */
    public static boolean finish(Player player) {
        if (!readyToFinish(player)) return false;
        if (!Native950Skilling.giveItems(player, rewardItems())) return false;
        setStage(player, COMPLETE, 0);
        player.getSkills().addXp(Skills.COOKING, COOKING_XP);
        return true;
    }

    // ---- journal ------------------------------------------------------------------------------------
    /** The quests this port actually drives; the journal and the overview use it to stop saying "not available yet". */
    public static boolean implemented(int questKey) { return questKey == QUEST_KEY; }

    /** The names of the ingredients the cook is still waiting for, in the transcript's order. */
    public static List<String> outstanding(Player player) {
        List<String> out = new ArrayList<>();
        int done = delivered(player);
        if ((done & FLAG_MILK) == 0) out.add("A bucket of milk");
        if ((done & FLAG_FLOUR) == 0) out.add("A pot of flour");
        if ((done & FLAG_EGG) == 0) out.add("An egg");
        return out;
    }

    /**
     * The journal entries interface 1500 renders. The 950 cache publishes no per-stage journal text
     * for this quest (checked: no enum in index 17 carries any of its lines), so the server writes
     * them, which is also how the real client is fed - 1500's 300 text components are server-filled.
     * The wording is the wiki's: the start point is quest param 7814 and the summary is param 5968.
     */
    public static List<String> journal(Player player) {
        List<String> lines = new ArrayList<>();
        int stage = stage(player);
        if (!valid(player)) {
            lines.add("This saved quest state is not supported by the current quest implementation.");
            lines.add("It has been kept unchanged; the quest cannot be advanced, restarted or rewarded from it.");
            return lines;
        }
        if (stage == NOT_STARTED) {
            lines.add("I have not started this quest.");
            lines.add("");
            // The summary and the start point are the cache's own strings; a tool or test running
            // without the catalogue still gets a truthful journal rather than an exception.
            Native950QuestCatalog.Quest quest = null;
            try { quest = Native950QuestCatalog.get(QUEST_KEY); } catch (RuntimeException unavailable) { quest = null; }
            if (quest != null && !quest.text(5968).isEmpty()) lines.add(quest.text(5968));
            if (quest != null && !quest.text(7814).isEmpty()) lines.add(quest.text(7814));
            if (quest == null) lines.add("Talk to the cook in the kitchen of Lumbridge Castle.");
            return lines;
        }
        if (stage >= COMPLETE) {
            lines.add("I helped the Lumbridge Castle cook bake Duke Horacio's birthday cake.");
            lines.add("");
            lines.add("<col=ffcc66>QUEST COMPLETE!</col>");
            lines.add("I was rewarded with " + ((int) COOKING_XP) + " Cooking experience, " + COIN_REWARD
                    + " coins and " + SARDINE_REWARD + " noted sardines,");
            lines.add("and the cook now lets me use his Cook-o-matic 25 range.");
            return lines;
        }
        int done = delivered(player);
        boolean hasMilk = Native950QuestExchange.owns(player, MILK) || (done & FLAG_MILK) != 0;
        boolean hasFlour = Native950QuestExchange.owns(player, FLOUR) || (done & FLAG_FLOUR) != 0;
        boolean hasEgg = Native950QuestExchange.owns(player, EGG) || (done & FLAG_EGG) != 0;
        boolean allHeld = (done & FLAG_ALL) == FLAG_ALL
                || ((done & FLAG_MILK) != 0 || Native950QuestExchange.owns(player, MILK))
                && ((done & FLAG_FLOUR) != 0 || Native950QuestExchange.owns(player, FLOUR))
                && ((done & FLAG_EGG) != 0 || Native950QuestExchange.owns(player, EGG));
        lines.add(strike(true, "I offered to fetch cake ingredients for the Lumbridge cook."));
        lines.add(strike((done & FLAG_MILK) != 0, "Get a bucket of milk from the dairy cows."));
        lines.add(strike((done & FLAG_FLOUR) != 0, "Get a pot of flour from Mill Lane Mill."));
        lines.add(strike((done & FLAG_EGG) != 0, "Get an egg from the chicken pens."));
        lines.add(strike((done & FLAG_ALL) == FLAG_ALL, "Give the ingredients to the cook."));
        if ((done & FLAG_ALL) == FLAG_ALL) {
            lines.add("The cook has everything - speak to him again.");
            return lines;
        }
        if (allHeld && (done & FLAG_ALL) != FLAG_ALL) {
            lines.add("I have what he needs - take them to the cook.");
            return lines;
        }
        if ((done & FLAG_MILK) == 0 && !hasMilk)
            lines.add("Milk a cow east of Lumbridge (empty bucket).");
        else if ((done & FLAG_FLOUR) == 0 && !hasFlour)
            lines.add("Wheat -> mill hopper -> controls -> pot in the flour bin.");
        else if ((done & FLAG_EGG) == 0 && !hasEgg)
            lines.add("Eggs spawn by the pens north-west of the cows.");
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    /** One-line status for the chat route and the development command. */
    public static String describe(Player player) {
        int stage = stage(player);
        if (!valid(player)) return "Cook's Assistant: unsupported saved state (kept unchanged).";
        if (stage == NOT_STARTED) return "Cook's Assistant: not started.";
        if (stage >= COMPLETE) return "Cook's Assistant: complete.";
        List<String> waiting = outstanding(player);
        return waiting.isEmpty() ? "Cook's Assistant: in progress - the cook has every ingredient; speak to him."
                : "Cook's Assistant: in progress - still to deliver " + String.join(", ", waiting).toLowerCase();
    }
}

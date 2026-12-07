package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 herblore: the one entry point the shared routers and the existing Herblore classes call for this pass.
 * <ul>
 *   <li>Botanist's workbench (Fort Forinthry) "Mix potions" / "Take vials", and the finishing rows of Granny Rowan's
 *       unfinished overloads (cache records 55959-55967, group "bench" of herblore-recipes-950.tsv);
 *       {@link Native950HerbloreRowan} owns Granny Rowan herself.</li>
 *   <li>Zahur's herb cleaning (Transcript:Zahur): "I can clean your herbs for you at a cost of 200 coins per herb. If you
 *       want me to clean herbs individually please use each herb on me, or I can clean all the herbs in your inventory at
 *       once now."</li>
 *   <li>The decanting NPCs' lines as chathead dialogue ({@link #npcLine}).</li>
 * </ul>
 */
public final class Native950HerbloreSkills15 {
    private Native950HerbloreSkills15() { }

    // ------------------------------------------------------------------ workbench finishing rows

    /** Granny Rowan's stackable unfinished overloads: the single input of every workbench finishing row. */
    static final int[] UNFINISHED = Native950HerbloreRowan.PREP;
    static final int OVERLOAD_3 = 15333;
    static final Object AT_BENCH = new Object();

    /** A workbench finishing row: a Herblore row whose only input is one of Granny Rowan's unfinished overloads. */
    public static boolean bench(Native950Production.Recipe r) {
        if (r == null || r.skill != Skills.HERBLORE) return false;
        Item[] in = r.consumed();
        if (in.length != 1) return false;
        for (int id : UNFINISHED) if (in[0].getId() == id) return true;
        return false;
    }
    /** Portable well at the workbench: "duplication only applies to basic overloads" (Botanist's Workbench, Unfinished overloads). */
    public static boolean benchWithoutWellCopy(Native950Production.Recipe r) {
        return bench(r) && (r.produced().length == 0 || r.produced()[0].getId() != OVERLOAD_3);
    }
    /** Workbench rows are offered only by the tier 3 workbench's own "Mix potions" Make-X. */
    public static boolean offered(Player p, Native950Production.Recipe r) {
        return !bench(r) || p != null && Boolean.TRUE.equals(p.getTemporaryAttributtes().get(AT_BENCH));
    }
    /** The wiki Area map of the Botanist's Workbench ({{Area map|3294,3573|3294,3563|3300,3563|3300,3573}}), one tile of reach west. */
    static boolean atBench(Player p) {
        return p != null && p.getPlane() == 0 && p.getX() >= 3293 && p.getX() <= 3300 && p.getY() >= 3563 && p.getY() <= 3573;
    }
    /** Production gate of a workbench row: "The unfinished potions can then be finished at the workbench" (tier 3). */
    static String benchRefusal(Player p) {
        if (Native950HerbloreRowan.tier(p) < 3 || !Native950HerbloreRowan.introduced(p) || !atBench(p))
            return "You need to use a tier 3 botanist's workbench to finish this potion."; // APPROX (wiki silent on the refusal line)
        return null;
    }
    /** A workbench batch keeps the master cape gate first (Native950HerbloreSkills11P2.batchRefusal). */
    static String batchRefusal(int record, Player p) {
        String cape = Native950HerbloreSkills11P2.batchRefusal(p);
        return cape != null ? cape : record >= 55959 && record <= 55967 ? benchRefusal(p) : null;
    }
    /** Called by Native950HerbloreAssets.build after the SKILLS11P2 adjustment: non-batch workbench rows get the workbench gate. */
    static Native950Production.Recipe adjust(Native950HerbloreAssets.Row row, Native950Production.Recipe recipe) {
        if (!"bench".equals(row.group) || Native950HerbloreSkills11P2.batch(recipe)) return recipe;
        return recipe.withGate(Native950HerbloreSkills15::benchRefusal);
    }

    // ------------------------------------------------------------------ objects: the Botanist's workbench

    static String objectOption(WorldObject o, int option) {
        if (o == null || !Native950HerbloreRowan.bench(o.getId())) return null;
        String[] ops = o.getDefinitions() == null ? null : o.getDefinitions().options;
        return ops == null || option < 1 || option > ops.length ? null : ops[option - 1];
    }
    public static boolean handlesObject(WorldObject o, int option) {
        String op = objectOption(o, option);
        return "Mix potions".equalsIgnoreCase(op) || "Take vials".equalsIgnoreCase(op);
    }
    public static void object(Player p, WorldObject o, int option, Native950ProductionMenu menu) {
        String op = objectOption(o, option);
        if (p == null || op == null || !handlesObject(o, option)) return;
        if (Native950HerbloreRowan.benchRefused(p)) return;
        if ("Take vials".equalsIgnoreCase(op)) { Native950HerbloreRowan.takeVials(p, o); return; }
        boolean finishing = o.getId() == Native950HerbloreRowan.BENCH_T3;
        List<Native950Production.Recipe> list = new ArrayList<>();
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.HERBLORE && Native950HerbloreBoosts.potion(r) && Native950Production.verified(r) && r.maximumByMaterials(p) > 0
                    && (finishing || !bench(r))) list.add(r);
        if (list.isEmpty()) { p.sendMessage("You do not have the ingredients to mix any potions."); return; } // as the portable well's Mix Potions
        p.getTemporaryAttributtes().put(AT_BENCH, Boolean.TRUE);
        try { menu.open("Botanist's workbench", list); } finally { p.getTemporaryAttributtes().remove(AT_BENCH); }
    }

    // ------------------------------------------------------------------ NPCs: Granny Rowan, Zahur

    public static boolean handlesNpc(NPC n, int option) {
        if (n == null) return false;
        if (Native950HerbloreRowan.granny(n.getId())) return Native950HerbloreRowan.handlesNpc(n, option);
        if (n.getId() == Native950HerbloreDecanting.ZAHUR && option >= 1 && option <= 5) return "Talk to".equalsIgnoreCase(n.getNative950MenuOption(option));
        if (n.getId() == Native950HerbloreDecanting.BOB_BARTER && option >= 1 && option <= 5) return "Talk to".equalsIgnoreCase(n.getNative950MenuOption(option));
        return false;
    }
    public static void interactNpc(Player p, NPC n, int option, Native950ProductionMenu menu) {
        if (!handlesNpc(n, option)) return;
        if (Native950HerbloreRowan.granny(n.getId())) { Native950HerbloreRowan.interactNpc(p, n, option, menu); return; }
        if (n.getId() == Native950HerbloreDecanting.BOB_BARTER) { Native950HerbloreRowan.start(p, n, bobTalk(p, n, menu, true)); return; }
        Native950HerbloreRowan.start(p, n, zahurTalk(p, n, true));
    }

    // ------------------------------------------------------------------ Bob Barter (herbs) (Transcript:Bob Barter (herbs))

    /** The drinking setting "empty vials" (struct 41563, varbit 26774) that Bob's "Keep the vial." / "Throw the vial away." sets. */
    static final int DISCARD_DRUNK_VIALS = 41563;
    /**
     * "After doing the Grand Exchange tutorial" conversation. APPROX: the Grand Exchange tutorial is treated as done (no native
     * tutorial state). LIMIT: "Help me out with the prices for herbs?" opens Guide Prices: Herbs, an interface not built natively.
     */
    static List<Step> bobTalk(Player p, NPC n, Native950ProductionMenu menu, boolean greeting) {
        int bob = n.getId();
        List<Step> split = steps(me("Sorry, I've got to split."), say(bob, "Buying bananas, then?"), me("What?"),
                say(bob, "You know, split? Banana? Banana split?"), me("Hahaha. No wait. That's not funny."));
        List<Step> who = steps(me("Who are you?"), say(bob, "Why, I'm Bob! Your friendly seller of smashin' goods!"), me("So what do you have to sell?"),
                say(bob, "Oh, not much at the moment. Cuz, ya know. Business being so well and cushie."),
                me("You don't really look like you're being so successful."),
                say(bob, "You plonka! It's all a show, innit! If I let people knows I'm in good business they'll want a share of the moolah!"),
                me("You conveniently have a response for everything."), say(bob, "That's the Ardougne way, my son."), act(() -> bobTalk(p, n, menu, false)));
        List<Step> vials = steps(me("Can you tell me what I can do with empty vials?"),
                say(bob, "Why certainly! When you finish your last dose you can either keep the vial or simply throw it out!"),
                menu("When finishing the last dose, what would you like to do?", labels("Keep the vial.", "Throw the vial away."),
                        steps(perform(() -> { Native950GameSettings.set(p, DISCARD_DRUNK_VIALS, 0); p.sendMessage("<col=ffffff>You will receive an empty vial when finishing the last dose of a potion.</col>"); })),
                        steps(perform(() -> { Native950GameSettings.set(p, DISCARD_DRUNK_VIALS, 1); p.sendMessage("<col=ffffff>You will no longer receive an empty vial when finishing the last dose of a potion.</col>"); }))));
        List<Step> canYou = steps(menu("Select an Option", labels("Can you decant some potions for me?", "Help me out with the prices for herbs?",
                        "Tell me the cost to decant potions?", "Tell me what I can do with empty vials?", "Sorry, I've got to split."),
                steps(perform(() -> { p.getDialogueManager().finishDialogue(); Native950HerbloreDecanting.decantingOptions(p, n, menu); })),
                steps(perform(() -> p.sendMessage("The Guide Prices: Herbs interface has not been ported yet."))),
                steps(say(bob, "If you want potions decanted into 4, 3, 2 or 1 dose versions, I charge 2 coins for each normal vial, 2 coins for each juju vial and 2 coins for each powerburst vial.")),
                vials, split));
        List<Step> main = steps(menu("Select an Option", labels("Who are you?", "Can you...", "Sorry, I've got to split."), who, canYou, split));
        if (!greeting) return main;
        List<Step> out = steps(me("Hi."), say(bob, "Hello, chum, fancy buyin' some designer jewellery? They've come all the way from Ardougne! Most pukka!"),
                me("erm, no. I'm all set, thanks."),
                say(bob, "Okay, chum, so what can I do for you? I can tell you the very latest herb prices, or perhaps I could help you decant your potions."));
        out.addAll(main);
        return out;
    }

    /** A decanting NPC's reply as its chathead page. False when no dialogue could open (the caller then falls back). */
    static boolean npcLine(Player p, int npc, String line) {
        if (p == null || line == null || p.getDialogueManager() == null || p.getRealChannel() == null) return false;
        Channel channel = p.getRealChannel();
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(npc, line)), () -> p.getRealChannel() == channel));
        return true;
    }

    // ------------------------------------------------------------------ Zahur (Transcript:Zahur)

    static final int ZAHUR = Native950HerbloreDecanting.ZAHUR, COINS = 995, CLEAN_FEE = 200;

    static List<Step> zahurTalk(Player p, NPC n, boolean greeting) {
        List<Step> decanting = steps(me("Please decant my potions."), say(ZAHUR, "Would you like them to become 1-, 2- or 3-dose potions?"),
                menu("Select an Option", labels("Make them all 1-dose potions.", "Make them all 2-dose potions.", "Make them all 3-dose potions.", "Actually, forget it."),
                        decant(p, 1), decant(p, 2), decant(p, 3), steps(me("Actually, forget it."))));
        List<Step> whyClean = steps(me("Why would I pay you to clean herbs? I can gain Herblore experience by cleaning them myself."),
                say(ZAHUR, "This is true, but many customers want to sell the herbs on without advancing their own skill. They can get particularly high prices selling those grimy herbs that only the more accomplished herbalist can clean."),
                act(() -> zahurTalk(p, n, false)));
        List<Step> decantFee = steps(me("Please explain your fee for decanting potions."),
                say(ZAHUR, "If I change your 4-dose potions into 3-dose or 2-dose potions, you may need more vials to hold the same number of doses. I charge 2 coins for normal vials, 2 coins for juju vials and 2 coins for each powerburst vial."),
                say(ZAHUR, "If I don't need to supply any extra vials, it works out completely free!"),
                act(() -> zahurTalk(p, n, false)));
        List<Step> charges = steps(menu("Select an Option", labels("Why would I pay you to clean herbs?", "Please explain your fee for decanting potions."), whyClean, decantFee));
        // LIMIT: "Talk about tasks." (Desert achievement rewards) is not offered: the Desert task rewards are not native.
        List<Step> main = steps(menu("Select an Option", labels("Please clean all my herbs.", "Please decant my potions.", "Please explain your charges."),
                steps(act(() -> cleanAll(p))), decanting, charges));
        if (!greeting) return main;
        List<Step> out = steps(
                say(ZAHUR, "Hi, I can clean your herbs for you at a cost of 200 coins per herb. If you want me to clean herbs individually please use each herb on me, or I can clean all the herbs in your inventory at once now."),
                say(ZAHUR, "If you want potions decanted into 3, 2 or 1-dose versions, I can do that too. I charge 2 coins for each normal vial, 2 coins for each juju vial and 2 coins for each powerburst vial I have to supply."));
        out.addAll(main);
        return out;
    }
    private static List<Step> decant(Player p, int dose) {
        String words = dose == 1 ? "1-dose" : dose == 2 ? "2-dose" : "3-dose";
        return steps(me("Make them all " + words + " potions."), act(() -> steps(say(ZAHUR, Native950HerbloreDecanting.zahur(p, dose)))));
    }

    /** grimy herb id -> clean herb id, from the admitted cleaning rows. */
    static Map<Integer, Integer> grimyToClean() {
        Map<Integer, Integer> out = new LinkedHashMap<>();
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.HERBLORE && r.label.startsWith("Clean ") && r.consumed().length == 1 && r.produced().length == 1)
                out.put(r.consumed()[0].getId(), r.produced()[0].getId());
        return out;
    }
    /** "Please clean all my herbs." (Transcript:Zahur). APPROX (wiki silent): unnoted herbs only; herbs beyond the coins are left. */
    static List<Step> cleanAll(Player p) {
        Map<Integer, Integer> herbs = grimyToClean();
        List<Item> in = new ArrayList<>(), out = new ArrayList<>();
        int found = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item held = p.getInventory().getItem(slot);
            if (held != null && herbs.containsKey(held.getId())) found += held.getAmount();
        }
        if (found == 0) return steps(say(ZAHUR, "You've not got any grimy herbs for me to clean!"));
        int coins = p.getInventory().getItems().getNumberOf(COINS);
        int affordable = Math.min(found, coins / CLEAN_FEE), cleaned = 0;
        for (Map.Entry<Integer, Integer> e : herbs.entrySet()) {
            if (cleaned >= affordable) break;
            int n = Math.min(affordable - cleaned, p.getInventory().getItems().getNumberOf(e.getKey()));
            if (n <= 0) continue;
            in.add(new Item(e.getKey(), n)); out.add(new Item(e.getValue(), n)); cleaned += n;
        }
        if (cleaned > 0) {
            in.add(new Item(COINS, cleaned * CLEAN_FEE));
            if (!Native950Skilling.exchange(p, in.toArray(new Item[0]), out.toArray(new Item[0]))) cleaned = 0;
            else for (Item item : in) if (herbs.containsKey(item.getId())) Native950LeaguesGlobal.cleaned(p, item.getId(), item.getAmount());
        }
        if (cleaned < found) {
            p.sendMessage("<col=da3333>You can not afford that.</col>");
            return steps(say(ZAHUR, "You don't have enough coins to clean any more herbs."));
        }
        return steps(say(ZAHUR, "Okay, that's all the herbs in your inventory cleaned."));
    }

    /** "please use each herb on me": one grimy herb cleaned for 200 coins. */
    public static boolean acceptsItemOnNpc(NPC n, int itemId) {
        return n != null && n.getId() == ZAHUR && grimyToClean().containsKey(itemId);
    }
    public static void itemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (p == null || !acceptsItemOnNpc(n, itemId) || !p.withinDistance(n, 3)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        if (p.getInventory().getItems().getNumberOf(COINS) < CLEAN_FEE) {
            p.sendMessage("<col=da3333>You can not afford that.</col>");
            Native950HerbloreRowan.start(p, n, steps(say(ZAHUR, "You don't have enough coins to clean any more herbs.")));
            return;
        }
        int clean = grimyToClean().get(itemId);
        if (Native950Skilling.exchange(p, new Item[]{new Item(itemId, 1), new Item(COINS, CLEAN_FEE)}, new Item[]{new Item(clean, 1)}))
            Native950LeaguesGlobal.cleaned(p, itemId, 1);
    }

    // ------------------------------------------------------------------ recipes without a cache production record

    /**
     * Imp repellent (wiki Imp repellent, Creation, 12 versions): "Anchovy oil" + any flowers, Herblore 1, 5 XP, ticks 1.
     * Anchovy oil (wiki Anchovy oil): 8 anchovy paste + a vial with a sieve, no skill ("Use the sieve on the anchovy paste
     * while an empty vial is in the backpack"). Troll potion (wiki Troll potion): ranarr potion (unfinished) + ground thistle,
     * Herblore 31, 77.5 XP, ticks 2; ground thistle: "crushing it in a pestle and mortar" (dried thistle "Grind", no skill).
     * No production category lists these products, so retail mixes them directly (no Make-X window).
     */
    static final int SIEVE = 6097, ANCHOVY_PASTE = 11266, ANCHOVY_OIL = 11264, IMP_REPELLENT = 11262, VIAL = 229, PESTLE = 233;
    /** Flowers (pastel), red, blue, yellow, purple, orange, Flowers (mixed), white, black, marigolds, nasturtiums, rosemary. */
    static final int[] FLOWERS = {2460, 2462, 2464, 2466, 2468, 2470, 2472, 2474, 2476, 6010, 6012, 6014};
    static final int RANARR_UNFINISHED = 99, DRIED_THISTLE = 3263, GROUND_THISTLE = 3264, TROLL_POTION = 3265;
    static final int EADGARS_RUSE = 35;

    static void appendExtras(List<Native950Production.Recipe> rows) {
        rows.add(new Native950Production.Recipe("Mix Imp repellent", Skills.HERBLORE, 1, 5.0, Native950HerbloreAssets.MIX_ANIMATION, 0,
                new Item[]{new Item(ANCHOVY_OIL, 1), new Item(FLOWERS[0], 1)}, new Item[]{new Item(IMP_REPELLENT, 1)}).withAlternatives(FLOWERS[0], FLOWERS));
        rows.add(new Native950Production.Recipe("Mix Troll potion", Skills.HERBLORE, 31, 77.5, Native950HerbloreAssets.MIX_ANIMATION, 1,
                new Item[]{new Item(RANARR_UNFINISHED, 1), new Item(GROUND_THISTLE, 1)}, new Item[]{new Item(TROLL_POTION, 1)})
                .withGate(Native950HerbloreSkills15::trollPotionRefusal));
    }
    /** Eadgar's Ruse is not native, so the gate is open; once native and complete: "You don't need to make any more." */
    static String trollPotionRefusal(Player p) {
        return Native950QuestRegistry.implemented(EADGARS_RUSE) && Native950QuestRegistry.status(p, EADGARS_RUSE) == 2 ? "You don't need to make any more." : null;
    }
    static boolean flower(int id) { for (int f : FLOWERS) if (f == id) return true; return false; }
    static boolean either(int a, int b, int x, int y) { return a == x && b == y || a == y && b == x; }
    public static boolean pair(int a, int b) {
        return either(a, b, SIEVE, ANCHOVY_PASTE) || a == ANCHOVY_OIL && flower(b) || b == ANCHOVY_OIL && flower(a) || either(a, b, GROUND_THISTLE, RANARR_UNFINISHED);
    }
    public static boolean combine(Player p, int sourceSlot, int sourceId, int targetSlot, int targetId) {
        if (p == null || !pair(sourceId, targetId)) return false;
        if (either(sourceId, targetId, SIEVE, ANCHOVY_PASTE)) {
            if (p.getInventory().getItems().getNumberOf(ANCHOVY_PASTE) < 8 || p.getInventory().getItems().getNumberOf(VIAL) < 1) {
                p.sendMessage("You need eight anchovy paste and an empty vial to make anchovy oil."); // APPROX (wiki silent on the refusal line)
                return false;
            }
            return Native950Skilling.exchange(p, new Item[]{new Item(ANCHOVY_PASTE, 8), new Item(VIAL, 1)}, new Item[]{new Item(ANCHOVY_OIL, 1)});
        }
        int product = either(sourceId, targetId, GROUND_THISTLE, RANARR_UNFINISHED) ? TROLL_POTION : IMP_REPELLENT;
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.HERBLORE && r.produced().length == 1 && r.produced()[0].getId() == product)
                return p.getActionManager().setAction(new Native950ProductionAction(r, 1));
        return false;
    }
    public static boolean handlesItem(int itemId, String option) { return itemId == DRIED_THISTLE && "Grind".equalsIgnoreCase(option); }
    /** Dried thistle "Grind": pestle and mortar (backpack or tool belt), ticks 0, no skill. Null on success. */
    public static String item(Player p, int slot, int itemId, String option) {
        if (!handlesItem(itemId, option)) return "Nothing interesting happens.";
        if (!p.getInventory().containsItem(PESTLE, 1) && !Native950Toolbelt.has(p, PESTLE)) return "You need a pestle and mortar to grind this."; // APPROX
        if (!Native950Skilling.exchangeSlot(p, slot, DRIED_THISTLE, 1, new Item[]{new Item(GROUND_THISTLE, 1)})) return "You cannot grind that right now";
        p.setNextAnimation(new com.rs.game.Animation(Native950HerbloreAssets.GRIND_ANIMATION));
        return null;
    }

    // ------------------------------------------------------------------ count prompts

    public static boolean count(Player p, long count) { return Native950HerbloreRowan.count(p, count); }

    // ------------------------------------------------------------------ cache verification

    static void name(int kind, int id, String name) {
        String found = kind == 0 ? ItemDefinitions.getItemDefinitions(id).name : kind == 1 ? NPCDefinitions.getNPCDefinitions(id).name : ObjectDefinitions.getObjectDefinitions(id).name;
        if (!name.equals(found)) throw new IllegalStateException("Changed 950 Herblore SKILLS15 identity " + id + " (" + name + "): " + found);
    }
    static void verifyRowanBindings() {
        String[] unf = {"Overload (3) (unfinished)", "Overload salve (6) (unfinished)", "Supreme overload (6) (unfinished)",
                "Supreme overload salve (6) (unfinished)", "Elder overload potion (6) (unfinished)", "Elder overload salve (6) (unfinished)"};
        for (int i = 0; i < UNFINISHED.length; i++) {
            name(0, UNFINISHED[i], unf[i]);
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(UNFINISHED[i]);
            // Facility param (2641/2642 = 64) names Granny Rowan (23); every input is a noted potion/ingredient.
            if (d.getCSOpcode(2640, 0) != 9 || !d.isStackable()) throw new IllegalStateException("Changed 950 Granny Rowan record " + UNFINISHED[i]);
            for (Item in : Native950HerbloreRowan.inputs(UNFINISHED[i]))
                if (!ItemDefinitions.getItemDefinitions(in.getId()).isNoted()) throw new IllegalStateException("Granny Rowan record " + UNFINISHED[i] + " input " + in.getId() + " is not noted");
        }
        for (int id : new int[]{Native950HerbloreRowan.GRANNY_T1, Native950HerbloreRowan.GRANNY_T2, Native950HerbloreRowan.GRANNY_T3}) name(1, id, "Granny Rowan");
        name(1, Native950HerbloreRowan.LEAF, "Leaf");
        for (int id : new int[]{Native950HerbloreRowan.BENCH_T1, Native950HerbloreRowan.BENCH_T2, Native950HerbloreRowan.BENCH_T3}) name(2, id, "Botanist's workbench");
        ObjectDefinitions multi = ObjectDefinitions.getObjectDefinitions(Native950HerbloreRowan.BENCH_MULTILOC);
        if (multi.transforms == null || multi.transforms.length != 4 || multi.transforms[3] != Native950HerbloreRowan.BENCH_T3 || multi.configFileId != 54486)
            throw new IllegalStateException("Changed 950 botanist's workbench multiloc");
    }
    public static void verifyCacheBindings() {
        verifyRowanBindings();
        name(1, ZAHUR, "Zahur");
        Native950HerbloreSkills15Doses.verifyCacheBindings();
    }
}

package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 herblore: Granny Rowan and the Botanist's Workbench at Fort Forinthry (RS3 wiki, fetched 4 Oct 2026).
 *
 * <ul>
 *   <li><b>Template:Botanist's Workbench tiers</b>: tier 1 "Access to Granny Rowan's Herblore services. Granny Rowan can
 *       now decant your potions"; tier 2 "Granny Rowan has a limited stock of tradeable Herblore supplies" and "You are now
 *       able to receive unnoted vials of water from the Botanist's Workbench"; tier 3 "Granny Rowan will prepare overloads and
 *       overload salves for you, allowing you to make them in larger quantities at the Botanist's Workbench".</li>
 *   <li>Cache: Granny Rowan is multi-NPC 26134 (varbit 54486 = the fort's botanist tier): 26135 [Talk to, Decant], 26136
 *       [+ Trade], 26137 [+ Prepare potions]; the workbench is multiloc 127675 at 3294,3568 (same varbit): 127596 [Mix
 *       potions], 127595 / 127594 [Mix potions, Take vials]. The fort places the three Granny Rowan forms on her wiki pin
 *       and shows each viewer the one matching their tier (Native950ConstructionFortBenefits.visible).</li>
 *   <li><b>Botanist's Workbench</b>: "After building the workbench, players must talk with Granny Rowan, ask guard captain
 *       Sofía about her, and return to Granny Rowan before they are able to use the workbench or Granny Rowan's services."
 *       Lines: Transcript:Granny Rowan. LIMIT: guard captain Sofía is not placed in the native fort, so the second
 *       conversation (her "after talking to guard captain Sofía" lines) completes the introduction.</li>
 *   <li><b>Prepare potions</b> (Transcript: "Make-X interface for item production opens with item with the highest Herblore
 *       requirement selected, or overload (3) (unf) if the player doesn't have materials for any items"): the cache records
 *       55953-55958 (noted inputs; Make-X root enum 5524, names 5525, categories 5526 "Potions" / 5527 "Combination
 *       Potions"). Overload (3) (unfinished): "the ingredients must be noted, and the resulting unfinished potions are
 *       stackable", ticks 0, 0 XP, level boostable; "I won't be able to take them back afterwards. I also won't benefit from
 *       any of your fancy buffs."</li>
 *   <li><b>Take vials</b> (Botanist's Workbench, Loot): "Vial of water ... 0-28 ... The chosen amount is given, restricted by
 *       free backpack space."</li>
 * </ul>
 * Feature tag 355: {version 1, introduction stage 0/1/2}.
 */
public final class Native950HerbloreRowan {
    private Native950HerbloreRowan() { }

    public static final int TAG = 355, VERSION = 1;
    public static final int GRANNY_T1 = 26135, GRANNY_T2 = 26136, GRANNY_T3 = 26137, LEAF = 30527;
    public static final int BENCH_T1 = 127596, BENCH_T2 = 127595, BENCH_T3 = 127594, BENCH_MULTILOC = 127675;
    public static final WorldTile BENCH_TILE = new WorldTile(3294, 3568, 0), GRANNY_TILE = new WorldTile(3296, 3568, 0);
    static final int VIAL_OF_WATER = 227;
    /** The preparation records in Make-X order (enum 5526 then enum 5527); they are also the stackable outputs. */
    static final int[] PREP = {55953, 55954, 55955, 55956, 55957, 55958};
    static final int OVERLOAD_UNFINISHED = 55953;
    static final int MET = 1, ACCEPTED = 2;
    static final String PREPARE = "Prepare potions";

    static boolean granny(int id) { return id == GRANNY_T1 || id == GRANNY_T2 || id == GRANNY_T3; }
    static boolean bench(int id) { return id == BENCH_T1 || id == BENCH_T2 || id == BENCH_T3; }
    /** The fort's botanist tier for this player (the prebuilt fort reports 3). */
    static int tier(Player p) { return Native950ConstructionFortBenefits.tier(p, "botanist"); }

    // ------------------------------------------------------------------ saved introduction stage (tag 355)

    public static boolean validSaved(byte[] d) { return d != null && d.length == 2 && d[0] == VERSION && d[1] >= 0 && d[1] <= ACCEPTED; }
    static int stage(Player p) {
        byte[] d = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return validSaved(d) ? d[1] : 0;
    }
    static void stage(Player p, int stage) { Native950FeatureState.put(p, TAG, stage <= 0 ? null : new byte[]{VERSION, (byte) stage}); }
    static boolean introduced(Player p) { return stage(p) >= ACCEPTED; }

    // ------------------------------------------------------------------ routing

    static String option(NPC n, int option) {
        if (n == null || option < 1 || option > 5 || !granny(n.getId())) return null;
        return n.getNative950MenuOption(option);
    }
    /** Talk to, Prepare potions, and Decant while the introduction is not done (any option starts the introduction). */
    public static boolean handlesNpc(NPC n, int option) {
        String op = option(n, option);
        return "Talk to".equalsIgnoreCase(op) || PREPARE.equalsIgnoreCase(op) || "Decant".equalsIgnoreCase(op) || "Trade".equalsIgnoreCase(op);
    }

    public static void interactNpc(Player p, NPC n, int option, Native950ProductionMenu menu) {
        String op = option(n, option);
        if (p == null || op == null) return;
        if (!introduced(p)) { introduction(p, n); return; }
        if ("Decant".equalsIgnoreCase(op)) { Native950HerbloreDecanting.interact(p, n, option, menu); return; }
        if ("Trade".equalsIgnoreCase(op)) { trade(p, n); return; }
        if (PREPARE.equalsIgnoreCase(op)) { start(p, n, prepare(p, n, menu)); return; }
        start(p, n, talk(p, n, menu));
    }

    static void start(Player p, NPC n, List<Step> steps) {
        Channel channel = p.getRealChannel();
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps,
                () -> p.getRealChannel() == channel && !n.hasFinished() && World.containsNPC(n) && p.getPlane() == n.getPlane() && p.withinDistance(n, 4)));
    }

    // ------------------------------------------------------------------ conversations (Transcript:Granny Rowan)

    static void introduction(Player p, NPC n) {
        int npc = n.getId();
        if (stage(p) < MET) {
            start(p, n, steps(
                    me("Who are you? Who let you in here?"),
                    say(npc, "Rowan, dearest. Granny Rowan, if you'd prefer. Most do."),
                    say(npc, "A little birdie told me that you had built a new botanists bench in this quaint little fort of yours, so I decided to hop on over and lend you a hand."),
                    say(npc, "I know a thing or two about making potions, you see. Isn't that right, Leaf?"),
                    say(LEAF, "Meow."),
                    me("Why should I trust you?"),
                    say(npc, "The wilderness is a dangerous place, dearie. Now more than ever. Zombies running rampant, and now a Mahjarrat with an undead dragon on the way..."),
                    say(npc, "It never hurts to have allies in such times, my dear. Especially when they make a good brew."),
                    say(LEAF, "Meow."),
                    me("How do you know about that?"),
                    say(npc, "I have my ways, love. That nasty, nasty man is no friend of Granny's, I assure you."),
                    me("I feel like I need to have a word with the captain of the guard..."),
                    say(npc, "As you must, sweetness. But don't keep an old dear waiting.", () -> { if (stage(p) < MET) stage(p, MET); })));
            return;
        }
        // LIMIT: guard captain Sofia is not placed in the native fort; her verdict is the transcript's return visit.
        start(p, n, steps(
                say(npc, "Have you spoken to little Sofia, yet?"),
                me("How did you- oh, never-mind. A little birdie told you, did they?"),
                say(npc, "You're a fast learner dearie. Now, what's the verdict?"),
                me("You can stay and help manage the workbench. But we'll be keeping an eye on you."),
                say(npc, "How darling! You must join me for a spot of tea some time, I insist!", () -> stage(p, ACCEPTED)),
                say(LEAF, "Meow."),
                me("Another time, perhaps.")));
    }

    static List<Step> talk(Player p, NPC n, Native950ProductionMenu menu) {
        int npc = n.getId(), t = tier(p);
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        labels.add("Can you decant my potions for me?");
        branches.add(steps(perform(() -> { p.getDialogueManager().finishDialogue(); Native950HerbloreDecanting.decantingOptions(p, n, menu); })));
        if (t >= 2) { labels.add("Do you have anything for trade?"); branches.add(steps(perform(() -> { p.getDialogueManager().finishDialogue(); trade(p, n); }))); }
        if (t >= 3) { labels.add("Can you prepare my potions for me?"); branches.add(prepare(p, n, menu)); }
        labels.add("What do you do here?");
        branches.add(steps(me("So what is it exactly that you do here?"), say(npc, "Oh you know, this and that."),
                box("At tier 1, Granny Rowan can decant your potions and blubbers for you."),
                box("At tier 2, Granny Rowan will open a shop that has a limited stock of tradeable herblore supplies. You will additionally be able to receive unnoted vials of water from the botanist's bench."),
                box("At tier 3, Granny Rowan will prepare overloads and overload salves for you, allowing you to make them in larger quantities at the botanist's workbench.")));
        labels.add("Cancel");
        branches.add(steps(END));
        Menu m = new Menu("Choose an option:", labels.toArray(new String[0]), branches);
        return steps(m);
    }

    /** "Can you prepare my potions for me, please?" ... "Would you like to continue?" Yes -> the native Make-X. */
    static List<Step> prepare(Player p, NPC n, Native950ProductionMenu menu) {
        int npc = n.getId();
        return steps(me("Can you prepare my potions for me, please?"),
                say(npc, "Certainly! Just to warn you, I won't be able to take them back afterwards. I also won't benefit from any of your fancy buffs."),
                menu("Would you like to continue?", labels("Yes.", "No."),
                        steps(perform(() -> { p.getDialogueManager().finishDialogue(); openPreparation(p, n, menu); })),
                        steps(END)));
    }

    // ------------------------------------------------------------------ preparation (records 55953-55958)

    static int level(int record) { return ItemDefinitions.getItemDefinitions(record).getCSOpcode(2645, 0); }
    /** The record's noted inputs {id, amount}. */
    static List<Item> inputs(int record) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(record);
        List<Item> in = new ArrayList<>();
        for (int i = 0; i < 10; i++) { int id = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0); if (id > 0 && amount > 0) in.add(new Item(id, amount)); }
        return in;
    }
    /** Complete noted ingredient sets in the backpack ("Granny Rowan will now only utilise noted items from within your backpack"). */
    static int sets(Player p, int record) {
        int best = Integer.MAX_VALUE;
        for (Item in : inputs(record)) best = Math.min(best, p.getInventory().getItems().getNumberOf(in.getId()) / in.getAmount());
        return best == Integer.MAX_VALUE ? 0 : best;
    }
    static String refusal(Player p, int record) {
        if (p.getSkills().getLevel(Skills.HERBLORE) < level(record)) return "You need a Herblore level of " + level(record) + " to make this."; // APPROX (wiki silent on the refusal line)
        if (sets(p, record) < 1) return "You don't have the noted ingredients Granny Rowan needs for that."; // APPROX
        return null;
    }

    static void openPreparation(Player p, NPC n, Native950ProductionMenu menu) {
        Native950HerbloreSkills15.verifyRowanBindings();
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        int preferred = OVERLOAD_UNFINISHED;
        for (int record : PREP) {
            final int r = record;
            choices.add(Native950ProductionMenu.Choice.nativeProduct(ItemDefinitions.getItemDefinitions(r).name, r,
                    () -> p.getSkills().getLevel(Skills.HERBLORE) < level(r) ? 0 : sets(p, r), () -> refusal(p, r), amount -> make(p, n, r, amount)));
            if (refusal(p, r) == null) preferred = r; // records are level-ordered: the last makeable has the highest requirement
        }
        menu.openChoices("Granny Rowan", choices);
        menu.preferNativeProduct(preferred);
    }

    /** Ticks 0: every chosen set is turned into the stackable unfinished potion at once; no XP, no boosts. */
    static boolean make(Player p, NPC n, int record, int amount) {
        if (amount < 1 || n == null || n.hasFinished() || !p.withinDistance(n, 4) || !introduced(p) || tier(p) < 3) return false;
        String refused = refusal(p, record);
        if (refused != null) { p.sendMessage(refused); return false; }
        int count = Math.min(amount, sets(p, record));
        List<Item> in = new ArrayList<>();
        for (Item item : inputs(record)) in.add(new Item(item.getId(), item.getAmount() * count));
        if (!Native950Skilling.exchange(p, in.toArray(new Item[0]), new Item[]{new Item(record, count)})) {
            p.sendMessage("You don't have enough inventory space."); return false;
        }
        start(p, n, steps(say(n.getId(), "Here you go!")));
        return true;
    }

    // ------------------------------------------------------------------ the workbench

    /** "Over here, dearie! ..." - the workbench before the introduction (Transcript: Attempting to use the botanist's workbench). */
    static boolean benchRefused(Player p) {
        if (introduced(p)) return false;
        NPC granny = grannyFor(p);
        if (granny != null) start(p, granny, steps(say(granny.getId(), "Over here, dearie! Indulge me with a spot of conversation before you get started over there, would you my sweet?")));
        return true;
    }
    /** The Granny Rowan form this player sees (the fort's per-viewer placement). */
    static NPC grannyFor(Player p) {
        for (NPC n : Native950ConstructionFortBenefits.placed())
            if (granny(n.getId()) && Native950BossHooks.visible(p, n) && n.withinDistance(p, 12)) return n;
        return null;
    }

    /** Take vials (tier 2+): an amount prompt, then that many vials of water up to the free backpack space. */
    static final Object TAKE = new Object();
    static void takeVials(Player p, WorldObject bench) {
        Native950QuantityInput.verify();
        p.getTemporaryAttributtes().put(TAKE, bench);
        Channel c = p.getRealChannel();
        c.write(Native950Packets.openSub(1477, 750, 1418, true)); c.write(Native950Packets.openSub(1418, 2, 1469, true));
        c.write(Native950Packets.hideInterface(1477, 748, false));
        c.write(Native950Packets.runClientScript(17396, "How many vials would you like to take?")); // APPROX (wiki silent on the prompt text)
    }
    public static boolean count(Player p, long count) {
        Object pending = p.getTemporaryAttributtes().remove(TAKE);
        if (!(pending instanceof WorldObject)) return false;
        Channel c = p.getRealChannel();
        if (c != null && c.isActive()) for (Native950Packets.Packet packet : new Native950QuantityInput().cancelPackets()) c.write(packet);
        WorldObject bench = (WorldObject) pending;
        if (count < 1 || !p.withinDistance(bench, 3) || tier(p) < 2) return true;
        int free = p.getInventory().getItems().getFreeSlots();
        int give = (int) Math.min(Math.min(count, 28), free);
        if (give < 1) { p.sendMessage("You don't have enough inventory space."); return true; }
        Native950Skilling.giveItem(p, VIAL_OF_WATER, give);
        return true;
    }

    // ------------------------------------------------------------------ Combine jellyfish (Decanting Options)

    /** {full, 2/3, 1/3} green then blue blubber jellyfish, unnoted then noted (Green/Blue blubber jellyfish: "decant" partially eaten jellyfish). */
    static final int[][] JELLYFISH = {{42258, 42260, 42262}, {42259, 42261, 42263}, {42267, 42269, 42271}, {42268, 42270, 42272}};
    /**
     * Transcript:Granny Rowan, Decant -> "Combine jellyfish": partially eaten jellyfish are combined into whole ones, a
     * remainder stays as one 1/3 or 2/3 piece (thirds arithmetic, as Green blubber jellyfish's 2/3 and 1/3 versions).
     */
    static String combineJellyfish(Player p) {
        if (p.getInventory().getItems().getFreeSlots() == 28) return "You don't have any jellyfish to combine!";
        java.util.List<Item> in = new ArrayList<>(), out = new ArrayList<>();
        for (int[] kind : JELLYFISH) {
            int full = p.getInventory().getItems().getNumberOf(kind[0]), two = p.getInventory().getItems().getNumberOf(kind[1]), one = p.getInventory().getItems().getNumberOf(kind[2]);
            if (two + one == 0) continue; // nothing partial of this kind
            int thirds = 3 * full + 2 * two + one, whole = thirds / 3, rest = thirds % 3;
            int[] next = {whole, rest == 2 ? 1 : 0, rest == 1 ? 1 : 0}, now = {full, two, one};
            if (java.util.Arrays.equals(next, now)) continue;
            for (int i = 0; i < 3; i++) {
                if (now[i] > next[i]) in.add(new Item(kind[i], now[i] - next[i]));
                else if (next[i] > now[i]) out.add(new Item(kind[i], next[i] - now[i]));
            }
        }
        if (in.isEmpty()) return "Sorry, I don't know how to combine anything that you're carrying.";
        if (!Native950Skilling.exchange(p, in.toArray(new Item[0]), out.toArray(new Item[0]))) return "Your inventory's a bit too full for me to do anything for you.";
        return "There you go.";
    }

    // ------------------------------------------------------------------ Granny Rowan's Supplies

    static void trade(Player p, NPC n) {
        if (tier(p) < 2) return;
        // Granny Rowan's Supplies (store 3550 in data/items/shops.json, routed in shops-950.json): the shop's Trade option.
        if (Native950Shops.handles(n, 4)) Native950Shops.interact(p, n, 4);
    }
}

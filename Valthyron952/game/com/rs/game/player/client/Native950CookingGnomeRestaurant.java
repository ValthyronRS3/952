package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 cooking: the Gnome Restaurant delivery minigame (RS3 wiki "Gnome Restaurant", Transcript:Gianne Jnr, "Aluft aloft box",
 * "Reward token (Gnome Restaurant)", fetched 4 Oct 2026). Gianne Jnr (16900/16901, placed by the world-4-6 population at
 * 2439,3502,1) hands out an easy or a hard order once Aluft Gianne snr. and Blurberry have both finished their training:
 * "Easy tasks have a time limit of 6 minutes, whereas hard tasks have a limit of 11 minutes"; turning one down means "you'll
 * have to wait 5 minutes for another" order of that kind. The order rides in an Aluft aloft box ("Check"). Talking to the
 * customer with the dish delivers it: "Every easy delivery gives one point. Hard deliveries earn three."; "After obtaining 12
 * points, players receive a reward token" and "every 12 points earned gives an additional food item ... up to 10";
 * "Finishing a delivery rewards Cooking experience equal to the experience that was received for cooking the delivered
 * item" (the dish's total from the Gnome cooking table). Tips: easy "Coins 2-500"; hard: the Hard delivery tips tables,
 * including the sous chef's outfit pieces for a player without the full set. Customers and their hints are the page's
 * "Possible destinations" tables (+ Heckel Funch, the transcript's own easy example).
 *
 * <p>APPROX (wiki silent, all listed in the report): which dishes count as easy (crunchies, battas, Fruit Blast, Pineapple Punch,
 * Wizard Blizzard, Short Green Guy - the training dishes' families) vs hard (every dish and cocktail); the rarity words
 * become weights 64/16/4/1 (common/uncommon/rare/very rare); a sous chef's piece on 1 in 8 hard deliveries; the coin tip
 * uniform 2-500; the customer's hand-over line, the box text and the expiry line; "drinks and cocktails are rarer" in a
 * token delivery = 1 in 4. State: feature tag {@value #TAG}.
 */
final class Native950CookingGnomeRestaurant {
    private Native950CookingGnomeRestaurant() { }

    static final int TAG = 337;
    static final int GIANNE_JNR = 16900, GIANNE_JNR_2 = 16901, BOX = 9477, TOKEN = 9474, COINS = 995;
    static final long EASY_MS = 6 * 60_000L, HARD_MS = 11 * 60_000L, REFUSE_MS = 5 * 60_000L;
    static LongSupplier clock = System::currentTimeMillis;
    static IntUnaryOperator random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);

    /** {npc, hint} - Possible destinations: Easy orders (+ Heckel Funch from the transcript's example). */
    static final Object[][] EASY = {
        {4601, "In the tower guard, south-east of the Gnome Ball field."}, {4610, "South-west part of Tree Gnome Stronghold just east of bridge, enter Cave entrance to get into the cave."},
        {5249, "Gnome glider pilot, top level of the Grand Tree."}, {2802, "Walks clockwise around outside of the Gnome Ball field."},
        {4588, "Aluft restaurant customer, north-west in the Grand Tree on the 2nd floor."}, {4584, "Cheerleader in pub/bar, second tree east of Gnome Ball field."},
        {4591, "In a tree in the south of the Stronghold, just east of Brimstail's cave."}, {4592, "Spinner south of Magic tree south-east of Gnome Stronghold agility course, upstairs."},
        {676, "Trader just outside the south gates."}, {4602, "Boy in a tree south of the bank, and south of Magic tree, and west of Gnome Stronghold agility course."},
        {4600, "At the bank west of Gnome Stronghold agility course and upstairs."}, {602, "Armourer, upstairs on the 3rd floor of the Grand Tree, south section."},
        {670, "Base of Grand Tree."}, {4597, "Terrorbird breeder, south-west of Tree Gnome Stronghold, west of the bridge."},
        {4587, "Aluft restaurant customer north-west in Grand Tree on the 2nd floor."}, {601, "Northeast in the Grand Tree on the 2nd floor."},
        {4599, "In the Swamp area, west of the Grand Tree."}, {3818, "In the Tortoise pen, north of the Swamp area."},
        {4598, "Gnome Ball fan, upstairs in the tree south of Gnome Ball field."}, {603, "Heckel Funch runs the cocktail ingredient shop on the other side of the Grand Tree."},
    };
    /** {npc, hint} - Possible destinations: Hard orders (Hazelmere's pin names no NPC id and is left out). */
    static final Object[][] HARD = {
        {4582, "On the 2nd floor of Varrock Palace, in the area around the stairs."}, {4580, "On the 2nd floor of Ardougne castle. West of East Ardougne."},
        {4581, "On the 2nd floor of Falador castle."}, {4576, "On Trollweiss Mountain, near the exit of the Ice Trolls cave."},
        {3810, "Glider pilot on top of White wolf mountain."}, {4595, "Walking south of Ranael plateskirt shop."},
        {3809, "Al Kharid gnome glider pilot."}, {3812, "Karamja gnome glider pilot."},
        {4594, "In the Dwarven Tunnel beneath White wolf mountain."}, {1411, "On Ape Atoll near Awowogei, north-east of the island."},
        {1427, "In a hut at the Shipyard on Karamja."}, {1800, "Feldip Hills Gnome glider pilot."},
        {469, "King Bolren rules the Gnome Tree Village, inside the maze."}, {3817, "Battlefield of Khazard gnome commander."},
        {4578, "West of the gnome glider on Karamja, south of the jade vine maze with jogres."}, {4586, "In the Magic Guild, upstairs."},
        {4583, "Just inside the west side of Keldagrim Palace."}, {4585, "On the 2nd floor of the Wizards' Tower."},
        {4577, "West of Nardah, near the entrance to Heart of Gielinor."},
    };
    /** {dish, total XP x10 (Gnome cooking tables), easy (1/0), cocktail (1/0)}. */
    static final int[][] DISHES = {
        {2217, 1000, 1, 0}, {2213, 1020, 1, 0}, {2205, 1040, 1, 0}, {2209, 1060, 1, 0},
        {2277, 1500, 1, 0}, {2255, 1520, 1, 0}, {2253, 1540, 1, 0}, {2281, 1560, 1, 0}, {2259, 1580, 1, 0},
        {2191, 1700, 0, 0}, {2195, 1750, 0, 0}, {2187, 1850, 0, 0}, {2185, 1900, 0, 0},
        {2084, 500, 1, 1}, {2048, 700, 1, 1}, {2054, 1100, 1, 1}, {2080, 1200, 1, 1},
        {2092, 1600, 0, 1}, {2074, 1700, 0, 1}, {2064, 1800, 0, 1},
    };

    // ------------------------------------------------------------------ state

    static final class State {
        int kind;            // 0 no order, 1 easy, 2 hard
        int npc, dish;
        long deadline, easyRefusedUntil, hardRefusedUntil;
        int credits;
        byte[] encode() {
            if (kind == 0 && easyRefusedUntil == 0 && hardRefusedUntil == 0 && credits == 0) return null;
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(b);
                o.writeByte(1); o.writeByte(kind); o.writeInt(npc); o.writeInt(dish); o.writeLong(deadline);
                o.writeLong(easyRefusedUntil); o.writeLong(hardRefusedUntil); o.writeInt(credits); o.flush(); return b.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static State decode(byte[] d) {
            State s = new State();
            if (d == null) return s;
            try {
                DataInputStream i = new DataInputStream(new ByteArrayInputStream(d));
                if (i.readByte() != 1) return new State();
                s.kind = i.readUnsignedByte(); s.npc = i.readInt(); s.dish = i.readInt(); s.deadline = i.readLong();
                s.easyRefusedUntil = i.readLong(); s.hardRefusedUntil = i.readLong(); s.credits = i.readInt();
                if (s.kind > 2 || s.credits < 0 || s.credits > 1_000_000 || (s.kind != 0 && (dish(s.dish) == null || hint(s.npc) == null))) return new State();
                return s;
            } catch (IOException | RuntimeException corrupt) { return new State(); }
        }
    }

    static State state(Player p) { return State.decode(Native950FeatureState.stored(p).get(TAG)); }
    static void save(Player p, State s) { Native950FeatureState.put(p, TAG, s.encode()); }

    static int[] dish(int id) { for (int[] d : DISHES) if (d[0] == id) return d; return null; }
    static String hint(int npc) {
        for (Object[] r : EASY) if ((Integer) r[0] == npc) return (String) r[1];
        for (Object[] r : HARD) if ((Integer) r[0] == npc) return (String) r[1];
        return null;
    }
    static boolean trained(Player p) { return Native950CookingGnomeTraining.aluft(p) >= Native950CookingGnomeTraining.DONE && Native950CookingGnomeTraining.blurberry(p) >= Native950CookingGnomeTraining.DONE; }
    static String dishName(int dish) {
        String n = Native950Production.name(dish).toLowerCase(Locale.ROOT);
        return n.equals("cheese+tom batta") ? "cheese and tomato batta" : n;
    }
    static String npcName(int npc) {
        try { return com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npc).getName(); } catch (RuntimeException missing) { return "a customer"; }
    }

    // ------------------------------------------------------------------ Gianne Jnr

    static boolean isGianne(NPC n) { return n != null && (n.getId() == GIANNE_JNR || n.getId() == GIANNE_JNR_2); }

    static void talk(Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> gianne(p, n), () -> Native950QuestReach.nearNpc(p, n)));
    }

    private static List<Step> explain(int z, Player p, NPC n, boolean trained) {
        return steps(menu("Select an option", labels("What's the difference between an easy and a hard job?", "What are these free delivery tokens?",
                        "Will this help me with my cooking?", "I'm ready to take a job on now.", "I've changed my mind, there's something else I need to do now."),
                steps(me("What's the difference between an easy and a hard job?"),
                        say(z, "The foods that you need to cook for the easy jobs are more straight forward than the hard ones, and the customers will be within the Gnome Stronghold, or one of the Gnome Glider Pilots on duty. You will get one credit for completing a delivery, and the tips you get will be a small amount of cash."),
                        say(z, "The hard jobs could require you to cook any piece of gnome cuisine or cocktail. The customers could be anywhere in Gielinor. If you are going to complete the delivery in time, you'll probably have to use some form of transport. Gnome gliders are especially useful here."),
                        say(z, "For the hard jobs you will be given more time to complete the delivery though. You get three credits for completing it, and the tips you get tend to be useful objects, and even a few unusual items, that you won't be able to get hold of anywhere else!"),
                        act(() -> explain(z, p, n, trained))),
                steps(me("What are these free delivery tokens?"),
                        say(z, "I'll give you a free delivery token when you earn 12 credits. You can then use the token to make a food order yourself! This is a great privilege, we normally only deliver to gnomes. You may only have one token at a time, and they are non-transferrable."),
                        say(z, "If you gain more credits then for every 12 extra credits you earn, you will receive an extra item of food or drink per delivery, up to a maximum of ten items. You can continue to make deliveries after this, but you will not get any more credits - just the normal tip and cooking training."),
                        say(z, "Once you call for a delivery your token will be used up, and you'll have to earn another one, if you want another delivery."),
                        act(() -> explain(z, p, n, trained))),
                steps(me("Will this help me with my cooking?"),
                        say(z, "You will be able to develop your cooking skills during deliveries - you'll get the normal training for making the items, but also a bonus for successfully delivering the goods."),
                        act(() -> explain(z, p, n, trained))),
                trained ? steps(act(() -> job(p, n))) : untrained(z),
                steps(END)));
    }

    private static List<Step> untrained(int z) {
        return steps(me("I'm ready to take an order now..."),
                say(z, "I'm afraid you don't have the required training for this job. If you want to work for me you'll have to talk to my father Aluft Gianne snr. for cooking training and Blurberry the barman for cocktail making training. Once I get recommendations from both of them, you'll be able to start work for me."),
                me("So that's Aluft Gianne snr. for cooking training, and Blurberry for Cocktail training?"),
                say(z, "That's right - Good luck!"), END);
    }

    private static List<Step> gianne(Player p, NPC n) {
        final int z = n.getId();
        if (!trained(p))
            return steps(say(z, "Hello, welcome to Aluft Aloft, the gnome food delivery service. We deliver gnome foods to customers all over Gielinor. Do you want a job? We are always looking for new staff."),
                    menu("Are you interested in a job?", labels("Yes, tell me more.", "Not right now, thanks."),
                            steps(me("Yes, tell me more."),
                                    say(z, "First of all you will need some basic Gnome Cooking and Cocktail making training. Go and talk to my Father, Aluft Gianne snr. and Blurberry, if you haven't already, and they'll tell you what you need to do."),
                                    say(z, "Once you have got recommendations from both of them I'd be happy to take you on at Aluft Aloft!"),
                                    say(z, "Once you are working for us, I will give you a choice of either an easy or hard job. I will then ask you to make a piece of Gnome Cuisine, and tell you who ordered it, with some information about how to find him or her. Don't take too long, the order is only valid for a short period of time."),
                                    say(z, "If you complete the delivery successfully, you will be given a tip by the customer and credit towards your own 'free delivery token'."),
                                    act(() -> explain(z, p, n, false))),
                            steps(END)));
        List<Step> out = steps(me("I'm ready to take an order now..."));
        out.addAll(job(p, n));
        return out;
    }

    /** The order menu, honouring the five-minute refusal waits; an order still running is reminded instead (APPROX). */
    private static List<Step> job(Player p, NPC n) {
        final int z = n.getId();
        State s = state(p);
        long now = clock.getAsLong();
        if (s.kind != 0 && now <= s.deadline)
            return steps(say(z, npcName(s.npc) + " is still waiting for a " + dishName(s.dish) + "."), END); // APPROX (wiki silent)
        if (s.kind != 0) expire(p, s);
        boolean easyBlocked = now < s.easyRefusedUntil, hardBlocked = now < s.hardRefusedUntil;
        if (easyBlocked && hardBlocked)
            return steps(say(z, "Since you've refused both the last hard and easy job I've offered you, you'll have to wait for new orders to come through - come back in " + minutes(Math.max(s.easyRefusedUntil, s.hardRefusedUntil) - now) + " minutes."), END);
        if (easyBlocked)
            return steps(say(z, "Since you've just refused an easy job, I only have a hard job available for you at the moment. If you want to wait for another easy one - come back in " + minutes(s.easyRefusedUntil - now) + " minutes."),
                    menu("Do you want to take the hard job?", labels("I'll give it a go.", "I could do with a reminder of how this game works.", "I think I'll wait for another easy one."),
                            steps(me("I'll give it a go."), act(() -> offer(p, n, 2))), steps(act(() -> explain(z, p, n, true))), steps(END)));
        if (hardBlocked)
            return steps(say(z, "Since you've just refused a hard job, I only have an easy job available for you at the moment. If you want to wait for another hard one - come back in " + minutes(s.hardRefusedUntil - now) + " minutes."),
                    menu("Do you want to take the easy job?", labels("I'll give it a go.", "I could do with a reminder of how this game works.", "I think I'll wait for another easy one."),
                            steps(me("I'll give it a go."), act(() -> offer(p, n, 1))), steps(act(() -> explain(z, p, n, true))), steps(END)));
        return steps(menu("Do you want to take on an easy or a hard delivery?", labels("I think I'll warm up with an easy one.", "The edge of the world is no limit for Aluft Aloft Food Deliveries!", "I could do with a reminder of how this game works."),
                steps(me("I think I'll warm up with an easy one."), act(() -> offer(p, n, 1))),
                steps(me("The edge of the world is no limit for Aluft Aloft Food Deliveries!"), act(() -> offer(p, n, 2))),
                steps(me("I could do with a reminder of how this game works."),
                        say(z, "Once you are working for us, I will give you a choice of either an easy or hard job. I will then ask you to make a piece of Gnome Cuisine, and tell you who ordered it, with some information about how to find him or her. Don't take too long, the order is only valid for a short period of time."),
                        say(z, "If you complete the delivery successfully, you will be given a tip by the customer and credit towards your own 'free delivery token'."),
                        act(() -> explain(z, p, n, true)))));
    }

    static String minutes(long ms) { return String.valueOf(Math.max(1, (ms + 59_999) / 60_000)); }

    /** Draws a customer and a dish for the difficulty and asks to take it (the transcript's wording). */
    private static List<Step> offer(Player p, NPC n, int kind) {
        final int z = n.getId();
        Object[][] table = kind == 1 ? EASY : HARD;
        Object[] customer = table[random.applyAsInt(table.length)];
        List<int[]> pool = new ArrayList<int[]>();
        for (int[] d : DISHES) if (kind == 2 || d[2] == 1) pool.add(d);
        int[] dish = pool.get(random.applyAsInt(pool.size()));
        final int npc = (Integer) customer[0], food = dish[0];
        String who = npcName(npc);
        List<Step> accept = steps(perform(() -> start(p, kind, npc, food)),
                kind == 1 ? say(z, "You better get a move on then. The clock is already running!") : say(z, "You'd better get started, you have a long way to go..."), END);
        List<Step> refuse = steps(perform(() -> refuse(p, kind)),
                kind == 1 ? say(z, "Fine, your loss. If you want another easy job one come back in five minutes and maybe I'll be able to find you one.")
                        : say(z, "Fine, your loss. I may have an easier job for you, since you chickened out of that one, If you want another hard one come back in five minutes and maybe I'll be able to find you a something."), END);
        List<Step> out = kind == 1
                ? steps(say(z, who + " wants a " + dishName(food) + "."), say(z, (String) customer[1]))
                : steps(say(z, "That's the spirit! " + who + " wants a " + dishName(food) + "."), say(z, (String) customer[1]),
                        say(z, "Are you willing to take this order on? If you turn it down you'll have to wait five minutes for another hard delivery."));
        out.add(menu("Take this order?", kind == 1 ? labels("Easy-peasy! I'll get started.", "I don't think I can complete this one.") : labels("Easy-peasy! I'm on the job.", "I won't be able to do this order."),
                join(steps(me(kind == 1 ? "Easy-peasy! I'll get started." : "Easy-peasy! I'm on the job.")), accept),
                steps(me(kind == 1 ? "I don't think I can complete this one." : "I won't be able to do this order."),
                        say(z, kind == 1 ? "Are you sure you want to turn this order down, you'll have to wait 5 minutes for another easy order. I may have a hard one available for you though..."
                                : "Are you sure you want to turn this order down, you'll have to wait 5 minutes for another hard order, although I may be able to give you an easy one."),
                        menu("Do you want to refuse this order", labels("I'll take this order then!", "Yes I'm sure"),
                                join(steps(me(kind == 1 ? "I'll take this order then!" : "Easy-peasy! I'm on the job.")), accept),
                                join(steps(me("Yes I'm sure.")), refuse)))));
        return out;
    }

    static void start(Player p, int kind, int npc, int dish) {
        State s = state(p);
        if (!p.getInventory().containsItem(BOX, 1) && !Native950Skilling.giveItem(p, BOX, 1)) return;
        s.kind = kind; s.npc = npc; s.dish = dish; s.deadline = clock.getAsLong() + (kind == 1 ? EASY_MS : HARD_MS);
        save(p, s);
    }

    static void refuse(Player p, int kind) {
        State s = state(p);
        if (kind == 1) s.easyRefusedUntil = clock.getAsLong() + REFUSE_MS; else s.hardRefusedUntil = clock.getAsLong() + REFUSE_MS;
        save(p, s);
    }

    static void expire(Player p, State s) {
        s.kind = 0; s.npc = 0; s.dish = 0; s.deadline = 0;
        save(p, s);
        if (p.getInventory().containsItem(BOX, 1)) Native950Skilling.exchange(p, new Item[]{new Item(BOX, 1)}, new Item[0]);
        p.sendMessage("Your delivery has run out of time."); // APPROX (wiki silent)
    }

    // ------------------------------------------------------------------ the box and the token

    static boolean handlesItem(int id, String option) {
        String op = option == null ? "" : option.trim().toLowerCase(Locale.ROOT);
        return id == BOX && op.equals("check") || id == TOKEN && (op.equals("check") || op.equals("activate"));
    }

    static void item(Player p, int slot, int id, String option) {
        State s = state(p);
        String op = option.trim().toLowerCase(Locale.ROOT);
        if (id == BOX) {
            if (s.kind == 0) { p.sendMessage("The box is empty."); return; } // APPROX (wiki silent)
            long left = s.deadline - clock.getAsLong();
            if (left < 0) { expire(p, s); return; }
            p.sendMessage("Deliver a " + dishName(s.dish) + " to " + npcName(s.npc) + ". " + hint(s.npc) + " (" + minutes(left) + " minutes left)"); // APPROX
            return;
        }
        int food = foodOwed(s);
        if (op.equals("check")) { p.sendMessage("Your reward token is worth " + food + " item" + (food == 1 ? "" : "s") + " of gnome food."); return; } // APPROX
        if (food < 1 || !Native950Skilling.exchangeSlot(p, slot, TOKEN, 1, new Item[0])) return;
        s.credits -= 12 * food; save(p, s);
        // Reward token (Gnome Restaurant): "You have made your order, please be patient while the gnome finds you." (about five seconds)
        p.sendMessage("You have made your order, please be patient while the gnome finds you.");
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                for (int i = 0; i < food; i++) {
                    boolean drink = random.applyAsInt(4) == 0;
                    List<int[]> pool = new ArrayList<int[]>();
                    for (int[] d : DISHES) if ((d[3] == 1) == drink) pool.add(d);
                    int[] pick = pool.get(random.applyAsInt(pool.size()));
                    if (!Native950Skilling.giveItem(p, pick[0], 1)) com.rs.game.World.addGroundItem(new Item(pick[0], 1), new com.rs.game.WorldTile(p), p, true, 60);
                }
            }
        }, 8);
    }

    /** "every 12 points earned gives an additional food item ... up to 10". */
    static int foodOwed(State s) { return Math.min(10, s.credits / 12); }

    // ------------------------------------------------------------------ delivery

    /** Claims "Talk to" on the ordered customer only while this player holds the order, the dish and the box. */
    static boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null) return false;
        State s = state(p);
        if (s.kind == 0 || n.getId() != s.npc) return false;
        String op;
        try { op = n.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return false; }
        return op != null && op.trim().equalsIgnoreCase("Talk to") && p.getInventory().containsItem(s.dish, 1);
    }

    static void deliver(Player p, NPC n) {
        State s = state(p);
        if (s.kind == 0 || n == null || n.getId() != s.npc) return;
        if (clock.getAsLong() > s.deadline) { expire(p, s); return; }
        int[] dish = dish(s.dish);
        List<Item> taken = new ArrayList<Item>();
        taken.add(new Item(s.dish, 1));
        if (p.getInventory().containsItem(BOX, 1)) taken.add(new Item(BOX, 1));
        Item[] tip = tip(p, s.kind, s.npc);
        if (!Native950Skilling.exchange(p, taken.toArray(new Item[0]), tip)) { p.sendMessage("You need more backpack space to take the tip."); return; } // APPROX
        int before = s.credits;
        s.credits += s.kind == 1 ? 1 : 3;
        int kind = s.kind;
        s.kind = 0; s.npc = 0; s.dish = 0; s.deadline = 0;
        save(p, s);
        Native950ProductionGloves.award(p, Skills.COOKING, dish[1] / 10.0);
        p.sendMessage("You hand over the " + dishName(dish[0]) + " and receive a tip."); // APPROX (wiki silent)
        if (before < 12 && s.credits >= 12 && !p.getInventory().containsItem(TOKEN, 1)) Native950Skilling.giveItem(p, TOKEN, 1);
        if (kind == 2) outfitPiece(p);
    }

    static final int[] OUTFIT = {25180, 25181, 25182, 25184, 25183};

    /** Hard deliveries can add a sous chef's piece the player lacks (APPROX 1 in 8). */
    static void outfitPiece(Player p) {
        List<Integer> missing = new ArrayList<Integer>();
        for (int id : OUTFIT) if (!Native950CookingBoosts.owns(p, id)) missing.add(id);
        if (missing.isEmpty() || random.applyAsInt(8) != 0) return;
        Native950Skilling.giveItem(p, missing.get(random.applyAsInt(missing.size())), 1);
    }

    /** {item, min, max, weight, only-npc (0 = any)}: Hard delivery tips (rarity words as weights 64/16/4/1). */
    static final int[][] HARD_TIPS = {
        {9475, 8, 10, 64, 0}, {9469, 8, 10, 64, 0}, {9472, 1, 1, 4, 4594}, {9472, 1, 1, 4, 4595}, {751, 1, 1, 4, 0}, {9470, 1, 1, 4, 4594}, {9470, 1, 1, 4, 4595},
        {2998, 3, 3, 16, 0}, {3000, 1, 1, 16, 0}, {3261, 1, 1, 4, 0},
        {1624, 6, 16, 64, 0}, {1622, 3, 5, 64, 0}, {1620, 2, 4, 64, 0}, {1617, 1, 1, 16, 0}, {1628, 2, 3, 4, 0}, {1626, 3, 3, 4, 0}, {1629, 1, 1, 4, 0},
        {563, 7, 18, 64, 4586}, {563, 7, 18, 64, 4585}, {561, 9, 15, 64, 4586}, {561, 9, 15, 64, 4585}, {562, 15, 27, 64, 4586}, {562, 15, 27, 64, 4585},
        {564, 10, 19, 64, 4586}, {564, 10, 19, 64, 4585}, {560, 7, 13, 16, 4586}, {560, 7, 13, 16, 4585}, {565, 6, 10, 16, 4586}, {565, 6, 10, 16, 4585},
        {566, 5, 11, 16, 4586}, {566, 5, 11, 16, 4585},
        {9142, 17, 35, 64, 0}, {9143, 12, 26, 64, 0}, {9144, 7, 15, 4, 0},
        {5073, 1, 1, 16, 0}, {2337, 1, 1, 16, 4578}, {7937, 51, 97, 16, 4586}, {7937, 51, 97, 16, 4585}, {4605, 1, 1, 4, 4577},
        {987, 1, 1, 4, 0}, {985, 1, 1, 4, 0}, {5287, 1, 1, 4, 0}, {44803, 6, 11, 4, 4583}, {44804, 12, 22, 4, 4583},
        {5315, 1, 1, 4, 0}, {5290, 1, 1, 4, 0}, {5316, 1, 3, 1, 0},
    };

    static Item[] tip(Player p, int kind, int npc) {
        if (kind == 1) return new Item[]{new Item(COINS, 2 + random.applyAsInt(499))}; // "Coins 2-500"
        List<int[]> rows = new ArrayList<int[]>();
        int total = 0;
        for (int[] r : HARD_TIPS) if (r[4] == 0 || r[4] == npc) { rows.add(r); total += r[3]; }
        int roll = random.applyAsInt(total);
        for (int[] r : rows) {
            roll -= r[3];
            if (roll < 0) return new Item[]{new Item(r[0], r[1] + (r[2] > r[1] ? random.applyAsInt(r[2] - r[1] + 1) : 0))};
        }
        return new Item[0];
    }

    static int[] npcIds() {
        int[] out = new int[EASY.length + HARD.length + 2];
        int i = 0;
        for (Object[] r : EASY) out[i++] = (Integer) r[0];
        for (Object[] r : HARD) out[i++] = (Integer) r[0];
        out[i++] = GIANNE_JNR; out[i] = GIANNE_JNR_2;
        return out;
    }
}

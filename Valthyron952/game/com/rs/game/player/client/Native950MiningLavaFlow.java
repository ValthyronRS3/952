package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 mining: the Lava Flow Mine (Keldagrim), built natively from the current RS3 wiki (Lava Flow Mine, Crust,
 * Foreman Jaak + Transcript, Liquid Gold Nymph + Transcript, Golden mining suit, Boiler (Lava Flow Mine); fetched 4 Oct
 * 2026). The legacy {@code actions/mining/LavaFlowMine} (random 65-80 XP per tick) was never routed and is not used.
 *
 * <ul>
 *   <li><b>Crust</b> (objects 112989-112991, 384 placed) is an ordinary Mining row (68, hardness 105, hp 65,000, x0.78,
 *       non-core): the usual damage, stamina, critical swings and progress bar. XP is the damage formula scaled by the
 *       segment's flow: "Experience gained is proportional to the flow in that segment" - 50% flow 100, 60% 90 ... 100%
 *       50, i.e. x(150 - flow)/100. No ore and "Geodes cannot be found while mining crust".</li>
 *   <li><b>Flow</b>: four channels (A-D, west to east: the crust columns 2187/2189, 2193/2195, 2202/2204, 2208/2210) of
 *       eight segments (the 6-row crust blocks from y 5633 northwards). One segment of one channel is blocked (50% flow);
 *       "The segments next to the one with 50% flow will have 60% flow, and the next segments 70% flow and so on"; every
 *       other channel flows at 100%. "After a while (anywhere between 4 to 7 minutes), the flow rates change; you will
 *       receive a message in your chatbox" - 400 to 700 ticks.</li>
 *   <li><b>Steam gauges</b> (64 multi-locs 57033 -> 57034/57035 "Check") report their segment's flow.</li>
 *   <li><b>Foreman Jaak</b> (13395, wiki pin 2179,5664): "Get to work! There's a blockage in channel [blocked channel]."
 *       and the transcript's four topics; he removes the gilding from a gilded pickaxe used on him.</li>
 *   <li><b>Liquid Gold Nymph</b> (npc 14): the crust progress bar is the nymph bar ("A Nymph spawns after the mining skill
 *       bar reaches 100%. Hopping worlds does not reset the mining bar" - saved in feature tag 320). She appears to that
 *       player only, for 5 minutes, and is gone on logout; she gives the golden mining suit in order boots, gloves,
 *       helmet, trousers, top (only pieces not already owned), then 2,500 Mining XP or gilds a basic pickaxe.</li>
 * </ul>
 * APPROX (wiki silent), listed in status/mining-report.md: which end is segment 1 (south here) and which channel is A
 * (west here); the texts of the flow-change, gauge and boiler messages; the boiler break rate (the wiki's "about every 1
 * hour and 10 minutes" carries {{fact}}); where the nymph appears (a free tile next to the miner).
 */
public final class Native950MiningLavaFlow {
    private Native950MiningLavaFlow() { }

    public static final int JAAK = 13395, NYMPH = 14;
    public static final int ENTRANCE = 56990, EXIT = 56989, GAUGE = 57033, GAUGE_A = 57034, GAUGE_B = 57035;
    public static final int BOILER = 57186, BOILER_BROKEN = 57187, HAMMER = 2347;
    public static final WorldTile JAAK_TILE = new WorldTile(2179, 5664, 0);
    /** Arrival tiles beside the Exit (2176,5663, 2x1) and the Keldagrim Entrance (2940,10196, 4x1); free on the 950 map. */
    public static final WorldTile INSIDE = new WorldTile(2178, 5663, 0), OUTSIDE = new WorldTile(2938, 10196, 0);
    static final int[][] CHANNEL_X = {{2187, 2189}, {2193, 2195}, {2202, 2204}, {2208, 2210}};
    static final int SEGMENT_SOUTH = 5633, SEGMENT_PITCH = 8, SEGMENTS = 8;
    static final int SHIFT_MIN = 400, SHIFT_SPREAD = 301, NYMPH_TICKS = 500;
    public static final int TAG = 320, NYMPH_XP = 2500;
    /** Golden mining suit in the nymph's order: boots, gloves, helmet (two cache ids), trousers, top. */
    static final int[][] SUIT = {{20788}, {20787}, {20789, 20792}, {20790}, {20791}};
    static final String[] SUIT_BOX = {"The Liquid Gold Nymph gives you a pair of golden boots.", "The Liquid Gold Nymph gives you a pair of golden gloves.",
            "The Liquid Gold Nymph gives you a golden helmet.", "The Liquid Gold Nymph gives you a set of golden trousers.",
            "The Liquid Gold Nymph gives you a golden top."};
    /** Basic pickaxe -> gilded (Lava Flow Mine "Gilded pickaxes"; 950 ids: steel 45467, mithril 45494, adamant 45521, rune 45548). */
    static final int[][] GILD = {{1265, 20780}, {1267, 20781}, {45467, 20782}, {45494, 20784}, {45521, 20783}, {45548, 20785}, {15259, 20786}};
    static final int CRYSTAL_PICKAXE = 32646;

    static IntUnaryOperator random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);

    // ------------------------------------------------------------------ world flow state

    static int blockedChannel = -1, blockedSegment = -1;
    static long nextShift = -1;

    static boolean inMine(WorldTile t) {
        return t != null && t.getPlane() == 0 && t.getX() >= 2170 && t.getX() <= 2222 && t.getY() >= 5625 && t.getY() <= 5702;
    }

    /** Nearest channel to a column (crust columns are exact; gauges sit beside them). */
    static int channel(int x) {
        int best = 0, distance = Integer.MAX_VALUE;
        for (int c = 0; c < CHANNEL_X.length; c++) {
            int d = Math.min(Math.abs(x - CHANNEL_X[c][0]), Math.abs(x - CHANNEL_X[c][1]));
            if (d < distance) { distance = d; best = c; }
        }
        return best;
    }

    static int segment(int y) { return Math.max(0, Math.min(SEGMENTS - 1, (y - SEGMENT_SOUTH + 1) / SEGMENT_PITCH)); }

    static void ensureFlow() { if (blockedChannel < 0) shift(Native950BossClock.now(), false); }

    /** Flow percent of one segment: 50 at the blockage, +10 per segment away (to 100), 100 in the other channels. */
    public static int flow(int channel, int segment) {
        ensureFlow();
        if (channel != blockedChannel) return 100;
        return Math.min(100, 50 + 10 * Math.abs(segment - blockedSegment));
    }

    public static int flow(WorldTile tile) { return flow(channel(tile.getX()), segment(tile.getY())); }

    /** "Flow rate 50% 100 ... 100% 50": the per-cut experience scale, applied to the damage formula's XP. */
    public static double xpFactor(WorldObject crust) { return (150 - flow(crust)) / 100.0; }

    public static char channelLetter(int channel) { return (char) ('A' + channel); }

    static void shift(long now, boolean announce) {
        int c, s;
        do { c = random.applyAsInt(4); s = random.applyAsInt(SEGMENTS); } while (c == blockedChannel && s == blockedSegment);
        blockedChannel = c; blockedSegment = s;
        nextShift = now + SHIFT_MIN + random.applyAsInt(SHIFT_SPREAD);
        // APPROX (wiki silent on the text): "you will receive a message in your chatbox when this happens".
        if (announce) for (Player p : World.getPlayers())
            if (p != null && !p.hasFinished() && p.isNative950() && inMine(p)) p.sendMessage("The flow of lava in the mine has changed.");
    }

    /** Module world tick: flow changes, nymph expiry, boiler breakages. */
    static void worldTick() {
        long now = Native950BossClock.now();
        if (blockedChannel < 0 || nextShift < 0) shift(now, false);
        else if (now >= nextShift) shift(now, true);
        java.util.Iterator<Map.Entry<String, Nymph>> it = NYMPHS.entrySet().iterator();
        while (it.hasNext()) {
            Nymph n = it.next().getValue();
            if (now >= n.until || n.npc == null || n.npc.hasFinished()) { Native950Dnd.despawnNpc(n.npc); it.remove(); }
        }
        Native950MiningLavaFlowBoilers.worldTick(now);
    }

    static void worldCleared() {
        for (Nymph n : NYMPHS.values()) Native950Dnd.despawnNpc(n.npc);
        NYMPHS.clear();
        Native950MiningLavaFlowBoilers.worldCleared();
    }

    // ------------------------------------------------------------------ crust progress (feature tag 320)

    /** Tag 320 v1: [1][int crust progress][long boiler repair tick]. */
    static int[] stored(Player p) {
        byte[] b = Native950FeatureState.stored(p).get(TAG);
        if (b == null || b.length != 13 || b[0] != 1) return new int[]{0, 0, 0};
        java.nio.ByteBuffer in = java.nio.ByteBuffer.wrap(b, 1, 12);
        int progress = in.getInt(); long repair = in.getLong();
        return new int[]{Math.max(0, progress), (int) (repair >>> 32), (int) repair};
    }

    static void store(Player p, int progress, long lastRepair) {
        java.nio.ByteBuffer out = java.nio.ByteBuffer.allocate(13);
        out.put((byte) 1).putInt(Math.max(0, progress)).putLong(lastRepair);
        Native950FeatureState.put(p, TAG, out.array());
    }

    public static int storedProgress(Player p) { return Math.min(stored(p)[0], 64_999); }

    public static void storeProgress(Player p, int progress) { store(p, progress, lastRepair(p)); }

    static long lastRepair(Player p) { int[] s = stored(p); return ((long) s[1] << 32) | (s[2] & 0xffffffffL); }

    static void storeRepair(Player p, long tick) { store(p, storedProgress(p), tick); }

    // ------------------------------------------------------------------ Liquid Gold Nymph

    static final class Nymph { final NPC npc; final long until; Nymph(NPC npc, long until) { this.npc = npc; this.until = until; } }
    static final Map<String, Nymph> NYMPHS = new HashMap<String, Nymph>();

    static Nymph nymph(Player p) {
        Nymph n = p == null ? null : NYMPHS.get(p.getUsername());
        return n != null && n.npc != null && !n.npc.hasFinished() ? n : null;
    }

    static boolean owns(NPC n, Player viewer) {
        Nymph mine = nymph(viewer);
        return mine != null && mine.npc == n;
    }

    static boolean isNymph(NPC n) {
        if (n == null || n.getId() != NYMPH) return false;
        for (Nymph x : NYMPHS.values()) if (x.npc == n) return true;
        return false;
    }

    /** The crust progress bar filled: the nymph rises beside the miner (one at a time per player). */
    public static void progressFilled(Player p) {
        if (p == null || nymph(p) != null) return;
        WorldTile at = freeBeside(p);
        NPC npc = Native950Dnd.spawnNpc(NYMPH, at, 0);
        NYMPHS.put(p.getUsername(), new Nymph(npc, Native950BossClock.now() + NYMPH_TICKS));
        // Liquid Gold Nymph: 'a message in the chatbox reads "A Liquid Gold Nymph rises out of the lava as you mine."' (#ffd700)
        p.sendMessage("<col=ffd700>A Liquid Gold Nymph rises out of the lava as you mine.</col>");
    }

    static WorldTile freeBeside(Player p) {
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
        for (int[] d : around) {
            WorldTile t = new WorldTile(p.getX() + d[0], p.getY() + d[1], p.getPlane());
            if (Native950BossAreas.floorFree(t, 1)) return t;
        }
        return new WorldTile(p);
    }

    static void dismiss(Player p) {
        Nymph n = p == null ? null : NYMPHS.remove(p.getUsername());
        if (n != null) Native950Dnd.despawnNpc(n.npc);
    }

    static boolean ownsItem(Player p, int... ids) {
        for (int id : ids) {
            if (p.getInventory().containsItem(id, 1) || p.getBank().containsItem(id, 1)) return true;
            for (Item worn : p.getEquipment().getItems().getItems()) if (worn != null && worn.getId() == id) return true;
        }
        return false;
    }

    static boolean wears(Player p, int... ids) {
        for (Item worn : p.getEquipment().getItems().getItems()) if (worn != null) for (int id : ids) if (worn.getId() == id) return true;
        return false;
    }

    /** Index of the next suit piece the player does not own, or -1 once all five are owned. */
    static int nextPiece(Player p) {
        for (int i = 0; i < SUIT.length; i++) if (!ownsItem(p, SUIT[i])) return i;
        return -1;
    }

    static int piecesWorn(Player p) { int n = 0; for (int[] piece : SUIT) if (wears(p, piece)) n++; return n; }

    static int gilded(int base) { for (int[] row : GILD) if (row[0] == base) return row[1]; return -1; }
    static int ungilded(int gilded) { for (int[] row : GILD) if (row[1] == gilded) return row[0]; return -1; }

    static final String TAKE_CARE = "Oh, doesn't it look FABULOUS? SO much better than your plain old one. Anyway, I have to go. See you around!";

    /** Talk-to on the player's own nymph: Transcript:Liquid Gold Nymph. */
    static void talkNymph(Player p, NPC n) {
        if (!owns(n, p)) return;
        List<Step> varrock = steps(me("Can I use the Varrock armour with the gold outfit?"),
                say(NYMPH, "Yes! The gold armour looks SO much better when you wear the complete set, so I've made a special arrangement..."),
                say(NYMPH, "If you've earned your Varrock armour, and you're wearing all five pieces of my gold outfit, you'll get the Varrock armour effect when mining."),
                act(() -> nextPiece(p) < 0 || (ownsItem(p, SUIT[0]) && ownsItem(p, SUIT[1]) && ownsItem(p, SUIT[2]) && ownsItem(p, SUIT[3]) && !ownsItem(p, SUIT[4]))
                        ? steps(say(NYMPH, "You COULD get the same effect by wearing the Varrock armour and the other four pieces of my set...but that won't look nearly as good.")) : null));
        List<Step> who = steps(me("Who are you?"), say(NYMPH, "Oh, you might say I'm an aesthete, my love. Just a humble appreciator of beauty."));
        int next = nextPiece(p);
        if (next >= 0) {
            String[] greet = {"Oh, darling, that outfit you're wearing is so DREARY. Wouldn't you rather wear something STYLISH and GOLD?",
                    "You're wearing a LITTLE gold...I suppose that's a START. Would you like another piece of the outfit?",
                    "You need more gold, darling! More GOLD! I have another piece of the outfit for you here.",
                    "You're starting to look good, darling! You should add more pieces to the gold outfit! Would you like another?",
                    "Oh, you're looking VERY good INDEED. There's just one more thing missing, though, I think. Would you like the final piece?"};
            talk(p, n, steps(say(NYMPH, greet[Math.min(4, piecesWorn(p))]),
                    menu("Select an option", labels("Yes, please!", "No, thanks.", "Can I use the Varrock armour with the gold outfit?", "Who are you?"),
                            steps(me("Yes, please!"), act(() -> givePiece(p, n))),
                            steps(me("No thanks."), say(NYMPH, "Oh, you have NO taste, my dear, but each to their own.")),
                            varrock, who)));
            return;
        }
        String greet = piecesWorn(p) == 5
                ? "Oh, you look magnificent! Oh! I have NO more costume items to give you. You have quite EXHAUSTED my supply. But if you were to give me your pickaxe, perhaps I could ENHANCE it..."
                : "I've given you a LOVELY golden outfit, but you're not wearing it! Never mind, never mind. Would you like me to add gold to your pickaxe?";
        talk(p, n, steps(say(NYMPH, greet),
                menu("Select an option", labels("Okay.", "Don't you have anything apart from gold?", "Can I use the Varrock armour with the gold outfit?", "Who are you?"),
                        steps(me("Okay."), menu("Select an option", labels("Ask the Nymph to coat the pickaxe in your toolbelt.", "Give the Nymph a different pickaxe."),
                                steps(act(() -> gildToolbelt(p, n))),
                                steps(say(NYMPH, "Just give me the pickaxe you'd like to be gold-plated."),
                                        box("<col=ffd700>Use a pickaxe on the Liquid Gold Nymph to have her coat it with gold.</col>")))),
                        steps(me("Don't you have anything apart from gold?"), say(NYMPH, "Well...I suppose I could give you some advice on Mining."),
                                box("The Liquid Gold Nymph gives you some advice on Mining."), act(() -> advice(p))),
                        varrock, who)));
    }

    static void talk(Player p, NPC n, List<Step> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script, () -> owns(n, p) && p.withinDistance(n, 16)));
    }

    static List<Step> givePiece(Player p, NPC n) {
        int next = nextPiece(p);
        if (next < 0 || !owns(n, p)) return null;
        if (!Native950Mining.verifiedItem(SUIT[next][0]) || !Native950Skilling.giveItem(p, SUIT[next][0], 1)) {
            p.sendMessage("You don't have enough inventory space.");
            return null;
        }
        return steps(item(SUIT[next][0], SUIT_BOX[next]), perform(() -> dismiss(p))); // one piece per encounter
    }

    static List<Step> advice(Player p) {
        if (nymph(p) == null) return null;
        dismiss(p);
        p.getSkills().addXp(Skills.MINING, NYMPH_XP);
        return null;
    }

    static List<Step> gildToolbelt(Player p, NPC n) {
        if (!owns(n, p)) return null;
        Map<Integer, Integer> belt = Native950Toolbelt.state(p);
        Integer current = null; Integer row = null;
        for (Map.Entry<Integer, Integer> e : belt.entrySet())
            if (Native950MiningData.pickaxe(e.getValue()) != null) { row = e.getKey(); current = e.getValue(); break; }
        if (current != null && current == CRYSTAL_PICKAXE)
            return steps(say(NYMPH, "That pickaxe is coated with crystal. I'm so sorry. I don't understand elven magic enough to add gold to crystal."));
        int gold = current == null ? -1 : gilded(current);
        if (gold < 0 || !Native950Mining.verifiedItem(gold)) return steps(say(NYMPH, "I'm so sorry. I can't add gold to that pickaxe."));
        belt.put(row, gold);
        Native950Toolbelt.sync(p);
        return steps(say(NYMPH, TAKE_CARE), perform(() -> dismiss(p)));
    }

    /** Item on the nymph: a basic pickaxe is gilded (full suit owned), anything else is refused with her lines. */
    static void itemOnNymph(Player p, NPC n, int slot, int itemId) {
        if (!owns(n, p)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        if (Native950MiningData.pickaxe(itemId) == null && gilded(itemId) < 0) { talk(p, n, steps(say(NYMPH, "Oh, no my dear. I only deal with pickaxes."))); return; }
        int gold = gilded(itemId);
        if (gold < 0 || nextPiece(p) >= 0 || !Native950Mining.verifiedItem(gold)) { talk(p, n, steps(say(NYMPH, "I'm SO sorry, but I can't add gold to that pickaxe."))); return; }
        if (!Native950QuestExchange.exchangeSlot(p, slot, itemId, new Item[]{new Item(gold)}, () -> 0, () -> owns(n, p), () -> { })) return;
        talk(p, n, steps(item(gold, "The Liquid Gold Nymph coats your pickaxe in gold!"), say(NYMPH, TAKE_CARE), perform(() -> dismiss(p))));
    }

    // ------------------------------------------------------------------ Foreman Jaak

    static void talkJaak(Player p, NPC n) {
        ensureFlow();
        List<Step> topics = new java.util.ArrayList<Step>();
        List<Step> menu = steps(menu("Select an option", labels("What do I get out of this?", "What do you mean...distractions?",
                        "What's all this for, anyway?", "How can I stand so close to the lava without being burned?", "Goodbye."),
                steps(me("What do I get out of this?"), say(JAAK, "You get experience in mining! It's a great way to practise your pickaxe skills without having to carry an inconvenient load of rocks away afterwards.")),
                steps(me("What do you mean...distractions?"), say(JAAK, "Firstly, ever since the latest chaos dwarf attack, the boilers have been playing up. If you spot one that's broken you can repair it with a hammer. You might find it gives you Smithing experience. Secondly, there's the Liquid Gold Nymph. She's harmless; she just wants to dress everyone in new clothes. If she gives you a gold pickaxe, I can remove the gold again if you decide you don't like it. Thirdly, the mine is...haunted. Sometimes an ancestor spirit will grab someone's pickaxe. If you defeat the possessed pickaxe, it'll give you a boost to Mining experience in the mine for ten minutes. Finally, watch out for a TzHaar hero and lava monster. I still don't know what the monster did, but if you can delay it enough for the hero to catch it, everyone in the area will find more gems when mining here for ten minutes.")),
                steps(me("What's all this for, anyway?"), say(JAAK, "This, my friend, is the power supply for the great city of Keldagrim! Heat from the lava flows boils water in the pipes, and the power is transferred to all of the city's machinery. It's a marvel of the modern age! Just...marvellous!")),
                steps(me("How can I stand so close to the lava without being burned?"), say(JAAK, "It's brilliant, isn't it? Just...brilliant! Logically, convection should make the air in this chamber hotter than an oven, and we'd all roast alive. But for some reason that doesn't happen!")),
                steps(me("Goodbye."))));
        List<Step> explain = join(steps(me("What do I have to do here?"),
                say(JAAK, "The lava here is only just above the rock's melting point. In order to keep the lava flowing, we have to constantly mine the crust that forms on the edges of the channels. You can mine anywhere you like, but there's usually a blockage in some segment or other, and you'll get experience more quickly from mining that segment. You can find the blockage using the flow gauges. The lava flows more slowly near the blockages. There are a few...distractions that pop up from time to time. You might want to keep an eye out for them. Any questions?")), menu);
        boolean gilded = false;
        for (int[] row : GILD) if (p.getInventory().containsItem(row[1], 1)) gilded = true;
        if (gilded)
            topics.add(menu("Choose an option", labels("What do I have to do here?", "Can you remove the gold from a pickaxe?", "Goodbye."), explain,
                    steps(me("Can you remove the gold from a pickaxe?"), say(JAAK, "You think it's tacky as well, eh? Sure. Just give me the pickaxe you want cleaned up."),
                            box("Use a gold-plated pickaxe on Foreman Jaak to have him remove the gold.")),
                    steps(me("Goodbye."))));
        else topics.add(menu("Choose an option", labels("What do I have to do here?", "Goodbye."), explain, steps(me("Goodbye."))));
        Native950Dnd.talk(p, n, join(steps(say(JAAK, "Get to work! There's a blockage in channel " + channelLetter(blockedChannel) + ".")), topics));
    }

    /** Using a gilded pickaxe on Foreman Jaak removes the gold. */
    static void itemOnJaak(Player p, NPC n, int slot, int itemId) {
        int base = ungilded(itemId);
        if (base < 0) return;
        Native950Dnd.talk(p, n, steps(say(JAAK, "Do you want me to remove the gold from that pickaxe?"),
                menu("Select an option", labels("Yes, please.", "No, thanks."),
                        steps(me("Yes, please."), act(() -> {
                            boolean done = Native950Mining.verifiedItem(base) && Native950QuestExchange.exchangeSlot(p, slot, itemId, new Item[]{new Item(base)},
                                    () -> 0, () -> !n.hasFinished(), () -> { });
                            return done ? steps(box("Foreman Jaak removes the gold from the pickaxe."),
                                    say(JAAK, "There you go. Now you can mine without hurting everyone's eyes.")) : null;
                        })),
                        steps(me("No, thanks."), say(JAAK, "Well, keep that thing away from me, then. I can't stand the...tackiness.")))));
    }

    // ------------------------------------------------------------------ steam gauges and the entrance

    /** APPROX (wiki silent on the text): the gauge reports its segment's flow. */
    static void checkGauge(Player p, WorldObject gauge) {
        p.sendMessage("The gauge shows the lava flowing at " + flow(gauge) + "% of its normal rate.");
    }

    /** Keldagrim Entrance 56990 -> inside; Exit 56989 -> Keldagrim. King of the Dwarves is required (not native: open). */
    static void travel(Player p, boolean in) {
        if (in) {
            String refusal = Native950HousingPortals.questRefusal(p, "King of the Dwarves");
            if (refusal != null) { p.sendMessage(refusal); return; }
        }
        p.resetWalkSteps();
        p.setNextWorldTile(in ? INSIDE : OUTSIDE);
    }
}

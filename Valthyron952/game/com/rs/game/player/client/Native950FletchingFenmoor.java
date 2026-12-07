package com.rs.game.player.client;

import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 fletching: the Fletching side of Fenmoor Totems (wiki "Fenmoor Totems", Havenhythe Part II, 28 September 2026),
 * on the 2721 map objects that are placed: the three carving hotspots (multilocs 140872/140873/140874 at 3922,1424 /
 * 3915,1426 / 3918,1425, player varbits 61959/61962/61965 selecting log -> frame -> partially carved -> finished, cache
 * objects 140875..140886 with "Fletch" / "Complete"), the totem deposit pile 140887 (3917,1431, "Deposit" / "Check")
 * and Mossteeth 25641 ("Talk to" / "Collect rewards", spawned east of the pile).
 *
 * <p>Wiki rules used: toad totem level 65 (roots, bark or logs), mollusc 85 (bark or logs), elemental 105 (logs);
 * "Petrified bark gives 430xp whether it is used on the Toad totem or on the Mollusc totem. Petrified logs give 705xp"
 * (roots 310); "Carving will consume petrified materials in the player's inventory and the totem deposit pile ...
 * continuing until the player runs out of suitable materials or until the totem is completed"; "wood will be prioritised
 * lowest to highest usable tier, and pull from the backpack before the deposit pile"; the pile "can hold up to 100 of each
 * type"; "A player's first toad totem will be advanced to the totem frame (roots) stage after using one material ... for
 * the first time only"; bundles small/standard/grand by tier, "Mossteeth can hold a maximum of 10 reward bundles";
 * Fenshell knife "increases the speed of fletching Fenmoor totems by 1 tick"; dialogue from Transcript:Fenmoor Totems.
 *
 * <p>APPROX (wiki silent): progress is 1,000 points with the frame at 280 and the carved stage at 775; points per material
 * (toad: roots 18, bark 29, logs 38; mollusc: bark 19, logs 26; elemental: logs 19) reproduce every material count range
 * of the Toad/Mollusc/Elemental totem pages; one carve every 4 ticks (3 with a wielded Fenshell knife); small/standard
 * bundle rarities use the grand bundle's published fractions; the tertiary table is unpublished and omitted.
 * LIMIT: the petrified trees, swamp braziers and Dry Heat are Woodcutting/Firemaking and the trees are not placed in the
 * 2721 map; the first-talk camera cutscene is not reproduced (its lines are); bogolin chathead expressions use the plain
 * talking expression. Sequence 38120 (knife, 49 frames, sounds 57742/57730; crystal 38122, fenshell 38124) is INFERRED
 * as the carving loop: it was added with the Fenshell knife's other knife variants.
 */
public final class Native950FletchingFenmoor {
    static final String PINS = "/native950/fletching-fenmoor-950.properties";
    public static final int TAG = 366, MOSSTEETH = 25641, PILE = 140887;
    static final int[] HOTSPOTS = {140872, 140873, 140874}, VARBITS = {61959, 61962, 61965};
    static final int ROOTS = 63888, BARK = 63889, LOGS = 63890;
    static final int[] MATERIALS = {ROOTS, BARK, LOGS};
    static final String[] MATERIAL_NAMES = {"petrified roots", "petrified bark", "petrified logs"};
    static final String[] TOTEMS = {"toad", "mollusc", "elemental"};
    public static final int[] BUNDLES = {63895, 63896, 63897};
    static final int[] LEVELS = {65, 85, 105};
    static final double[] XP = {310, 430, 705};
    static final int[][] POINTS = {{18, 29, 38}, {0, 19, 26}, {0, 0, 19}};
    static final int FRAME = 280, CARVED = 775, DONE = 1000, PILE_CAP = 100, BUNDLE_CAP = 10, WORK_TICKS = 4;
    static final int ANIM = 38120, ANIM_CRYSTAL = 38122, ANIM_FENSHELL = 38124;
    static final WorldTile MOSSTEETH_TILE = new WorldTile(3921, 1432, 0); // APPROX: "east of the totem deposit pile"
    static IntUnaryOperator random = n -> ThreadLocalRandom.current().nextInt(n);

    private Native950FletchingFenmoor() { }

    // ------------------------------------------------------------------ saved state (feature tag 366)

    /** v1: flags(1: intro seen, 2: helping), firstDone bits, made bits, pile[3], bundles[3], progress[3] (u16). */
    static final class State {
        int flags, firstDone, made; final int[] pile = new int[3], bundles = new int[3], progress = new int[3];
        byte[] encode() {
            byte[] b = new byte[1 + 3 + 3 + 3 + 6];
            b[0] = 1; b[1] = (byte) flags; b[2] = (byte) firstDone; b[3] = (byte) made;
            for (int i = 0; i < 3; i++) { b[4 + i] = (byte) pile[i]; b[7 + i] = (byte) bundles[i]; b[10 + 2 * i] = (byte) (progress[i] >>> 8); b[11 + 2 * i] = (byte) progress[i]; }
            return b;
        }
        static State decode(byte[] b) {
            State s = new State();
            if (b == null || b.length != 16 || b[0] != 1) return s;
            s.flags = b[1] & 3; s.firstDone = b[2] & 7; s.made = b[3] & 7;
            for (int i = 0; i < 3; i++) {
                s.pile[i] = Math.min(PILE_CAP, b[4 + i] & 255); s.bundles[i] = Math.min(BUNDLE_CAP, b[7 + i] & 255);
                s.progress[i] = Math.min(DONE, ((b[10 + 2 * i] & 255) << 8) | (b[11 + 2 * i] & 255));
            }
            return s;
        }
        int bundleTotal() { return bundles[0] + bundles[1] + bundles[2]; }
        boolean helping() { return (flags & 2) != 0; }
    }
    static State state(Player p) { return State.decode(Native950FeatureState.stored(p).get(TAG)); }
    static void save(Player p, State s) { Native950FeatureState.put(p, TAG, s.encode()); }

    static int stage(int progress) { return progress >= DONE ? 3 : progress >= CARVED ? 2 : progress >= FRAME ? 1 : 0; }

    // ------------------------------------------------------------------ varbits (hotspot forms)

    static void publish(Player p, State s) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return;
        for (int t = 0; t < 3; t++) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(VARBITS[t]);
            if (d == null || d.baseVar < 0) continue;
            p.getVarsManager().setVarBit(VARBITS[t], stage(s.progress[t]));
            int varp = p.getVarsManager().getValue(d.baseVar);
            p.getRealChannel().write(varp >= -128 && varp <= 127 ? Native950Packets.varpSmall(d.baseVar, varp) : Native950Packets.varp(d.baseVar, varp));
        }
    }
    private static final Object PUBLISHED = new Object();
    /** Once per session, when the player is in Fenmoor, the hotspots show the saved stages. */
    public static void tick(Player p) {
        if (p == null || p.getTemporaryAttributtes().containsKey(PUBLISHED) || p.getPlane() != 0
                || Math.abs(p.getX() - 3918) > 40 || Math.abs(p.getY() - 1428) > 40) return;
        p.getTemporaryAttributtes().put(PUBLISHED, Boolean.TRUE);
        Native950QuestPinFile.verify(PINS);
        publish(p, state(p));
    }

    // ------------------------------------------------------------------ objects

    static int hotspot(WorldObject o) { if (o != null) for (int t = 0; t < 3; t++) if (o.getId() == HOTSPOTS[t]) return t; return -1; }
    /** The form the client draws for this player: transforms [log, frame, partially carved, finished] = 140875 + t + 3 x stage. */
    static int drawn(Player p, int t) { return 140875 + t + 3 * stage(state(p).progress[t]); }
    /** A click names the drawn child of the hotspot multiloc. */
    public static boolean matches(WorldObject o, int id, Player p) { int t = hotspot(o); return t >= 0 && p != null && id == drawn(p, t); }
    public static boolean handles(WorldObject o, int option) { return o != null && (hotspot(o) >= 0 && option == 1 || o.getId() == PILE && (option == 1 || option == 2)); }

    public static void interact(Player p, WorldObject o, int option) {
        if (!handles(o, option)) return;
        Native950QuestPinFile.verify(PINS);
        State s = state(p);
        if (!s.helping()) { // Transcript: "Attempting to fletch totem" / "Attempting to deposit totem deposit pile"
            p.getDialogueManager().startDialogue(new Lines(new String[]{"N", o.getId() == PILE
                    ? "No no! Don't touch that. Speak to me first!" : "Hey come speak to me, before you start wrecking things!"}));
            return;
        }
        if (o.getId() == PILE) { if (option == 1) deposit(p, s); else check(p, s); return; }
        int t = hotspot(o);
        publish(p, s);
        if (stage(s.progress[t]) == 3) { complete(p, s, t); return; }
        String refusal = refusal(p, s, t);
        if (refusal != null) {
            if (refusal.startsWith("N:")) p.getDialogueManager().startDialogue(new Lines(new String[]{"N", refusal.substring(2)}));
            else p.sendMessage(refusal);
            return;
        }
        p.setNextFaceWorldTile(o);
        p.getActionManager().setAction(new Carve(new WorldObject(o), t));
    }

    static String refusal(Player p, State s, int t) {
        if (s.bundleTotal() >= BUNDLE_CAP) return "N:No more work. Mossteeth can't carry no more rewards.";
        if (p.getSkills().getLevel(Skills.FLETCHING) < LEVELS[t])
            return "You need a Fletching level of " + LEVELS[t] + " to carve the " + TOTEMS[t] + " totem."; // APPROX wording
        if (material(p, s, t) < 0) return "You have no suitable petrified wood to carve the " + TOTEMS[t] + " totem with."; // APPROX wording
        return null;
    }

    /** Lowest usable tier first, backpack before pile: the material index, +3 when it comes from the pile, or -1. */
    static int material(Player p, State s, int t) {
        for (int m = t; m < 3; m++) {
            if (POINTS[t][m] == 0) continue;
            if (p.getInventory().containsItem(MATERIALS[m], 1)) return m;
            if (s.pile[m] > 0) return m + 3;
        }
        return -1;
    }

    static void deposit(Player p, State s) {
        int moved = 0;
        for (int m = 0; m < 3; m++) {
            int held = p.getInventory().items.getNumberOf(MATERIALS[m]), room = PILE_CAP - s.pile[m], n = Math.min(held, room);
            if (n <= 0) continue;
            p.getInventory().deleteItem(MATERIALS[m], n); s.pile[m] += n; moved += n;
        }
        if (moved == 0) { p.sendMessage("You have no petrified wood the pile has room for."); return; } // APPROX wording
        save(p, s); p.getInventory().refresh();
        p.sendMessage("You add " + moved + " petrified wood to the totem deposit pile."); // APPROX wording
    }

    static void check(Player p, State s) {
        p.sendMessage("The totem deposit pile holds " + s.pile[0] + " petrified roots, " + s.pile[1] + " petrified bark and "
                + s.pile[2] + " petrified logs."); // APPROX wording
    }

    /** "Complete" on a finished totem: Mossteeth sends it off and keeps the bundle for the player. */
    static void complete(Player p, State s, int t) {
        if (s.bundleTotal() >= BUNDLE_CAP) { p.getDialogueManager().startDialogue(new Lines(new String[]{"N", "No more work. Mossteeth can't carry no more rewards."})); return; }
        s.progress[t] = 0; s.bundles[t]++; s.made |= 1 << t; save(p, s); publish(p, s);
        p.sendMessage("You complete the " + TOTEMS[t] + " totem. Mossteeth will keep your reward bundle."); // APPROX wording
    }

    /** One carve: consume one material, award its XP, add its progress; stops when out of material or the totem is done. */
    static final class Carve extends Action {
        final WorldObject spot; final int totem;
        Carve(WorldObject spot, int totem) { this.spot = spot; this.totem = totem; }
        boolean near(Player p) { return com.rs.game.World.getObjectWithType(spot, spot.getType()) != null && Native950Mining.inReach(p, spot); }
        int ticks(Player p) { return Native950FletchingSkills15.wieldsFenshell(p) ? WORK_TICKS - 1 : WORK_TICKS; }
        int anim(Player p) { return Native950FletchingSkills15.wieldsFenshell(p) ? ANIM_FENSHELL : Native950FletchingKnife.active(p) != null ? ANIM_CRYSTAL : ANIM; }
        @Override public boolean start(Player p) {
            if (!Native950Production.Recipe.ready(p) || !near(p) || refusal(p, state(p), totem) != null) return false;
            p.setNextAnimation(new Animation(anim(p))); setActionDelay(p, ticks(p) - 1); return true;
        }
        @Override public boolean process(Player p) { return Native950Production.Recipe.ready(p) && near(p); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            State s = state(p);
            if (stage(s.progress[totem]) == 3 || refusal(p, s, totem) != null) return -1;
            int pick = material(p, s, totem), m = pick % 3;
            if (pick >= 3) s.pile[m]--; else p.getInventory().deleteItem(MATERIALS[m], 1);
            int before = s.progress[totem];
            int after = Math.min(DONE, before + POINTS[totem][m]);
            if ((s.firstDone & (1 << totem)) == 0) { after = Math.max(after, FRAME); s.firstDone |= 1 << totem; }
            s.progress[totem] = after; save(p, s);
            double xp = XP[m] * (1 + Native950FletchingSkills15.passiveBonus(p));
            p.getSkills().addXp(Skills.FLETCHING, xp); Native950SkillingPets.experience(p, Skills.FLETCHING, XP[m]);
            if (stage(after) != stage(before)) publish(p, s);
            if (after >= DONE) { p.sendMessage("The " + TOTEMS[totem] + " totem is finished."); return -1; } // APPROX wording
            if (material(p, s, totem) < 0) return -1;
            p.setNextAnimation(new Animation(anim(p)));
            return ticks(p) - 1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ Mossteeth

    public static boolean handlesNpc(NPC npc, int option) { return npc != null && npc.getId() == MOSSTEETH && (option == 1 || option == 2); }

    public static void interactNpc(Player p, NPC npc, int option) {
        if (!handlesNpc(npc, option)) return;
        Native950QuestPinFile.verify(PINS);
        State s = state(p); publish(p, s);
        if (option == 2) { collect(p, s, false); return; }
        if (s.helping()) { p.getDialogueManager().startDialogue(new Lines(new String[]{"N", "What doing?", "O", "Can I have my rewards?|Nothing"},
                choice -> { if (choice == 0) collect(p, state(p), true); else p.getDialogueManager().startDialogue(new Lines(new String[]{"N", "Then stop staring. Making me uncomfy."})); })); return; }
        if ((s.flags & 1) != 0) { p.getDialogueManager().startDialogue(new Lines(new String[]{"N", "Oh. You back.", "N", "Ready to help?"}, null, true)); return; }
        p.getDialogueManager().startDialogue(new Lines(FIRST, null, true));
    }

    /** Transcript:Fenmoor Totems "Talking to Mossteeth for the first time" (the camera moves are not reproduced). */
    static final String[] FIRST = {
        "N", "Waterface send you? You here to help?", "P", "Uh...Maybe? What's happening here?", "N", "Work. Big bog work.",
        "N", "We chop the husk-trees.", "N", "We make the totems after.", "N", "Red ones creep close when folk go slack.",
        "P", "Red ones?", "N", "Mean ones. Stinky ones.", "N", "Best not let them get brave.", "N", "Bogolin totems stop them in their tracks!",
        "P", "And you need help with that?", "N", "Yeah, yeah.", "N", "Not many left with good hands for the work.", "N", "You can chop, yeah?",
        "INTRO", "",
        "N", "Good. Watch close, dryfoot.", "N", "See that?", "P", "The big trees?", "N", "Yeah. Yeah.", "N", "Three of 'em.",
        "N", "Chop 'em for roots, bark, and wood.", "P", "Do I just chop any of them?", "N", "No, no. One tree at a time.", "P", "How do I tell?",
        "N", "Tree leaks the good sap then.", "N", "That when the best wood comes.", "N", "Chop too hard, tree goes dull.", "N", "Then we leave it be a while.",
        "P", "So I look for the sap?", "N", "Look for the glow.", "N", "Or listen. We shout when tree changes.", "N", "Not done yet. Keep the fires lit too.",
        "N", "Good fire makes chopping easier.", "N", "Makes tree less soggy.", "P", "Right. Chop the tree, feed the fires...", "N", "Yeah. Now you got it.",
        "N", "Then bring extra materials here.", "N", "Can stash some in the pile if you want to keep chopping.", "P", "And then you make the totems?",
        "N", "No, no.", "N", "You make the totems.", "P", "That sounds a lot like me doing all the work.", "N", "Red ones robbed lots of us.",
        "N", "Not many left good at totem work now.", "P", "So what do you do?", "N", "Mossteeth send the totems off.", "N", "Poof. Into the bog.",
        "N", "Helps keep the stinky reds back.", "P", "What's in it for me?", "N", "Mossteeth gives bundles.", "N", "Useful bits. Good bits.",
        "N", "Mossteeth keeps them till you ask.", "P", "So I chop, tend fires, and work the totems?", "N", "Yes. Chop trees. Feed fires. Carve totems.",
        "N", "Help the bog, bog helps back."};

    static void collect(Player p, State s, boolean fromTalk) {
        if (s.bundleTotal() == 0) { p.getDialogueManager().startDialogue(new Lines(new String[]{"N", "No bundle for you. Not yet."})); return; }
        for (int t = 0; t < 3; t++) {
            if (s.bundles[t] == 0) continue;
            if (!Native950Skilling.giveItem(p, BUNDLES[t], s.bundles[t])) { p.sendMessage("You need a free backpack space for your reward bundles."); break; } // APPROX wording
            s.bundles[t] = 0;
        }
        save(p, s);
        p.getDialogueManager().startDialogue(new Lines(new String[]{"N", "There. Enjoy."}));
    }

    /** A transcript-driven conversation: N = Mossteeth, P = player, O = options ("a|b"), INTRO = the "I can. Show me." fork. */
    static final class Lines extends Dialogue {
        final String[] script; final java.util.function.IntConsumer onChoice; final boolean recruiting; int at, stage;
        Lines(String[] script) { this(script, null, false); }
        Lines(String[] script, java.util.function.IntConsumer onChoice) { this(script, onChoice, false); }
        Lines(String[] script, java.util.function.IntConsumer onChoice, boolean recruiting) { this.script = script; this.onChoice = onChoice; this.recruiting = recruiting; }
        @Override public void start() { at = 0; next(); }
        private void next() {
            if (at >= script.length) {
                if (recruiting) { stage = 2; sendOptionsDialogue("Select an option", "All right, I'll help.", "Maybe later."); return; }
                end(); return;
            }
            String who = script[at], text = script[at + 1]; at += 2;
            if ("N".equals(who)) { stage = 0; sendNPCDialogue(MOSSTEETH, PLAIN_TALKING_FACE, text); }
            else if ("P".equals(who)) { stage = 0; sendPlayerDialogue(PLAIN_TALKING_FACE, text); }
            else if ("O".equals(who)) { stage = 1; sendOptionsDialogue("Select an option", text.split("\\|")); }
            else if ("INTRO".equals(who)) { stage = 3; sendOptionsDialogue("Select an option", "I can. Show me.", "Not right now."); }
        }
        @Override public void run(int interfaceId, int componentId) {
            if (stage == 1) { end(); if (onChoice != null) onChoice.accept(componentId == OPTION_1 ? 0 : 1); return; }
            if (stage == 3) {
                if (componentId == OPTION_1) { State s = state(player); s.flags |= 1; save(player, s); stage = 0; sendPlayerDialogue(PLAIN_TALKING_FACE, "I can. Show me."); return; }
                stage = 4; sendPlayerDialogue(PLAIN_TALKING_FACE, "Not right now."); return;
            }
            if (stage == 4) { stage = 5; sendNPCDialogue(MOSSTEETH, PLAIN_TALKING_FACE, "Then don't stand about or you sink."); return; }
            if (stage == 5 || stage == 7 || stage == 9) { end(); return; }
            if (stage == 2) {
                if (componentId == OPTION_1) { State s = state(player); s.flags |= 3; save(player, s); stage = 6; sendPlayerDialogue(PLAIN_TALKING_FACE, "All right, I'll help."); return; }
                stage = 8; sendPlayerDialogue(PLAIN_TALKING_FACE, "Maybe later."); return;
            }
            if (stage == 6) { stage = 10; sendNPCDialogue(MOSSTEETH, PLAIN_TALKING_FACE, "Good. Work sorted then."); return; }
            if (stage == 10) { stage = 7; sendNPCDialogue(MOSSTEETH, PLAIN_TALKING_FACE, "Go make totems and come back to Mossteeth for your bundles."); return; }
            if (stage == 8) { stage = 9; sendNPCDialogue(MOSSTEETH, PLAIN_TALKING_FACE, "Later better than never."); return; }
            next();
        }
        @Override public void finish() { }
    }

    // ------------------------------------------------------------------ reward bundles

    public static boolean handlesItem(int id, String option) {
        if (!"Open".equalsIgnoreCase(option)) return false;
        for (int b : BUNDLES) if (b == id) return true;
        return false;
    }

    /** {item, amount, weight per 1000}: grand bundle fractions (wiki Grand totem reward bundle); small/standard APPROX. */
    static final int[][] TABLE_GRAND = {{63901, 1, 5}, {63903, 1, 5}, {63906, 1, 29}, {63908, 1, 20}, {64003, 2, 150}, {64002, 2, 200},
            {21622, 6, 150}, {54924, 5, 150}, {1399, 3, 200}, {53, 90, 100}, {63391, 30, 100}, {31867, 5, 50}, {1515, 24, 100},
            {1513, 18, 100}, {63905, 1, 50}, {63894, 25, 50}, {41223, 3, 200}};
    static final int[][] TABLE_SMALL = {{63901, 1, 5}, {63903, 1, 5}, {63906, 1, 29}, {63908, 1, 20}, {64003, 2, 150}, {64002, 2, 150},
            {21622, 6, 150}, {5972, 6, 150}, {41223, 3, 150}, {1399, 3, 150}, {4698, 20, 150}, {53, 90, 150}, {63391, 30, 150},
            {31867, 5, 150}, {63894, 25, 150}, {1515, 24, 150}, {1513, 18, 150}, {54924, 5, 150}, {5073, 1, 150}};
    static final int[][] TABLE_STANDARD = {{63901, 1, 5}, {63903, 1, 5}, {63906, 1, 29}, {63908, 1, 20}, {64003, 2, 150}, {64002, 2, 150},
            {21623, 6, 150}, {41224, 3, 150}, {5973, 6, 150}, {1400, 3, 150}, {4698, 20, 150}, {53, 90, 150}, {63391, 30, 150},
            {31867, 5, 150}, {63894, 25, 150}, {1516, 24, 150}};

    static int[] roll(int[][] table) {
        int total = 0; for (int[] row : table) total += row[2];
        int r = random.applyAsInt(total);
        for (int[] row : table) { if (r < row[2]) return row; r -= row[2]; }
        return table[table.length - 1];
    }

    /** Small: 1 roll; standard: 2 rolls; grand: 3 to 5 rolls (wiki bundle pages). */
    public static void open(Player p, int slot) {
        Item bundle = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (bundle == null || !handlesItem(bundle.getId(), "Open")) return;
        Native950QuestPinFile.verify(PINS);
        int tier = bundle.getId() == BUNDLES[0] ? 0 : bundle.getId() == BUNDLES[1] ? 1 : 2;
        int rolls = tier == 0 ? 1 : tier == 1 ? 2 : 3 + random.applyAsInt(3);
        int[][] table = tier == 0 ? TABLE_SMALL : tier == 1 ? TABLE_STANDARD : TABLE_GRAND;
        Item[] loot = new Item[rolls];
        for (int i = 0; i < rolls; i++) { int[] row = roll(table); loot[i] = new Item(row[0], row[1]); }
        if (!Native950Skilling.canGiveItems(p, loot)) { p.sendMessage("You need more free backpack space to open the bundle."); return; } // APPROX wording
        p.getInventory().deleteItem(slot, new Item(bundle.getId(), 1));
        Native950Skilling.giveItems(p, loot);
        p.sendMessage("You open the bundle."); // APPROX wording
    }
}

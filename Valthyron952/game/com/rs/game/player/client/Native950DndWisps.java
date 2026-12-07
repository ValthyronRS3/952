package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * BIG8P2 "dnd": Wisps of the Grove (RS3 wiki "Wisps of the Grove", "Transcript:Teelee", "Transcript:Wisp jar",
 * "Transcript:Offering cradle", "Wisp jar", "Wisp elixir", "Vinny", "Map:Wisps of the Grove"; fetched 28 Sep 2026).
 *
 * <p><b>Map</b>: The Lost Grove is in this cache at x 1290-1460, y 5536-5730 (pass 1 looked at the wiki's world-map
 * display coordinates, which are the Soul Wars map). The wiki's grove pins translate to game tiles by (-576, +2496):
 * standstone 109806 display (1950,3040) = game (1374,5536), Magical Mushrooms 111371 (1937,3140) = (1361,5636). Teelee
 * (24829, wiki pin 1969,3121) stands at (1393,5617) among the five placed toadstool multilocs 109914-109918, which the
 * client colours per player from varbits 30285-30289 (varp 7418): 0 purple, 1 yellow, 2 red, 3 blue, 4 green
 * (their transform lists). Varbit 30284 (same varp) is "done this week": the tracker (scripts 12120/12168) reads it and
 * the cache's wisp multilocs 25448/25450/25452/25454 turn from the catchable red/purple/yellow/blue wisp into its
 * uncatchable twin (the green one's id was reused: 25446 = Lokar Searunner). The engine refuses variable-form NPC spawns,
 * so the catchable forms 24843-24847 are spawned directly and the handler refuses a player who made this week's
 * offering (APPROXIMATION: retail shows that player the uncatchable twin).
 *
 * <p><b>Rules</b>: Teelee's "Wisps of the Grove" (or the dialogue's Yes) hands a wisp jar (41110) and re-rolls the five
 * mushroom colours each attempt; one wisp of each colour shown is needed ("If the mushrooms are the same colours you'll
 * only need to find one wisp of that colour"). Wisps are caught with "Catch" or the jar's "Tap" (a wisp within 3
 * tiles); "Check wisps" lists what is missing. A full jar becomes the wisp elixir (41111); "Give offering" on the
 * offering cradle (109803) grants Hunter and Farming XP at the medium XP lamp rate each (wiki "Wisp elixir": "equivalent
 * to the experience gained from a medium XP lamp"; the lamp curve of {@link Native950XpLamps}), rolls Vinny (41112) at
 * 1/100 and completes the week. Dying loses the jar and the progress. Weekly (Wednesday 00:00 UTC); the weekly reset
 * token resets it (tracker entry "wisps").
 *
 * <p><b>World</b>: one wisp of each colour is out on the island at a time ("Wisp colours are unique to each world"),
 * at one of its wiki map pins (translated); each wisp drifts to another of its pins every {@link #RELOCATE_TICKS}
 * ticks (the interval is not published; 10 minutes chosen).
 */
final class Native950DndWisps implements Native950BossModule {
    static final String KEY = "dnd:wisps", DND = "wisps";
    static final int TEELEE = 24829, JAR = 41110, ELIXIR = 41111, VINNY = 41112, CRADLE = 109803;
    static final int DONE_VARBIT = 30284, TOADSTOOL_VARBIT = 30285, VARP = 7418;
    static final int[] TOADSTOOLS = {109914, 109915, 109916, 109917, 109918};
    static final WorldTile TEELEE_TILE = new WorldTile(1393, 5617, 0);
    /** Colours in the toadstool varbit order (0 purple .. 4 green). */
    static final String[] COLOURS = {"purple", "yellow", "red", "blue", "green"};
    static final String[] COLOUR_HEX = {"E000FF", "FBFF00", "FF0000", "00F7FF", "00FF00"};
    static final String[] CHECK_HEX = {"E000FF", "FBFF00", "FF0000", "237CCE", "00FF00"};
    /** The catchable form per colour: spawned directly (the engine refuses variable-form NPC spawns). */
    static final int[] CATCHABLE = {24845, 24846, 24844, 24847, 24843};
    static final int[] SPAWN_ID = CATCHABLE;
    /** The cache's multiloc parents on varbit 30284 (catchable / uncatchable), pinned as evidence of its meaning. */
    static final int[] MULTILOC = {25450, 25452, 25448, 25454};
    static final int[] UNCATCHABLE = {25451, 25453, 25449, 25455, 25447};
    static final int RELOCATE_TICKS = 1000, TAP_RANGE = 3;
    static final int OFFSET_X = -576, OFFSET_Y = 2496;
    /** Wiki "Map:Wisps of the Grove" pins (display coordinates), per colour in {@link #COLOURS} order. */
    static final int[][][] PINS = {
            {{1906, 3186}, {1909, 3160}, {1912, 3211}, {1999, 3229}},             // purple
            {{1904, 3120}, {1921, 3197}, {1945, 3231}, {1981, 3171}},             // yellow
            {{1886, 3119}, {1920, 3196}, {1962, 3220}, {2012, 3195}},             // red (the second "Green wisp" row, red fill)
            {{1910, 3161}, {1922, 3198}, {1995, 3189}},                           // blue
            {{1901, 3171}, {1908, 3159}, {1994, 3188}}};                          // green

    static WorldTile game(int[] display) { return new WorldTile(display[0] + OFFSET_X, display[1] + OFFSET_Y, 0); }
    static boolean inGrove(WorldTile t) { return t.getPlane() == 0 && t.getX() >= 1290 && t.getX() <= 1460 && t.getY() >= 5536 && t.getY() <= 5740; }

    final NPC[] wisps = new NPC[5];
    final int[] pin = new int[5];
    NPC teelee;
    long tick, relocateAt = -1;
    boolean spawn = true;
    Native950BossRandom random;

    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndWisps live() { return Native950BSysDistractions.activity(Native950DndWisps.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(TEELEE, "Teelee");
        for (int c = 0; c < 5; c++) {
            String name = Character.toUpperCase(COLOURS[c].charAt(0)) + COLOURS[c].substring(1) + " wisp";
            Native950Dnd.requireNpc(CATCHABLE[c], name); Native950Dnd.requireNpc(UNCATCHABLE[c], name);
        }
        Native950Dnd.requireItem(JAR, "Wisp jar"); Native950Dnd.requireItem(ELIXIR, "Wisp elixir"); Native950Dnd.requireItem(VINNY, "Vinny");
        Native950Dnd.requireObject(CRADLE, "Offering cradle");
        if (com.rs.cache.Cache.STORE == null) return;
        for (int c = 0; c < 4; c++) {
            com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(MULTILOC[c]);
            if (d.varbitId != DONE_VARBIT || d.transformTo == null || d.transformTo[0] != CATCHABLE[c] || d.transformTo[1] != UNCATCHABLE[c])
                throw new IllegalStateException("wisp multiloc " + MULTILOC[c] + " moved");
        }
        for (int i = 0; i < 5; i++) {
            com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(TOADSTOOLS[i]);
            if (d.configFileId != TOADSTOOL_VARBIT + i || d.transforms == null || d.transforms.length < 5) throw new IllegalStateException("toadstool " + TOADSTOOLS[i] + " moved");
            String[] names = {"Purple toadstool", "Yellow toadstool", "Red toadstool", "Blue toadstool", "Green toadstool"};
            for (int c = 0; c < 5; c++) Native950Dnd.requireObject(d.transforms[c], names[c]);
        }
        for (int v = DONE_VARBIT; v <= TOADSTOOL_VARBIT + 4; v++) {
            com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(v);
            if (d.baseVar != VARP) throw new IllegalStateException("wisp varbit " + v + " moved");
        }
    }

    public int[] npcIds() { return new int[]{TEELEE, 24843, 24844, 24845, 24846, 24847}; }
    public int[] objectIds() { return new int[]{CRADLE}; }
    public int[] itemIds() { return new int[]{JAR, ELIXIR}; }

    // ------------------------------------------------------------------ world

    public void worldTick() {
        tick++;
        if (!spawn) return;
        if (teelee == null || teelee.hasFinished()) spawnTeelee();
        if (relocateAt < 0 || tick >= relocateAt) { relocateAll(); relocateAt = tick + RELOCATE_TICKS; }
    }

    void spawnTeelee() {
        try { World.getRegion(TEELEE_TILE.getRegionId(), true); } catch (RuntimeException unavailable) { return; }
        teelee = Native950Dnd.spawnNpc(TEELEE, TEELEE_TILE, 0);
    }

    void relocateAll() { for (int c = 0; c < 5; c++) relocate(c); }

    /** Moves the wisp of colour {@code c} to another of its pins (a fresh NPC, as a wisp fades and reappears). */
    void relocate(int c) {
        int n = PINS[c].length, next = n == 1 ? 0 : random().between(0, n - 1);
        if (wisps[c] != null && next == pin[c] && n > 1) next = (next + 1) % n;
        WorldTile t = game(PINS[c][next]);
        try { World.getRegion(t.getRegionId(), true); } catch (RuntimeException unavailable) { return; }
        WorldTile free = Native950DndEvilTree.freeNear(t, 3);
        if (free == null) return;
        Native950Dnd.despawnNpc(wisps[c]);
        wisps[c] = Native950Dnd.spawnNpc(SPAWN_ID[c], free, 3);
        pin[c] = next;
    }

    public void worldCleared() { teelee = null; for (int c = 0; c < 5; c++) wisps[c] = null; relocateAt = -1; }

    int colourOf(NPC n) { for (int c = 0; c < 5; c++) if (wisps[c] == n) return c; return -1; }

    // ------------------------------------------------------------------ per-player state

    /** The five mushroom colours this attempt (0..4 each), or null before the first jar. */
    static final long ROLLED = 1L << 20;
    static int[] colours(Player p) {
        long packed = Native950Dnd.get(p, "wisps.colours");
        if ((packed & ROLLED) == 0) return null;
        int[] out = new int[5];
        for (int i = 0; i < 5; i++) out[i] = (int) ((packed >> (i * 3)) & 7);
        for (int c : out) if (c > 4) return null;
        return out;
    }
    static int needed(Player p) { int[] cs = colours(p); int m = 0; if (cs != null) for (int c : cs) m |= 1 << c; return m; }
    static int caught(Player p) { return (int) Native950Dnd.get(p, "wisps.caught"); }
    static boolean doneThisWeek(Player p) { return Native950Dnd.used(p, DND, Native950Dnd.Period.WEEKLY) > 0; }
    static boolean full(Player p) { int need = needed(p); return need != 0 && (caught(p) & need) == need; }

    void roll(Player p) {
        long packed = ROLLED;
        for (int i = 0; i < 5; i++) packed |= (long) random().between(0, 4) << (i * 3);
        Native950Dnd.put(p, "wisps.colours", packed);
        Native950Dnd.put(p, "wisps.caught", 0);
        publish(p);
    }

    /** Toadstool colours + the weekly done flag for this player (varp 7418). */
    static void publish(Player p) {
        int[] cs = colours(p);
        try {
            for (int i = 0; i < 5; i++) Native950DndTrackerVars.send(p, TOADSTOOL_VARBIT + i, cs == null ? 5 : cs[i]);
            Native950DndTrackerVars.send(p, DONE_VARBIT, doneThisWeek(p) ? 1 : 0);
        } catch (RuntimeException unbound) { System.out.println("[dnd] wisp varbits not sent: " + unbound); }
        Native950DndTrackerVars.refresh(p);
    }

    static {
        Native950DndTrackerVars.register(DONE_VARBIT, VARP, p -> doneThisWeek(p) ? 1 : 0);
    }

    public void onLogin(Player p) { publish(p); }

    public void onPlayerDeath(Player p) {
        // "If the player dies while playing Wisps of the Grove, they will lose the wisp jar and will have to restart."
        if (colours(p) == null && Native950Dnd.carried(p, JAR) == 0) return;
        int jars = Native950Dnd.carried(p, JAR);
        if (jars > 0) p.getInventory().deleteItem(JAR, jars);
        Native950Dnd.put(p, "wisps.colours", 0); Native950Dnd.put(p, "wisps.caught", 0);
        publish(p);
    }

    // ------------------------------------------------------------------ NPCs

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || !inGrove(n)) return false;
        if (n == teelee || n.getId() == TEELEE) return option == 1 || option == 3;
        return colourOf(n) >= 0 && option == 1;
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == TEELEE) { if (option == 3) wispsOfTheGrove(p, n); else talk(p, n); return; }
        int c = colourOf(n);
        if (c >= 0) catchWisp(p, c);
    }

    public String examineNpc(Player p, NPC n) {
        if (colourOf(n) >= 0) return "A wisp, drawn to the magic of the grove.";
        return null;
    }

    void talk(Player p, NPC n) {
        if (Native950Dnd.get(p, "wisps.met") == 0) {
            Native950Dnd.talk(p, n, steps(
                    me("Greetings! These are some interesting looking mushrooms."),
                    say(TEELEE, "Oh, hello! Why, yes, yes they are!"),
                    say(TEELEE, "I haven't seen you around here before. My name's Teelee. It's very nice to meet you."),
                    say(TEELEE, "When our great tree requires additional nutrients, it channels its needs through these mushrooms. The colour of each mushroom informs us which essence we must gather from the wisps."),
                    say(TEELEE, "Actually, I'm guarding the mushrooms. Usually Bub or I will collect the energy while the other watches over the mushrooms, but she went exploring and still hasn't returned."),
                    say(TEELEE, "I could offer you something in return if you could help me out. What do you say?"),
                    box("Wisps of the Grove is a weekly Distraction and Diversion that awards Farming and Hunter XP upon completion. Once started, you'll receive a jar from Teelee. Take note of the mushrooms around the stones, and collect wisps to match."),
                    perform(() -> Native950Dnd.put(p, "wisps.met", 1)),
                    menu("Would you like to aid Teelee this week?", labels("Yes.", "No."),
                            steps(me("Hmm. Unknown rewards from a complete stranger seem right up my alley. Count me in. What exactly do I need to do?"),
                                    say(TEELEE, "Excellent! Thank you so much! Right, so you need to take this jar and collect the wisps of the corresponding mushroom colours shown here. Once you've done that, come back and see me."),
                                    say(TEELEE, "You'll find the wisps spread out across the grove. If the mushrooms are the same colours you'll only need to find one wisp of that colour! Best of luck!"),
                                    act(() -> jarSteps(p))),
                            steps(me("Sorry, maybe another time. I first want to take a look around this grove."),
                                    say(TEELEE, "Very well. If you change your mind, I'll be right here!")))));
            return;
        }
        Native950Dnd.talk(p, n, steps(menu("What would you like to say?", labels("Who are you?", "How does this work again?", "Wisps of the Grove"),
                steps(say(TEELEE, "D'awww...asking about little old me?"),
                        say(TEELEE, "I'm Teelee, the forager. I'm in charge of ensuring the tree spirits get their weekly offering of wisps and mushrooms!")),
                steps(me("Hello, Teelee. Can you please remind me about the wisps?"),
                        say(TEELEE, "Of course! We gather essence from the wisps to create an elixir, which we offer to the great tree near the centre of the grove."),
                        say(TEELEE, "First, you need a jar from me, then you'll need to find wisps corresponding to the colours of these mushrooms. Then just pop back to me! It's really simple!"),
                        menu("Would you like to aid Teelee this week?", labels("Yes", "No"),
                                steps(me("Sure!"), act(() -> jarSteps(p))),
                                steps(me("Maybe later, Teelee. I'm too busy right now.")))),
                steps(act(() -> jarSteps(p))))));
    }

    void wispsOfTheGrove(Player p, NPC n) { Native950Dnd.talk(p, n, jarSteps(p)); }

    /** Teelee's "Wisps of the Grove" answer for the player's current state (transcript "Wisps of the Grove"). */
    List<Step> jarSteps(Player p) {
        if (doneThisWeek(p)) return steps(say(TEELEE, "Thank you so much for completing the ritual! Be sure to come back to help us with the next offering!"));
        if (Native950Dnd.carried(p, ELIXIR) > 0) return steps(say(TEELEE, "Don't lose that, puddin'. Take it to the cradle under the great tree and pour it on!"));
        if (Native950Dnd.carried(p, JAR) > 0 && colours(p) != null) {
            if (!full(p)) return steps(say(TEELEE, "Let me check that jar for you!"),
                    say(TEELEE, "This jar doesn't yet look full. Wander around the grove and keep an eye out for wisps the same colour as these mushrooms."));
            return steps(say(TEELEE, "Let me check that jar for you!"),
                    say(TEELEE, "Oh, you've filled the jar already! Pass it over here and I'll make the mixture for the offering."),
                    act(() -> {
                        if (!full(p) || !Native950Dnd.take(p, JAR, 1)) return null;
                        Native950Dnd.give(p, ELIXIR, 1);
                        return steps(item(ELIXIR, "Teelee takes your jar, blends a few mushrooms with the wisp essence and then hands it back to you."),
                                say(TEELEE, "Right. All set. Now if you take this elixir to the centre of the grove, you'll find a spherical cradle. Pour it over the cradle to perform the offering."));
                    }));
        }
        return steps(act(() -> {
            if (!Native950Skilling.hasSpace(p, JAR, 1)) return steps(say(TEELEE, "You should clear some inventory space before you can help."));
            if (Native950Dnd.carried(p, JAR) == 0 && !Native950Skilling.giveItem(p, JAR, 1)) return null;
            roll(p);
            return steps(item(JAR, "Teelee hands you a jar."),
                    say(TEELEE, "The mushrooms have just changed, so you best get foraging whilst I harvest them. Good luck!"));
        }));
    }

    // ------------------------------------------------------------------ catching

    /** Catch (or Tap near) the wisp of colour {@code c}. */
    boolean catchWisp(Player p, int c) {
        if (Native950Dnd.carried(p, JAR) == 0 || colours(p) == null || doneThisWeek(p)) {
            p.sendMessage("The wisp flies away, disinterested in pleasing the tree spirits.");
            return false;
        }
        if ((needed(p) & (1 << c)) == 0) { p.sendMessage("The wisp flies away, disinterested in pleasing the tree spirits."); return false; }
        if ((caught(p) & (1 << c)) != 0) { p.sendMessage("You don't need to catch any more wisps of this colour."); return false; }
        NPC w = wisps[c];
        if (w != null) p.setNextFaceWorldTile(w);
        p.setNextAnimation(new Animation(827));
        Native950Dnd.put(p, "wisps.caught", caught(p) | (1 << c));
        String name = Character.toUpperCase(COLOURS[c].charAt(0)) + COLOURS[c].substring(1) + " wisp";
        p.sendMessage("You gently catch a <col=" + COLOUR_HEX[c] + ">" + name + "</col> floating nearby and place it in your jar.");
        if (full(p)) p.sendMessage("As you peer into the jar, you see you have all the wisp colours you need to hand over to Teelee.");
        return true;
    }

    /** The jar's "Tap": catches an assigned wisp within {@link #TAP_RANGE} tiles. */
    boolean tap(Player p) {
        NPC near = null; int colour = -1;
        for (int c = 0; c < 5; c++) {
            NPC w = wisps[c];
            if (w != null && !w.hasFinished() && w.getPlane() == p.getPlane() && p.withinDistance(w, TAP_RANGE)) {
                boolean wanted = (needed(p) & (1 << c)) != 0 && (caught(p) & (1 << c)) == 0;
                if (near == null || wanted) { near = w; colour = c; if (wanted) break; }
            }
        }
        if (near == null) { p.sendMessage("You tap the jar but no wisps are attracted to it."); return false; }
        return catchWisp(p, colour);
    }

    void check(Player p) {
        if (colours(p) == null) { p.sendMessage("The jar is empty. Talk to Teelee to find out which wisps are needed."); return; }
        if (full(p)) { p.sendMessage("As you peer into the jar, you see you have all the wisp colours you need to hand over to Teelee."); return; }
        int missing = needed(p) & ~caught(p);
        int[] order = {3, 4, 0, 2, 1}; // blue, green, purple, red, yellow (the transcript's order)
        for (int c : order) if ((missing & (1 << c)) != 0) p.sendMessage("You still need to find a <col=" + CHECK_HEX[c] + ">" + COLOURS[c] + " wisp.</col>");
    }

    // ------------------------------------------------------------------ items and the cradle

    public boolean handlesItem(Player p, int id, String option) {
        return id == JAR && ("Tap".equalsIgnoreCase(option) || "Check wisps".equalsIgnoreCase(option))
                || id == ELIXIR && "Drink".equalsIgnoreCase(option);
    }

    public void useInventory(Player p, int slot, int id, String option) {
        if (id == ELIXIR) { p.sendMessage("You'd better not drink it; you might grow a tail, or turn into a fairy."); return; }
        if ("Tap".equalsIgnoreCase(option)) tap(p); else check(p);
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) { return o != null && o.getId() == CRADLE && option == 1 && inGrove(o); }

    public void useObject(Player p, WorldObject o, int option) { offer(p); }

    public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return o != null && o.getId() == CRADLE && itemId == ELIXIR; }
    public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { offer(p); }

    /** "Give offering": the elixir becomes Hunter + Farming XP (medium lamp each), a 1/100 Vinny roll, and the week. */
    boolean offer(Player p) {
        if (Native950Dnd.carried(p, ELIXIR) == 0) { p.sendMessage("Nothing interesting happens."); return false; }
        if (doneThisWeek(p)) { p.sendMessage("The tree spirits have already received your offering this week."); return false; }
        Native950Dnd.take(p, ELIXIR, 1);
        p.setNextAnimation(new Animation(827));
        p.sendMessage("You pour the glowing liquid into the cradle.");
        double hunter = Native950XpLamps.reward(Skills.HUNTER, p.getSkills().getLevelForXp(Skills.HUNTER), 1);
        double farming = Native950XpLamps.reward(Skills.FARMING, p.getSkills().getLevelForXp(Skills.FARMING), 1);
        double h = p.getSkills().addNative950RewardXp(Skills.HUNTER, hunter);
        double f = p.getSkills().addNative950RewardXp(Skills.FARMING, farming);
        if (Native950Dnd.get(p, "wisps.vinny") == 0 && random().chance(0.01D)) {
            Native950Dnd.put(p, "wisps.vinny", 1);
            Native950Dnd.give(p, VINNY, 1);
            p.sendMessage("<col=00FF00>You have unlocked Vinny. It can be found and summoned from the pet interface.</col>");
        }
        Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        Native950LeaguesGlobal.groveOffering(p);
        Native950Dnd.put(p, "wisps.caught", 0);
        Native950Dnd.put(p, "wisps.colours", 0);
        publish(p);
        p.sendMessage(String.format(java.util.Locale.ROOT, "<col=00FF00>You have been rewarded %,.1f XP in Hunter and %,.1f XP in Farming.</col>", h, f));
        return true;
    }

    /** A weekly reset token for Wisps of the Grove: the offering can be made again. */
    static void tokenReset(Player p) { publish(p); }

    public String describe(Player p) {
        StringBuilder b = new StringBuilder("Wisps of the Grove: wisps");
        for (int c = 0; c < 5; c++) b.append(' ').append(COLOURS[c]).append('@').append(wisps[c] == null ? "-" : wisps[c].getX() + "," + wisps[c].getY());
        return b.toString();
    }
}

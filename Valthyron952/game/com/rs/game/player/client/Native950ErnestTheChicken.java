package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.packet.impl.ObjectHandler;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Ernest the Chicken (round 6): RS3 wiki <a href="https://runescape.wiki/w/Ernest_the_Chicken">Ernest the
 * Chicken</a>, its Quick guide and <a href="https://runescape.wiki/w/Transcript:Ernest_the_Chicken">Transcript:Ernest
 * the Chicken</a>, plus Transcript:Veronica and Transcript:Professor Oddenstein, all read 22 Sep 2026.
 *
 * <p><b>Stages are the cache's own.</b> Definition 15 (catalogue key 5) declares varp 2183 {started 1,
 * completed 3}; multi-NPC 3290 draws the chicken (288) at 0-2 and nothing at 3, 3289 draws human Ernest at 3.
 * 1 = Veronica's request accepted, 2 = Oddenstein explained the missing parts (Veronica's lines change from
 * "No, not yet." to "Yes, he's a chicken."), 3 = the professor has the parts and Ernest is human.
 *
 * <p><b>Flags</b>: {@link #POISONED} (stages 1-2: the fountain's piranhas are dead) and {@link #REWARDED}
 * (stage 3: Ernest's 3,000 coins, 10 eggs and 300 feathers were handed over; without it they wait with the
 * professor for a backpack with room - a local rule, the transcript has no full-backpack branch).
 *
 * <p><b>The oil-can puzzle.</b> Levers A-F are varbits 9724-9729 (varp 2184 bits 1-6; value 1 = up), doors
 * 1-9 are varbits 9730-9738 (varp 2186 bits 0-8; value 1 gives the door its "Open" form). The wiki's own map
 * (File:IQ-Testing Room.png) and cheat sheet fix which door is which. The wiki publishes the solution, not
 * the rule, so each door opens exactly when the levers that are constant across every crossing of it in
 * the published solution hold those values (door 2 is never crossed and never opens). The levers reset when
 * the player leaves the basement ("Players can reset the puzzle by leaving the basement").
 */
public final class Native950ErnestTheChicken {
    public static final int QUEST_KEY = 5, QUEST_DEFINITION = 15, QUEST_VARP = 2183, LEVER_VARP = 2184, DOOR_VARP = 2186;
    public static final int STARTED = 1, BRIEFED = 2, COMPLETE = 3;
    static final int POISONED = 1, REWARDED = 2;
    public static final int VERONICA = 285, ODDENSTEIN = 286, ERNEST = 287, CHICKEN = 288, HUMAN_MULTI = 3289, CHICKEN_MULTI = 3290;
    public static final int GAUGE = 271, FISH_FOOD = 272, POISON = 273, POISONED_FOOD = 274, KEY = 275, TUBE = 276, OIL_CAN = 277,
            SPADE = 952, COINS = 995, EGG = 1944, FEATHER = 314;
    public static final int FOUNTAIN = 153, COMPOST = 152, KEY_DOOR = 131, SCONCE = 47404, EXIT_LEVER = 160;
    static final WorldTile VERONICA_TILE = new WorldTile(3110, 3330, 0), ODDENSTEIN_TILE = new WorldTile(3110, 3367, 2), CHICKEN_TILE = new WorldTile(3109, 3366, 2),
            OIL_TILE = new WorldTile(3091, 9755, 0);
    /** {multiloc, x, y, varbit, form at 0 (down), form at 1 (up)} for levers A..F. */
    static final int[][] LEVERS = {{146, 3108, 9745, 9724, 47366, 47365}, {147, 3118, 9752, 9725, 47368, 47367}, {148, 3112, 9760, 9726, 47370, 47369},
            {149, 3108, 9767, 9727, 47372, 47371}, {150, 3097, 9767, 9728, 47374, 47373}, {151, 3096, 9765, 9729, 47376, 47375}};
    /** {door number, multiloc, x, y, varbit, locked form, open form, sideA x, sideA y, sideB x, sideB y, lever care mask, lever values}. */
    static final int[][] DOORS = {
            {1, 144, 3108, 9758, 9737, 47398, 47399, 3108, 9759, 3108, 9757, 55, 3},
            {2, 2373, 3105, 9760, 9732, 47383, 47384, 3104, 9760, 3106, 9760, 0, -1},
            {3, 145, 3102, 9758, 9738, 47401, 47402, 3102, 9759, 3102, 9757, 27, 8},
            {4, 140, 3100, 9760, 9733, 47386, 47387, 3099, 9760, 3101, 9760, 63, 8},
            {5, 143, 3097, 9763, 9736, 47395, 47396, 3097, 9764, 3097, 9762, 63, 8},
            {6, 138, 3100, 9765, 9731, 47380, 47381, 3099, 9765, 3101, 9765, 43, 40},
            {7, 137, 3105, 9765, 9730, 47377, 47378, 3104, 9765, 3106, 9765, 59, 56},
            {8, 2374, 3102, 9763, 9735, 47392, 47393, 3102, 9764, 3102, 9762, 63, 44},
            {9, 141, 3100, 9755, 9734, 47389, 47390, 3099, 9755, 3101, 9755, 63, 44}};
    private static final String LEVER_STATE = "native950.ernest.levers", OIL_KEY = "native950.ernest.oil", COMPLETION_OWED = "native950.ernest.completionOwed";
    private static Object verifiedStore;
    private Native950ErnestTheChicken() { }

    // ---- state -------------------------------------------------------------------------------------
    public static int stage(Player p) { return Native950QuestProgress.stage(p, QUEST_KEY); }
    static int rawFlags(Player p) { return Native950QuestProgress.flags(p, QUEST_KEY); }
    static boolean legal(int s, int f) {
        switch (s) {
            case 0: return f == 0;
            case STARTED: case BRIEFED: return f == 0 || f == POISONED;
            case COMPLETE: return f == 0 || f == REWARDED;
            default: return false;
        }
    }
    static boolean valid(Player p) { int s = stage(p), f = rawFlags(p); if (legal(s, f)) return true; Native950QuestStates.warnOnce(p, QUEST_KEY, s, f); return false; }
    static int status(int s, int f) { return legal(s, f) ? s >= COMPLETE ? 2 : s > 0 ? 1 : 0 : Native950QuestStates.unsupportedStatus(s); }
    public static int status(Player p) { int s = stage(p), f = rawFlags(p); if (!legal(s, f)) Native950QuestStates.warnOnce(p, QUEST_KEY, s, f); return status(s, f); }
    static int publishedStage(int s, int f) { return legal(s, f) ? s : Native950QuestStates.unsupportedPublished(s, STARTED); }
    static boolean searching(Player p) { return valid(p) && (stage(p) == STARTED || stage(p) == BRIEFED); }
    static boolean poisoned(Player p) { return searching(p) && (rawFlags(p) & POISONED) != 0; }
    static boolean rewarded(Player p) { return valid(p) && stage(p) == COMPLETE && rawFlags(p) == REWARDED; }

    /**
     * QUESTS100 foundation: Ernest the Chicken is a {@link Native950QuestModule}. {@link Native950QuestHooks}
     * dispatches it from the module index (npcIds/objectIds/itemIds); the quest logic below is unchanged.
     */
    static Native950QuestModule registryEntry() {
        return new Native950QuestModule() {
            public int key() { return QUEST_KEY; }
            public int status(Player p) { return Native950ErnestTheChicken.status(p); }
            public boolean start(Player p) { return Native950ErnestTheChicken.start(p); }
            public List<String> journal(Player p) { return Native950ErnestTheChicken.journal(p); }
            public void publish(Player p) { Native950ErnestTheChicken.publish(p); }
            public String rewards(Player p) {
                return "3,000 coins<br>10 eggs<br>300 feathers" + (rewarded(p) ? "" : "<br>Collect your reward from Professor Oddenstein after making room.");
            }
            public void verifyCacheBindings() { Native950ErnestTheChicken.verifyCacheBindings(); }
            public int[] npcIds() { return new int[]{VERONICA, ODDENSTEIN, CHICKEN}; }
            public int[] objectIds() {
                int[] ids = new int[5 + LEVERS.length + DOORS.length]; int at = 0;
                for (int id : new int[]{FOUNTAIN, COMPOST, KEY_DOOR, SCONCE, EXIT_LEVER}) ids[at++] = id;
                for (int[] l : LEVERS) ids[at++] = l[0];
                for (int[] d : DOORS) ids[at++] = d[1];
                return ids;
            }
            public int[] itemIds() { return new int[]{POISON, FISH_FOOD}; }
            public boolean handlesNpc(Player p, NPC n, int option) { return Native950ErnestTheChicken.handlesNpc(n, option); }
            public void interactNpc(Player p, NPC n, int option) { Native950ErnestTheChicken.interactNpc(p, n, option); }
            public boolean visible(Player viewer, NPC n) { return Native950ErnestTheChicken.visible(viewer, n); }
            public boolean acceptsObject(Player p, WorldObject o, int option) { return Native950ErnestTheChicken.accepts(p, o, option); }
            public void useObject(Player p, WorldObject o, int option) { Native950ErnestTheChicken.useObject(p, o, option); }
            public WorldTile approach(Player p, WorldObject o, int option) { return Native950ErnestTheChicken.approach(p, o, option); }
            public boolean matches(WorldObject o, int clickedId, Player p) { return Native950ErnestTheChicken.matches(o, clickedId, p); }
            public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return Native950ErnestTheChicken.acceptsItem(o, itemId); }
            public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { Native950ErnestTheChicken.useItem(p, o, slot, itemId); }
            public boolean handlesPair(Player p, int a, int b) { return Native950ErnestTheChicken.handlesPair(a, b); }
            public boolean combine(Player p, int slotA, int idA, int slotB, int idB) { return Native950ErnestTheChicken.combine(p, slotA, idA, slotB, idB); }
            public boolean isAuthoredRow(int npcId, int x, int y, int plane) { return Native950ErnestTheChicken.isAuthoredRow(npcId, x, y, plane); }
            public int populateRegion(int region) { return Native950ErnestTheChicken.populateRegion(region); }
            /** The levers reset for anyone who has left the basement; an interrupted completion is paid. */
            public void playerTick(Player p) { Native950ErnestTheChicken.worldTick(p); }
            public void onLogin(Player p) { Native950ErnestTheChicken.onLoginGuide(p); }
            public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, QUEST_KEY); }
            public void refreshHelper(Player p) { Native950ErnestTheChicken.refreshGuide(p); }
            public int[] completedState() { return new int[]{COMPLETE, REWARDED}; }
            public WorldTile devTile() { return new WorldTile(VERONICA_TILE.getX(), VERONICA_TILE.getY() - 1, 0); }
        };
    }
    static boolean ready(Player p) { return Native950QuestExchange.ready(p); }
    private static boolean start(Player p) {
        if (!ready(p) || stage(p) != 0 || !valid(p) || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(QUEST_KEY))) return false;
        verifyCacheBindings(); set(p, STARTED, 0); return true;
    }
    static void set(Player p, int s, int f) { Native950QuestProgress.set(p, QUEST_KEY, s, f); publish(p); refreshGuide(p); }
    static void onLoginGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s > 0 && s < COMPLETE) refreshGuide(p);
    }
    public static void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, QUEST_KEY, Native950ErnestTheChicken::guideTarget);
    }
    static Native950QuestGuide.Target guideTarget(Player p) {
        switch (stage(p)) {
            case 0:
                return Native950QuestGuide.Target.npc(VERONICA_TILE, "Talk to Veronica outside Draynor Manor.", VERONICA);
            case STARTED:
                return Native950QuestGuide.Target.npc(ODDENSTEIN_TILE, "Find Ernest and speak to Professor Oddenstein upstairs.", ODDENSTEIN);
            case BRIEFED:
                boolean gauge = Native950QuestExchange.ordinaryHeld(p, GAUGE, 1), tube = Native950QuestExchange.ordinaryHeld(p, TUBE, 1),
                        can = Native950QuestExchange.ordinaryHeld(p, OIL_CAN, 1);
                if (gauge && tube && can)
                    return Native950QuestGuide.Target.npc(ODDENSTEIN_TILE, "Give Oddenstein the gauge, tube and oil can.", ODDENSTEIN);
                if (!gauge) {
                    if (poisoned(p))
                        return Native950QuestGuide.Target.object(new WorldTile(3087, 3334, 0), FOUNTAIN, "Search the fountain for the pressure gauge.");
                    if (!Native950QuestExchange.owns(p, POISONED_FOOD))
                        return Native950QuestGuide.Target.object(new WorldTile(3087, 3334, 0), FOUNTAIN,
                                "Poison the fountain piranhas (fish food and poison), then take the gauge.");
                }
                if (!tube)
                    return Native950QuestGuide.Target.object(new WorldTile(3107, 3368, 0), KEY_DOOR,
                            "Find the rubber tube behind the locked door (key in the compost heap).");
                return Native950QuestGuide.Target.tile(OIL_TILE, "Solve the basement lever puzzle and take the oil can.");
            default:
                if (!rewarded(p))
                    return Native950QuestGuide.Target.npc(ODDENSTEIN_TILE, "Collect Ernest's reward from Professor Oddenstein.", ODDENSTEIN);
                return null;
        }
    }
    public static void publish(Player p) {
        if (p == null || p.getVarsManager() == null || Cache.STORE == null) return;
        int value = publishedStage(stage(p), rawFlags(p));
        p.getVarsManager().setVar(QUEST_VARP, value);
        publishPuzzle(p);
        if (p.isNative950() && p.getRealChannel() != null && p.getRealChannel().isActive()) p.getRealChannel().write(Native950Packets.varp(QUEST_VARP, value));
    }

    // ---- the lever puzzle --------------------------------------------------------------------------
    static int levers(Player p) { Object v = p.getTemporaryAttributtes().get(LEVER_STATE); return v instanceof Integer ? (Integer) v : 0; }
    static boolean open(int levers, int[] door) { return door[11] != 0 && (levers & door[11]) == door[12]; }
    static int doorMask(int levers) {
        int mask = 0;
        for (int[] d : DOORS) if (open(levers, d)) mask |= 1 << VarBitDefinitions.getClientVarpBitDefinitions(d[4]).startBit;
        return mask;
    }
    /** Varps 2184 (levers, bits 1-6) and 2186 (doors, bits 0-8) exactly as the varbits lay them out. */
    static void publishPuzzle(Player p) {
        int levers = levers(p), leverVarp = levers << 1, doorVarp = doorMask(levers);
        p.getVarsManager().setVar(LEVER_VARP, leverVarp); p.getVarsManager().setVar(DOOR_VARP, doorVarp);
        if (p.isNative950() && p.getRealChannel() != null && p.getRealChannel().isActive()) {
            p.getRealChannel().write(Native950Packets.varp(LEVER_VARP, leverVarp));
            p.getRealChannel().write(Native950Packets.varp(DOOR_VARP, doorVarp));
        }
    }
    static boolean inBasement(WorldTile t) { return t.getPlane() == 0 && t.getX() >= 3088 && t.getX() <= 3120 && t.getY() >= 9744 && t.getY() <= 9770; }
    /** Called every world tick for every native player: leaving the basement resets the levers. */
    static void worldTick(Player p) {
        if (p == null) return;
        finishOwedCompletion(p);
        if (levers(p) == 0 || inBasement(p)) return;
        p.getTemporaryAttributtes().remove(LEVER_STATE); publishPuzzle(p);
    }
    static int[] lever(WorldObject o) {
        if (o == null || o.getPlane() != 0) return null;
        for (int[] l : LEVERS) if (o.getId() == l[0] && o.getX() == l[1] && o.getY() == l[2]) return l;
        return null;
    }
    static int[] door(WorldObject o) {
        if (o == null || o.getPlane() != 0) return null;
        for (int[] d : DOORS) if (o.getId() == d[1] && o.getX() == d[2] && o.getY() == d[3]) return d;
        return null;
    }
    static int leverIndex(int[] l) { for (int i = 0; i < LEVERS.length; i++) if (LEVERS[i] == l) return i; return -1; }

    // ---- objects -----------------------------------------------------------------------------------
    static boolean fountain(WorldObject o) { return o != null && o.getId() == FOUNTAIN && o.getX() == 3087 && o.getY() == 3334 && o.getPlane() == 0; }
    static boolean compost(WorldObject o) { return o != null && o.getId() == COMPOST && o.getX() == 3085 && o.getY() == 3360 && o.getPlane() == 0; }
    static boolean keyDoor(WorldObject o) { return o != null && o.getId() == KEY_DOOR && o.getX() == 3107 && o.getY() == 3368 && o.getPlane() == 0 && o.getType() == 0; }
    static boolean sconce(WorldObject o) { return o != null && o.getId() == SCONCE && o.getX() == 3097 && o.getY() == 3360 && o.getPlane() == 0; }
    static boolean exitLever(WorldObject o) { return o != null && o.getId() == EXIT_LEVER && o.getX() == 3096 && o.getY() == 3357 && o.getPlane() == 0; }
    public static boolean accepts(Player p, WorldObject o, int option) {
        if (option != 1 || o == null) return false;
        if (fountain(o) || compost(o) || keyDoor(o) || sconce(o) || exitLever(o) || lever(o) != null) return true;
        int[] d = door(o);
        return d != null && open(levers(p), d);
    }
    /** Multilocs arrive as the form this player's client draws: the lever's up/down form, the door's open form. */
    public static boolean matches(WorldObject o, int clickedId, Player p) {
        int[] l = lever(o);
        if (l != null) return clickedId == ((levers(p) >> leverIndex(l) & 1) == 0 ? l[4] : l[5]);
        int[] d = door(o);
        return d != null && clickedId == (open(levers(p), d) ? d[6] : d[5]);
    }
    private static boolean beside(Player p, WorldObject o) {
        return ready(p) && o != null && World.getRegion(o.getRegionId()).getObjectWithType(o.getPlane(), o.getXInRegion(), o.getYInRegion(), o.getType()) == o && reach(p, o);
    }
    /** A wall decoration (sconce, lever) is used from the tile whose wall carries it; anything else from beside it. */
    static boolean reach(Player p, WorldObject o) {
        if (o.getType() >= 4 && o.getType() <= 8)
            return p.getPlane() == o.getPlane() && p.getX() == o.getX() && p.getY() == o.getY() && !p.hasWalkSteps()
                    && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new com.rs.game.route.strategy.ObjectStrategy(o), false) == 0;
        return Native950Mining.inReach(p, o);
    }
    public static void useObject(Player p, WorldObject o, int option) {
        if (!accepts(p, o, option)) return;
        verifyCacheBindings();
        if (lever(o) != null) { if (reach(p, o) && ready(p)) pull(p, lever(o)); return; }
        if (door(o) != null) { passDoor(p, o, door(o)); return; }
        if (!beside(p, o)) return;
        if (fountain(o)) { searchFountain(p, o); return; }
        if (compost(o)) { searchCompost(p); return; }
        if (keyDoor(o)) { openKeyDoor(p, o); return; }
        if (sconce(o)) { if (p.getX() >= 3097) p.useStairs(-1, new WorldTile(3096, 3360, 0), 0, 1); return; }
        if (exitLever(o)) { if (p.getX() <= 3096) { p.sendMessage("The lever opens a secret door."); p.useStairs(-1, new WorldTile(3097, 3357, 0), 0, 1); } }
    }
    /**
     * Where the router must walk the player before an option runs. A wall decoration is used from its own
     * tile. A puzzle door stands in the wall line with a wall on one of its faces, so the object route cannot
     * reach it from that side; the player walks to whichever side tile they can reach instead.
     */
    public static WorldTile approach(Player p, WorldObject o, int option) {
        if (o == null || option != 1) return null;
        if ((sconce(o) || exitLever(o) || lever(o) != null) && o.getType() >= 4 && o.getType() <= 8) return new WorldTile(o.getX(), o.getY(), o.getPlane());
        int[] d = door(o);
        if (d == null || !open(levers(p), d)) return null;
        WorldTile best = null; int bestSteps = Integer.MAX_VALUE;
        for (WorldTile side : new WorldTile[]{new WorldTile(d[7], d[8], 0), new WorldTile(d[9], d[10], 0)}) {
            if (p.matches(side)) return side;
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new com.rs.game.route.strategy.FixedTileStrategy(side.getX(), side.getY()), false);
            if (steps >= 0 && !RouteFinder.lastIsAlternative() && steps < bestSteps) { best = side; bestSteps = steps; }
        }
        return best;
    }
    private static void pull(Player p, int[] l) {
        int bit = 1 << leverIndex(l), now = levers(p) ^ bit;
        p.getTemporaryAttributtes().put(LEVER_STATE, now);
        publishPuzzle(p);
        p.sendMessage("You pull lever " + (char) ('A' + leverIndex(l)) + ((now & bit) != 0 ? " up." : " down."));
        p.sendMessage("You hear a clunk.");
    }
    /** An open door is walked through: from the side the player stands on to the other. */
    private static void passDoor(Player p, WorldObject o, int[] d) {
        if (!ready(p) || !open(levers(p), d)) return;
        WorldTile a = new WorldTile(d[7], d[8], 0), b = new WorldTile(d[9], d[10], 0), to = p.matches(a) ? b : p.matches(b) ? a : null;
        if (to == null) return;
        p.useStairs(-1, to, 0, 1);
        if (d[0] == 9 && to == a) spawnOilCan(p);
    }
    /** The oil can lies at the far end of the corridor behind door 9 (the wiki map); the player's own copy, never public. */
    private static void spawnOilCan(Player p) {
        if (!searching(p) || Native950QuestExchange.owns(p, OIL_CAN)) return;
        Object prior = p.getTemporaryAttributtes().get(OIL_KEY);
        if (prior instanceof FloorItem && World.getRegion(OIL_TILE.getRegionId()).getGroundItemsSafe().contains(prior)) return;
        FloorItem can = World.addGroundItem(new Item(OIL_CAN), OIL_TILE, p, true, Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
        if (can != null) { can.setPublicTransferAllowed(false); p.getTemporaryAttributtes().put(OIL_KEY, can); }
    }
    private static void searchFountain(Player p, WorldObject o) {
        if (poisoned(p)) {
            boolean give = !Native950QuestExchange.owns(p, GAUGE);
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("There seems to be a pressure gauge in here..."), me("...and a lot of dead fish."),
                    act(() -> {
                        if (!give) return null;
                        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(GAUGE)}, () -> stage(p) << 8 | rawFlags(p), () -> poisoned(p) && beside(p, o), () -> { }))
                            p.sendMessage("You retrieve the pressure gauge from the fountain.");
                        else p.sendMessage("You need a free backpack space for the pressure gauge.");
                        return null;
                    })), () -> beside(p, o)));
            return;
        }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("There seems to be a pressure gauge in here..."),
                act(() -> { bite(p); return null; }),
                me("...and a lot of piranhas! <br>I can't get the gauge out.")), () -> beside(p, o)));
    }
    /** "Attempting to search it would fail and the player will take 10 damage from the piranhas" - 10 LP, one engine unit; never lethal. */
    private static void bite(Player p) {
        p.sendMessage("Something in the water bites you.");
        p.setNextForceTalk(new ForceTalk("Ow!"));
        int damage = Math.min(1, Math.max(0, p.getHitpoints() - 1));
        if (damage > 0) { p.setHitpoints(p.getHitpoints() - damage); p.getNextHits().add(new Hit(p, damage, Hit.HitLook.REGULAR_DAMAGE, 0)); p.addHitBars(); p.refreshHitPoints(); }
    }
    private static void searchCompost(Player p) {
        if (!Native950Toolbelt.has(p, SPADE) && !p.getInventory().containsItem(SPADE, 1)) { p.sendMessage("You need a spade to dig through the compost."); return; }
        p.sendMessage("You dig through the compost...");
        if (!searching(p) || Native950QuestExchange.owns(p, KEY)) { p.sendMessage("...and find nothing of interest."); return; }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(KEY)}, () -> stage(p) << 8 | rawFlags(p), () -> searching(p) && !Native950QuestExchange.owns(p, KEY), () -> { }))
            p.sendMessage("...and find a small key.");
        else p.sendMessage("You need a free backpack space for the key.");
    }
    /** The door to the tube room: locked from the corridor without the grimy key; never a trap from inside. */
    private static void openKeyDoor(Player p, WorldObject o) {
        boolean inside = p.getY() <= 3368;
        if (!inside && !p.getInventory().containsItem(KEY, 1)) { p.sendMessage("The door is locked."); return; }
        ObjectHandler.handleDoor(p, o, 60000L);
    }

    public static boolean acceptsItem(WorldObject o, int itemId) { return fountain(o); }
    public static void useItem(Player p, WorldObject o, int slot, int id) {
        if (!fountain(o) || !beside(p, o) || slot < 0 || slot >= 28) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        verifyCacheBindings();
        if (poisoned(p)) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("I don't think I want to use that water any more.")), () -> beside(p, o))); return; }
        if (id == POISONED_FOOD && searching(p)) {
            if (Native950QuestExchange.exchangeSlot(p, slot, POISONED_FOOD, new Item[0], () -> stage(p) << 8 | rawFlags(p), () -> searching(p) && !poisoned(p) && beside(p, o),
                    () -> set(p, stage(p), POISONED))) {
                p.sendMessage("You pour the poisoned fish food into the fountain."); p.sendMessage("The piranhas start eating the food...");
                p.sendMessage("...then die and float to the surface.");
            }
            return;
        }
        if (id == FISH_FOOD) {
            if (Native950QuestExchange.exchangeSlot(p, slot, FISH_FOOD, new Item[0], () -> stage(p) << 8 | rawFlags(p), () -> !poisoned(p) && beside(p, o), () -> { })) {
                p.sendMessage("You pour the fish food into the fountain."); p.sendMessage("The piranhas start eating the food...");
                p.sendMessage("Now they seem hungrier than ever!");
            }
            return;
        }
        p.sendMessage("Nothing interesting happens.");
    }

    /** Poison on fish food, either way round (wiki "Poisoned fish food": no stage requirement). */
    public static boolean handlesPair(int a, int b) { return a == POISON && b == FISH_FOOD || a == FISH_FOOD && b == POISON; }
    public static boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(idA, idB)) return false;
        Item a = p.getInventory().getItem(slotA), b = p.getInventory().getItem(slotB);
        if (a == null || b == null || a.getId() != idA || b.getId() != idB || !Native950QuestExchange.ordinary(a) || !Native950QuestExchange.ordinary(b)) return false;
        verifyCacheBindings();
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(POISON), new Item(FISH_FOOD)}, new Item[]{new Item(POISONED_FOOD)}, () -> 0,
                () -> p.getInventory().getItem(slotA) == a && p.getInventory().getItem(slotB) == b, () -> { })) return false;
        p.sendMessage("You poison the fish food.");
        return true;
    }

    // ---- NPCs --------------------------------------------------------------------------------------
    static boolean veronica(NPC n) { return n != null && n.isNative950() && n.getId() == VERONICA && n.getPlane() == 0 && n.getX() >= 3100 && n.getX() <= 3120 && n.getY() >= 3320 && n.getY() <= 3340; }
    static boolean oddenstein(NPC n) { return n != null && n.isNative950() && n.getId() == ODDENSTEIN && n.getPlane() == 2 && n.getX() >= 3104 && n.getX() <= 3116 && n.getY() >= 3360 && n.getY() <= 3372; }
    static boolean chicken(NPC n) { return n != null && n.isNative950() && n.getId() == CHICKEN && n.getPlane() == 2 && n.getX() >= 3104 && n.getX() <= 3116 && n.getY() >= 3360 && n.getY() <= 3372; }
    /** Multi-NPC 3290: the chicken is drawn at varp 2183 = 0..2 only. */
    static boolean visible(Player viewer, NPC n) { return viewer == null || !chicken(n) || publishedStage(stage(viewer), rawFlags(viewer)) < COMPLETE; }
    public static boolean handlesNpc(NPC n, int option) { return (veronica(n) || oddenstein(n)) && option == 1 && "Talk to".equals(n.getNative950MenuOption(option)); }
    static boolean near(Player p, NPC n) {
        return ready(p) && (veronica(n) || oddenstein(n)) && World.containsNPC(n) && !n.hasFinished() && !n.isDead() && !n.isCantInteract()
                && p.getPlane() == n.getPlane() && p.withinDistance(n, 2)
                && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new EntityStrategy(n), false) == 0 && !RouteFinder.lastIsAlternative();
    }
    static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        return npcId == VERONICA && VERONICA_TILE.matches(new WorldTile(x, y, plane)) || npcId == ODDENSTEIN && ODDENSTEIN_TILE.matches(new WorldTile(x, y, plane))
                || npcId == CHICKEN && CHICKEN_TILE.matches(new WorldTile(x, y, plane));
    }
    public static int populateRegion(int region) {
        int count = 0;
        for (Object[] row : new Object[][]{{VERONICA, VERONICA_TILE}, {ODDENSTEIN, ODDENSTEIN_TILE}, {CHICKEN, CHICKEN_TILE}}) {
            int id = (Integer) row[0]; WorldTile tile = (WorldTile) row[1];
            if (region != tile.getRegionId()) continue;
            verifyCacheBindings();
            boolean exists = false;
            for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getPlane() == tile.getPlane() && n.withinDistance(tile, 8)) { exists = true; break; }
            if (exists) continue;
            if (!World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY(), 1)) throw new IllegalStateException("Ernest the Chicken NPC tile blocked: " + tile);
            NPC npc = NPC.createNative950Diagnostic(id, tile);
            if (Native950AuthoredSources.placeAuthored(npc, null, 0, "ernestTheChicken")) count++;
        }
        return count;
    }
    public static void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(n, option) || !near(p, n)) return;
        verifyCacheBindings(); Native950FaceLock.lock(p, n);
        BooleanSupplier guard = () -> near(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> veronica(n) ? veronicaScript(p, n) : oddensteinScript(p, n), guard));
    }

    private static List<Step> veronicaScript(Player p, NPC n) {
        final int v = n.getId();
        if (!valid(p)) return steps(say(v, "Your saved quest progress is not supported. It has been kept unchanged."));
        switch (stage(p)) {
            case 0: return steps(
                    say(v, "Can you please help me? I'm in a terrible spot of trouble. My fianc\u00e9, Ernest, and I came upon this house."),
                    say(v, "Seeing as we were a little lost, Ernest decided to go in and ask for directions."),
                    say(v, "That was an hour ago...and that house looks spooky. Can you go and see if you can find him for me?"),
                    // APPROXIMATED: retail opens the Quest Overview for Accept Quest / Not Right Now (1500:410 stays disarmed, as for every quest here).
                    menu("Ernest the Chicken", labels("Accept Quest", "Not Right Now"),
                            steps(act(() -> Native950QuestRegistry.start(p, QUEST_KEY) ? null : steps(END)),
                                    say(v, "Thank you, thank you. I'm very grateful. I think I spotted some lights flashing in one of the top floor windows, so you may want to head up there first.")),
                            steps(say(v, "Oh."), say(v, "I'm so worried. I hope someone will help me soon."))));
            case STARTED: return steps(say(v, "Have you found my sweetheart yet?"), me("No, not yet."));
            case BRIEFED: return steps(say(v, "Have you found my sweetheart yet?"), me("Yes, he's a chicken."),
                    say(v, "I know he's not exactly brave, but I think you're being a bit harsh."),
                    me("No, no, he's been turned into an actual chicken by a mad scientist."), say(v, "Eeeeeek!"),
                    say(v, "My poor darling! Why must these things happen to us?"), me("I'm doing my best to turn him back."),
                    say(v, "Well, be quick. I'm sure being a chicken can't be good for him."));
            default: return steps(say(v, "Thank you for rescuing Ernest."), me("Where is he now?"),
                    say(v, "Oh, he went off to talk to some green, warty guy. I'm sure he'll be back soon."));
        }
    }

    private static List<Step> oddensteinScript(Player p, NPC n) {
        final int o = n.getId();
        if (!valid(p)) return steps(say(o, "Your saved quest progress is not supported. It has been kept unchanged."));
        List<Step> machine = steps(me("What does this machine do?"),
                say(o, "Nothing at the moment...it's broken. It's meant to be a transmutation machine. It has also spent time as a time travel machine, a dramatic lighting generator, and a thing for generating monsters."));
        List<Step> house = steps(me("Is this your house?"), say(o, "No, I'm just one of the tenants. It belongs to the count who lives in the basement."));
        switch (stage(p)) {
            case 0: return steps(say(o, "Be careful in here, there's lots of dangerous equipment."),
                    menu("Choose an option:", labels("What does this machine do?", "Is this your house?"), machine, house));
            case STARTED: {
                List<Step> change = steps(say(o, "Umm... It's not so easy..."),
                        say(o, "My machine is broken, and this house has long been pestered by poltergeists. They seem to reap joy from hiding my belongings and, in this case, the vital parts to my machine."),
                        me("Well, I can look for them."),
                        say(o, "That would be a huge help. They'll be somewhere in the manor house or its grounds outside."),
                        act(() -> { if (valid(p) && stage(p) == STARTED) set(p, BRIEFED, rawFlags(p)); return null; }),
                        say(o, "I'm missing the pressure gauge and a rubber tube. They've also taken my oil can, which I'm going to need to get this thing started again."),
                        me("Any clues?"),
                        say(o, "Well, I wouldn't be surprised if you found something in my IQ-testing room under the manor where I test my...creations."),
                        act(() -> Native950QuestRegistry.status(p, Native950VampyreSlayer.QUEST_KEY) == 2 ? null
                                : steps(say(o, "Oh, and if I were you, I'd stay away from the coffin in the basement. Even the poltergeists daren't go near it."))));
                List<Step> veronica = join(steps(me("I'm glad Veronica didn't actually get engaged to a chicken."), say(o, "Who's Veronica?"),
                        me("Ernest's fianc\u00e9e. She probably doesn't want to marry a chicken."),
                        say(o, "Oh, I dunno. She could have free eggs for breakfast every morning."),
                        me("I think you'd better change him back.")), change);
                List<Step> ernest = steps(me("I'm looking for a guy called Ernest."),
                        say(o, "Ah, Ernest - top notch bloke - he's helping me with my experiments."), me("So you know where he is?"),
                        say(o, "He's that chicken over there."), me("Ernest is a chicken? Are you sure?"),
                        say(o, "Oh, he isn't normally a chicken, or, at least, he wasn't until he helped me test my pouletmorph machine."),
                        say(o, "It was originally going to be called a transmutation machine, but after testing it, pouletmorph seems more appropriate."),
                        menu("Select an Option", labels("I'm glad Veronica didn't actually get engaged to a chicken.", "Change him back this instant!"),
                                veronica, join(steps(me("Change him back this instant!")), change)));
                return steps(say(o, "Be careful in here, there's lots of dangerous equipment."),
                        menu("Select an Option", labels("I'm looking for a guy called Ernest.", "What does this machine do?", "Is this your house?"), ernest, machine, house));
            }
            case BRIEFED: return steps(say(o, "Have you found anything yet?"), act(() -> partsReply(p, n)));
            default: {
                List<Step> portal = steps(me("What does the portal machine do?"),
                        say(o, "Ah, an interesting question! It creates a rift in the very fabric of space, opening a portal to some hitherto undiscovered plane that exists parallel to our own."),
                        me("Huh?"), say(o, "It's a teleportation machine."));
                List<Step> after = steps(menu("Choose an option:", labels("What does the portal machine do?", "Is this your house?"), portal, house));
                if (rewarded(p)) return after;
                // Local: the transcript has no full-backpack branch; Ernest's gift waits with the professor.
                return steps(act(() -> claimRewards(p, n) ? steps(box("Ernest's reward: 3,000 coins, 10 eggs and 300 feathers."))
                        : steps(say(o, "Ernest left his reward with me: 3,000 coins, 10 eggs and 300 feathers. Make some room in your backpack and I'll hand it over."))));
            }
        }
    }

    /** The professor's reply by what the player carries (Transcript: "Finishing up"). */
    private static List<Step> partsReply(Player p, NPC n) {
        final int o = n.getId();
        boolean tube = Native950QuestExchange.ordinaryHeld(p, TUBE, 1), gauge = Native950QuestExchange.ordinaryHeld(p, GAUGE, 1), can = Native950QuestExchange.ordinaryHeld(p, OIL_CAN, 1);
        int count = (tube ? 1 : 0) + (gauge ? 1 : 0) + (can ? 1 : 0);
        if (count == 0) return steps(me("I'm afraid I don't have any of them yet."),
                say(o, "I need a rubber tube, a pressure gauge and a can of oil. Then your friend can stop being a chicken."));
        if (count == 1) return steps(me("I've only got the " + (tube ? "rubber tube" : gauge ? "pressure gauge" : "oil can") + " so far."),
                say(o, "It's a good start, but I'll need my " + (tube ? "pressure gauge and oil can" : gauge ? "oil can and rubber tube" : "pressure gauge and rubber tube") + " too."),
                me("Okay, I'll go look for them."));
        if (count == 2) return steps(me("I've got the " + (!can ? "rubber tube and the pressure gauge" : !tube ? "pressure gauge and the oil can" : "rubber tube and the oil can") + "."),
                say(o, "That's good, but I still need my " + (!can ? "oil can" : !tube ? "rubber tube" : "pressure gauge") + "."),
                me("Okay, I'll go look for it."));
        return steps(say(o, "Give 'em here then."), act(() -> {
            if (!handOver(p, n)) return steps(END);
            // The parts are gone and the stage is committed: if the narration below is cut short (a walk click cancels the
            // conversation), worldTick still pays Ernest's reward and runs the completion pipeline once.
            p.getTemporaryAttributtes().put(COMPLETION_OWED, p.getDialogueManager().getDialogue());
            // APPROXIMATED: Ernest turning human is a cutscene; it is narrated with the transcript's own lines.
            return steps(box("You give a rubber tube, a pressure gauge<br>and a can of oil to the professor."),
                    box("Oddenstein starts up the machine.<br>The machine hums and shakes."),
                    say(ERNEST, "Thank you, " + (p.getAppearence() != null && !p.getAppearence().isMale() ? "m'lady" : "sir") + ". It was dreadfully irritating being a chicken. How can *cluck* I ever thank you?"),
                    me("A cash reward is always nice..."),
                    say(ERNEST, "Of course, of course. You may as well have these eggs and *cluck* feathers I mysteriously *bwark* found in my pockets."),
                    act(() -> {
                        p.getTemporaryAttributtes().remove(COMPLETION_OWED);
                        boolean paid = claimRewards(p, n);
                        p.getDialogueManager().finishDialogue();
                        if (paid) p.sendMessage("Ernest hands you 3,000 coins, 10 eggs and 300 feathers.");
                        Native950QuestRegistry.complete(p, QUEST_KEY);
                        return null;
                    }));
        }));
    }
    /** The hand-over's narration ended early (the conversation that committed it is no longer open): pay and complete now. */
    static void finishOwedCompletion(Player p) {
        Object owner = p.getTemporaryAttributtes().get(COMPLETION_OWED);
        if (owner == null || p.getDialogueManager().getDialogue() == owner) return;
        p.getTemporaryAttributtes().remove(COMPLETION_OWED);
        if (claimRewards(p, null)) p.sendMessage("Ernest hands you 3,000 coins, 10 eggs and 300 feathers.");
        Native950QuestRegistry.complete(p, QUEST_KEY);
    }
    /** The three parts leave the backpack together and the quest completes, or nothing happens. */
    static boolean handOver(Player p, NPC n) {
        if (!near(p, n) || !valid(p) || stage(p) != BRIEFED) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(TUBE), new Item(GAUGE), new Item(OIL_CAN)}, new Item[0], () -> stage(p) << 8 | rawFlags(p),
                () -> near(p, n) && valid(p) && stage(p) == BRIEFED, () -> set(p, COMPLETE, 0));
    }
    static Item[] rewardItems() {
        Item[] out = new Item[12];
        out[0] = new Item(COINS, 3000); out[1] = new Item(FEATHER, 300);
        for (int i = 0; i < 10; i++) out[2 + i] = new Item(EGG);
        return out;
    }
    /** Ernest's 3,000 coins, 10 eggs and 300 feathers, exactly once. */
    static boolean claimRewards(Player p, NPC n) {
        if (!ready(p) || !valid(p) || stage(p) != COMPLETE || rawFlags(p) != 0 || n != null && !near(p, n)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], rewardItems(), () -> stage(p) << 8 | rawFlags(p),
                () -> (n == null || near(p, n)) && valid(p) && stage(p) == COMPLETE && rawFlags(p) == 0, () -> set(p, COMPLETE, REWARDED));
    }

    // ---- journal -----------------------------------------------------------------------------------
    public static List<String> journal(Player p) {
        if (!valid(p)) return Arrays.asList("This saved quest state is not supported by the current quest implementation.", "It has been kept unchanged; the quest cannot be advanced, restarted or rewarded from it.");
        List<String> out = new ArrayList<>();
        switch (stage(p)) {
            case 0: return Arrays.asList("Talk to Veronica outside Draynor Manor to start Ernest the Chicken.", "Her fianc\u00e9 Ernest went into the manor an hour ago.");
            case STARTED: return Arrays.asList("Veronica saw lights flashing in one of the top floor windows of Draynor Manor.", "Find Ernest in the manor.");
            case BRIEFED:
                out.add("Professor Oddenstein turned Ernest into a chicken. His machine needs a pressure gauge, a rubber tube and an oil can.");
                out.add("The fish food and the poison are in the manor; poisoned fish food will deal with the fountain's piranhas" + ((rawFlags(p) & POISONED) != 0 ? " (done)." : "."));
                out.add("A key may be buried in the compost heap west of the manor; the rubber tube is in the locked room behind the staircase.");
                out.add("The oil can is in the professor's IQ-testing room under the manor, behind a secret wall in the westernmost room.");
                return out;
            default: return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", rewarded(p) ? "Reward: 4 Quest Points, 3,000 coins, 10 eggs and 300 feathers."
                    : "Make 12 backpack spaces and collect Ernest's 3,000 coins, 10 eggs and 300 feathers from Professor Oddenstein.");
        }
    }

    // ---- cache -------------------------------------------------------------------------------------
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        Native950QuestR6Pins.verify();
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(QUEST_KEY);
        if (q == null || q.id != QUEST_DEFINITION || !"Ernest the Chicken".equals(q.name) || q.miniquest() || q.points != 4 || q.members || q.difficulty != Native950QuestR6Pins.NOVICE
                || q.varps.size() != 1 || !q.varbits.isEmpty() || !Arrays.equals(q.varps.get(0), new int[]{QUEST_VARP, STARTED, COMPLETE})
                || !q.skills.isEmpty() || !q.prerequisites.isEmpty() || q.pointRequirement != 0 || !"3,000 coins<br>10 eggs<br>300 feathers".equals(q.text(7823)))
            throw new IllegalStateException("Ernest the Chicken identity/reward changed");
        if (!Arrays.equals(NPCDefinitions.getNPCDefinitions(CHICKEN_MULTI).transformTo, new int[]{CHICKEN, CHICKEN, CHICKEN, -1}) || NPCDefinitions.getNPCDefinitions(CHICKEN_MULTI).varId != QUEST_VARP
                || !Arrays.equals(NPCDefinitions.getNPCDefinitions(HUMAN_MULTI).transformTo, new int[]{-1, -1, -1, ERNEST, -1}) || NPCDefinitions.getNPCDefinitions(HUMAN_MULTI).varId != QUEST_VARP)
            throw new IllegalStateException("Ernest the Chicken stage-bearing multi-NPCs changed");
        for (int i = 0; i < LEVERS.length; i++) {
            int[] l = LEVERS[i]; ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(l[0]); VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(l[3]);
            if (d.configFileId != l[3] || !Arrays.equals(d.transforms, new int[]{l[4], l[5], -1}) || v.baseVar != LEVER_VARP || v.startBit != i + 1 || v.endBit != i + 1
                    || !("Lever " + (char) ('A' + i)).equals(ObjectDefinitions.getObjectDefinitions(l[4]).name) || !("Lever " + (char) ('A' + i)).equals(ObjectDefinitions.getObjectDefinitions(l[5]).name))
                throw new IllegalStateException("Draynor Manor lever changed " + (char) ('A' + i));
        }
        for (int[] d : DOORS) {
            ObjectDefinitions def = ObjectDefinitions.getObjectDefinitions(d[1]); VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(d[4]);
            if (def.configFileId != d[4] || !Arrays.equals(def.transforms, new int[]{d[5], d[6], -1}) || v.baseVar != DOOR_VARP || v.startBit != v.endBit
                    || !"Open".equals(ObjectDefinitions.getObjectDefinitions(d[6]).options[0]) || ObjectDefinitions.getObjectDefinitions(d[5]).options[0] != null)
                throw new IllegalStateException("Draynor Manor puzzle door changed " + d[0]);
        }
        String[][] objects = {{"153", "Fountain", "Search"}, {"152", "Compost heap", "Search"}, {"131", "Door", "Open"}, {"47404", "Candle sconce", "Search"}, {"160", "Lever", "Pull"}};
        for (String[] o : objects) { ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(Integer.parseInt(o[0])); if (!o[1].equals(d.name) || !o[2].equals(d.options[0])) throw new IllegalStateException("Draynor Manor object changed " + o[0]); }
        int[] npcs = {VERONICA, ODDENSTEIN, ERNEST, CHICKEN}; String[] names = {"Veronica", "Professor Oddenstein", "Ernest", "Chicken"};
        for (int i = 0; i < npcs.length; i++) if (!names[i].equals(NPCDefinitions.getNPCDefinitions(npcs[i]).name)) throw new IllegalStateException("Ernest the Chicken NPC changed " + npcs[i]);
        int[] items = {GAUGE, FISH_FOOD, POISON, POISONED_FOOD, KEY, TUBE, OIL_CAN, SPADE, COINS, EGG, FEATHER};
        String[] itemNames = {"Pressure gauge", "Fish food", "Poison", "Poisoned fish food", "Grimy key", "Rubber tube", "Oil can", "Spade", "Coins", "Egg", "Feather"};
        for (int i = 0; i < items.length; i++) if (!itemNames[i].equals(Native950CacheItems.definition(items[i]).getName()) || Native950CacheItems.definition(items[i]).noted) throw new IllegalStateException("Ernest the Chicken item changed " + items[i]);
        verifiedStore = Cache.STORE;
    }
}

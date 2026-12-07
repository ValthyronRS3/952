package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The port's played random events (BIG8 pass 2; RS3 wiki "Player-owned port/Random events", fetched 28 Sep 2026):
 *
 * <ul>
 *   <li><b>Surula's Bar: Last Orders</b> - "serve beer to 20 clients ... all in less than 10 minutes. Surula can hold
 *       only 2 beer glasses at once so she has to return to the bar to get more after serving every two customers."
 *       The bar counter is the client's own multiloc: varbit 17436 = 2 turns loc 81216 into 81218 "Bar" [Get beer]
 *       (the varbit is per player, so only the event's player sees the tap); the patrons are NPC 16523 [Serve], and a
 *       served patron becomes one of the option-less patron looks 16524..16546 ("Once a client has been served, the
 *       Serve Patron option will no longer appear").</li>
 *   <li><b>Felix: A Simple Favour</b> - "find 3 out of 5 ninjas hiding in various barrels around the dock, then locate
 *       and identify each ninja's victim" among the wandering strangers (16547 [Identify]); a found ninja is a Death
 *       Lotus assassin (16548 [Talk to]) who describes the target ("The target is wearing a hat") and answers a wrong
 *       guess with the wiki's clues ("Completely the wrong gender for a start", "No, the top is the wrong colour",
 *       "That's not my target, the top was a different style"). "There are no penalties for misidentifying the
 *       victim." Only one ninja's victim is hunted at a time.</li>
 *   <li><b>Seasinger Umi: Helping Hand</b> - "finding hidden items around the storehouse of your port. The Warehouse
 *       worker will task you with finding three items, giving you a description of the item needed. They can all be
 *       found within the 13 barrels or crates on the 2nd floor of the lodge. There is no time limit." The thirteen
 *       containers are the cache's event locs 89046..89058 [Search] (three barrels of model 93081, four single crates,
 *       three barrels of model 93080, three double-stacked "Crates"), placed along the walls of the lodgings' upper
 *       floor (wiki "Lodgings": the south-east building, 4084..4095 x 7264..7271); the worker is NPC 18881 [Talk to].
 *       "Each item is always in the same type of container" (the wiki table, {@link Native950PortEvents#REQUESTS});
 *       which container of that type holds it is drawn per event. Umi's description is shown on searching; the
 *       needed item is carried to the worker ("Deliver each item to the worker, then find the next two items").</li>
 * </ul>
 * The port square is shared, so every scene NPC is visible only to its player (the boss framework's per-viewer
 * visibility); logging out, leaving the port or running out of time loses the event (wiki: "Disconnecting or logging
 * out during a Random port event will cause you to lose the event"). APPROXIMATIONS: the player serves and searches in
 * their own body (the 950 native appearance encoder has no NPC morph for "taking control" of Surula or Felix); the
 * strangers share one model, so their clothes are read with Examine; the five barrels are ordinary port barrels spawned
 * on the dock for the event (everyone sees them; only the event's player finds ninjas); patron and barrel positions are
 * picked from the open floor around the bar and the dock. Helping Hand moves the player up to the storehouse (Umi's
 * place) and back down when it is done; which barrel model is the "closed" one (93081 is taken as closed, 93080 as
 * open) is not recorded on the wiki - LIVE check.
 */
public final class Native950PortScenes {
    private Native950PortScenes() { }

    public static final int BAR_COUNTER = 81216, BAR_TAP = 81218, PATRON = 16523, SERVED_FIRST = 16524, SERVED_LAST = 16546;
    public static final int STRANGER = 16547, ASSASSIN = 16548, BARREL = 89053;
    static final WorldTile BAR_TILE = new WorldTile(4053, 7285, 0);
    static final int PATRONS = 20, GLASSES = 2, LAST_ORDERS_TICKS = 1000, NINJAS = 3, BARRELS = 5, STRANGERS = 8;

    /** One player's scene: its NPCs and objects, the counters and the clock. */
    static final class Scene {
        final Player owner; final int kind; int ticks, glasses, served, found, victims;
        final List<NPC> npcs = new ArrayList<>(); final List<WorldObject> objects = new ArrayList<>();
        final Map<NPC, int[]> looks = new IdentityHashMap<>(); // stranger -> {female, hat, colour, style}
        final List<WorldObject> ninjaBarrels = new ArrayList<>(); NPC ninja; NPC target;
        final int[] contents = new int[CONTAINERS]; final int[] wanted = new int[HH_ITEMS]; int carrying = -1; WorldTile returnTo; NPC worker; boolean helpPending;
        Scene(Player owner, int kind) { this.owner = owner; this.kind = kind; }
    }
    private static final Object KEY = new Object();
    private static final Map<NPC, Scene> OWNED = new IdentityHashMap<>();
    static Scene scene(Player p) { Object o = p == null ? null : p.getTemporaryAttributtes().get(KEY); return o instanceof Scene ? (Scene) o : null; }
    public static boolean active(Player p) { return scene(p) != null; }

    // ------------------------------------------------------------------ placement

    /** Tiles of the port square a player can walk to from the arrival tile (flood fill over walk steps), cached. */
    private static java.util.Set<Integer> reachable;
    static synchronized boolean reachable(int x, int y) {
        if (reachable == null) {
            java.util.Set<Integer> seen = new java.util.HashSet<>(); java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
            WorldTile a = Native950PortArea.ARRIVAL; seen.add(a.getX() << 16 | a.getY()); queue.add(new int[]{a.getX(), a.getY()});
            int bx = (Native950PortArea.REGION >> 8) << 6, by = (Native950PortArea.REGION & 255) << 6;
            int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!queue.isEmpty()) {
                int[] t = queue.poll();
                for (int[] d : steps) {
                    int nx = t[0] + d[0], ny = t[1] + d[1];
                    if (nx < bx || ny < by || nx >= bx + 64 || ny >= by + 64 || !seen.add(nx << 16 | ny)) continue;
                    if (!World.checkWalkStep(0, t[0], t[1], d[0], d[1], 1)) { seen.remove(nx << 16 | ny); continue; }
                    queue.add(new int[]{nx, ny});
                }
            }
            reachable = seen;
        }
        return reachable.contains(x << 16 | y);
    }
    static List<WorldTile> freeTiles(int x0, int y0, int x1, int y1, int count, Random rng) {
        List<WorldTile> all = new ArrayList<>();
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) if (World.isFloorFree(0, x, y) && reachable(x, y) && !occupied(x, y)) all.add(new WorldTile(x, y, 0));
        java.util.Collections.shuffle(all, rng);
        return new ArrayList<>(all.subList(0, Math.min(count, all.size())));
    }
    static boolean occupied(int x, int y) {
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getX() == x && n.getY() == y && n.getPlane() == 0) return true;
        return false;
    }
    static NPC spawn(Scene s, int id, WorldTile t, int wander) {
        World.getRegion(t.getRegionId(), true);
        NPC npc = NPC.createNative950Diagnostic(id, new WorldTile(t));
        Native950World.getInstance().addAuthoredNpc(npc, null, wander);
        s.npcs.add(npc); OWNED.put(npc, s);
        return npc;
    }
    static void despawn(Scene s, NPC npc) {
        if (npc == null) return;
        s.npcs.remove(npc); OWNED.remove(npc); s.looks.remove(npc);
        Native950World.getInstance().removeAuthoredNpc(npc);
        if (!npc.hasFinished()) { World.removeNative950Npc(npc); npc.finish(); }
    }

    /** Ends the scene: its NPCs and barrels are removed, the bar stops serving. */
    static void end(Player p) {
        Scene s = scene(p);
        if (s == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        for (NPC n : new ArrayList<>(s.npcs)) despawn(s, n);
        for (WorldObject o : s.objects) { try { World.removeObject(o); } catch (RuntimeException gone) { } }
        s.objects.clear();
        Native950PortState st = Native950Port.cached(p);
        if (st != null && st.activeEvent != 0) { st.activeEvent = 0; Native950PortUi.refreshVars(p); }
    }
    /** Logout, leaving the port or the clock running out: the event is lost. */
    static void lose(Player p, String why) {
        if (!active(p)) return;
        end(p);
        Native950PortState s = Native950Port.port(p);
        s.eventPending = 0; Native950Port.save(p);
        if (why != null) p.sendMessage(why);
    }
    static void win(Player p) { end(p); Native950PortEvents.complete(p); }

    // ------------------------------------------------------------------ visibility / claims

    /** Hot path: a scene NPC is drawn only for its player. */
    static boolean visible(Player viewer, NPC n) {
        Scene s = OWNED.get(n);
        return s == null || s.owner == viewer;
    }
    static boolean owns(Player p, NPC n) { Scene s = OWNED.get(n); return s != null && s.owner == p; }

    // ------------------------------------------------------------------ Last Orders

    public static void startLastOrders(Player p) {
        end(p);
        Scene s = new Scene(p, Native950PortEvents.SURULA);
        p.getTemporaryAttributtes().put(KEY, s);
        Random rng = new Random(Native950Port.random.nextLong());
        for (WorldTile t : freeTiles(4034, 7278, 4064, 7295, PATRONS, rng)) spawn(s, PATRON, t, 0);
        Native950Port.port(p).activeEvent = Native950PortEvents.SURULA;
        Native950PortUi.refreshVars(p);
        p.sendMessage("Serve a beer to each of the " + s.npcs.size() + " patrons in the next ten minutes. Get beer from the bar - two glasses at a time.");
    }
    /** The bar tap ("Get beer" on the counter, loc 81218 over the map's 81216). */
    public static String getBeer(Player p) {
        Scene s = scene(p);
        if (s == null || s.kind != Native950PortEvents.SURULA) return "The bar is closed.";
        if (s.glasses >= GLASSES) return "You can only carry two glasses at once.";
        s.glasses = GLASSES;
        return "You pour two beers.";
    }
    /** "Serve" a patron. */
    public static String serve(Player p, NPC patron) {
        Scene s = scene(p);
        if (s == null || !owns(p, patron) || patron.getId() != PATRON) return null;
        if (s.glasses <= 0) return "You need to get some beer from the bar first.";
        s.glasses--; s.served++;
        WorldTile at = new WorldTile(patron);
        despawn(s, patron);
        spawn(s, SERVED_FIRST + Native950Port.random.nextInt(SERVED_LAST - SERVED_FIRST + 1), at, 0);
        if (s.served >= PATRONS) { win(p); return "Last orders! Every patron has been served."; }
        return "You serve a patron. (" + s.served + "/" + PATRONS + ")";
    }

    // ------------------------------------------------------------------ A Simple Favour

    static final String[] COLOURS = {"red", "blue", "yellow", "green"}, STYLES = {"plain", "striped"};
    public static void startSimpleFavour(Player p) {
        end(p);
        Scene s = new Scene(p, Native950PortEvents.FELIX);
        p.getTemporaryAttributtes().put(KEY, s);
        Random rng = new Random(Native950Port.random.nextLong());
        List<WorldTile> dock = freeTiles(4036, 7262, 4094, 7276, BARRELS, rng);
        for (int i = 0; i < dock.size(); i++) {
            WorldTile t = dock.get(i);
            WorldObject barrel = new WorldObject(BARREL, 10, 0, t.getX(), t.getY(), 0);
            World.spawnObject(barrel); s.objects.add(barrel);
            if (i < NINJAS) s.ninjaBarrels.add(barrel);
        }
        for (WorldTile t : freeTiles(4036, 7262, 4094, 7295, STRANGERS, rng)) {
            NPC n = spawn(s, STRANGER, t, 4);
            s.looks.put(n, new int[]{rng.nextInt(2), rng.nextInt(2), rng.nextInt(COLOURS.length), rng.nextInt(STYLES.length)});
        }
        Native950Port.port(p).activeEvent = Native950PortEvents.FELIX;
        Native950PortUi.refreshVars(p);
        p.sendMessage("Three Death Lotus ninjas are hiding in barrels around the dock. Find them, then find their victims.");
    }
    static boolean isEventBarrel(Player p, WorldObject o) { Scene s = scene(p); return s != null && s.objects.contains(o); }
    /** Search a barrel. */
    public static String searchBarrel(Player p, WorldObject barrel) {
        Scene s = scene(p);
        if (s == null || !s.objects.contains(barrel)) return "Just an ordinary barrel.";
        if (s.ninja != null) return "Deal with the ninja you have already found first.";
        if (!s.ninjaBarrels.remove(barrel)) return "Just an ordinary barrel.";
        s.found++;
        s.ninja = spawn(s, ASSASSIN, new WorldTile(barrel.getX(), barrel.getY() - 1, 0), 0);
        List<NPC> alive = new ArrayList<>(s.looks.keySet());
        s.target = alive.get(Native950Port.random.nextInt(alive.size()));
        return "A Death Lotus ninja leaps out of the barrel! " + hint(s);
    }
    static String describe(int[] look) {
        return (look[0] == 1 ? "a woman" : "a man") + (look[1] == 1 ? " wearing a hat" : " with no hat") + " and a " + STYLES[look[3]] + " " + COLOURS[look[2]] + " top";
    }
    static String hint(Scene s) {
        int[] look = s.looks.get(s.target);
        return "\"My target is " + (look[1] == 1 ? "wearing a hat" : "not wearing a hat") + ".\"";
    }
    /** Talk to the found ninja: the clue again. */
    public static String talkNinja(Player p, NPC ninja) {
        Scene s = scene(p);
        if (s == null || s.ninja != ninja) return null;
        return hint(s);
    }
    /** "Identify" a wandering stranger for the current ninja. */
    public static String identify(Player p, NPC stranger) {
        Scene s = scene(p);
        if (s == null || !owns(p, stranger) || stranger.getId() != STRANGER) return null;
        if (s.ninja == null) return "You have no reason to suspect this stranger. Find a ninja first.";
        int[] want = s.looks.get(s.target), got = s.looks.get(stranger);
        if (stranger != s.target) {
            if (want[0] != got[0]) return "\"Well, that's not right. Completely the wrong gender for a start.\"";
            if (want[2] != got[2]) return "\"No, the top is the wrong colour.\"";
            if (want[3] != got[3]) return "\"That's not my target, the top was a different style.\"";
            return "\"That's not my target. " + (want[1] == 1 ? "The target is wearing a hat." : "The target has no hat.") + "\"";
        }
        s.victims++;
        despawn(s, stranger); despawn(s, s.ninja); s.ninja = null; s.target = null;
        if (s.victims >= NINJAS) { win(p); return "The last ninja completes the contract. Felix's debt is paid."; }
        return "The ninja completes the contract and vanishes. (" + s.victims + "/" + NINJAS + ")";
    }
    /** Examine a stranger: their clothes (they share one model here). */
    static String examine(Player p, NPC n) {
        Scene s = scene(p);
        if (s == null || !owns(p, n) || n.getId() != STRANGER) return null;
        return "Is this your target? A stranger: " + describe(s.looks.get(n)) + "."; // wiki examine + the clothes (shared model)
    }

    // ------------------------------------------------------------------ Helping Hand

    public static final int WORKER = 18881, CONTAINER_FIRST = 89046, CONTAINER_LAST = 89058, CONTAINERS = 13, HH_ITEMS = 3;
    /** Container type of each loc, in {@link Native950PortEvents#REQUESTS}' codes: 0 closed barrel, 1 open barrel,
     *  2 double-stacked crate, 3 single crate. */
    static int containerType(int id) {
        if (id >= 89046 && id <= 89048) return 0;
        if (id >= 89049 && id <= 89052) return 3;
        if (id >= 89053 && id <= 89055) return 1;
        return id >= 89056 && id <= 89058 ? 2 : -1;
    }
    /** The lodgings' upper floor: containers along the north and south walls, the worker and Umi's place between. */
    static final int[][] STORE_TILES = {{4085, 7269}, {4086, 7269}, {4087, 7269}, {4085, 7264}, {4086, 7264}, {4087, 7264}, {4088, 7264},
            {4088, 7269}, {4089, 7269}, {4089, 7264}, {4090, 7264}, {4091, 7264}, {4092, 7264}};
    static final WorldTile STORE_ARRIVAL = new WorldTile(4088, 7266, 1), WORKER_TILE = new WorldTile(4086, 7267, 1);
    private static boolean storePopulated;
    /** The storehouse containers, once when the port square loads (shared furniture; only an event's player finds items). */
    static synchronized void populateStorehouse() {
        if (storePopulated) return;
        storePopulated = true;
        for (int i = 0; i < CONTAINERS; i++) World.spawnObject(new WorldObject(CONTAINER_FIRST + i, 10, 0, STORE_TILES[i][0], STORE_TILES[i][1], 1));
    }
    static boolean isStoreContainer(WorldObject o) {
        if (o == null || o.getId() < CONTAINER_FIRST || o.getId() > CONTAINER_LAST || o.getPlane() != 1) return false;
        int[] t = STORE_TILES[o.getId() - CONTAINER_FIRST];
        return o.getX() == t[0] && o.getY() == t[1];
    }
    public static void startHelpingHand(Player p) {
        end(p);
        Scene s = new Scene(p, Native950PortEvents.UMI);
        p.getTemporaryAttributtes().put(KEY, s);
        Random rng = new Random(Native950Port.random.nextLong());
        for (int type = 0; type < 4; type++) {
            List<Integer> boxes = new ArrayList<>(), items = new ArrayList<>();
            for (int c = 0; c < CONTAINERS; c++) if (containerType(CONTAINER_FIRST + c) == type) boxes.add(c);
            for (int r = 0; r < Native950PortEvents.REQUESTS.length; r++) if (Integer.parseInt(Native950PortEvents.REQUESTS[r][2]) == type) items.add(r);
            if (boxes.size() != items.size()) throw new IllegalStateException("Helping Hand: " + boxes.size() + " containers of type " + type + " for " + items.size() + " items");
            java.util.Collections.shuffle(items, rng);
            for (int i = 0; i < boxes.size(); i++) s.contents[boxes.get(i)] = items.get(i);
        }
        List<Integer> order = new ArrayList<>(); for (int r = 0; r < Native950PortEvents.REQUESTS.length; r++) order.add(r);
        java.util.Collections.shuffle(order, rng);
        for (int i = 0; i < HH_ITEMS; i++) s.wanted[i] = order.get(i);
        s.returnTo = new WorldTile(p);
        s.worker = spawn(s, WORKER, WORKER_TILE, 0);
        Native950Port.port(p).activeEvent = Native950PortEvents.UMI;
        Native950PortUi.refreshVars(p);
        Native950PortArea.teleport(p, STORE_ARRIVAL);
        s.helpPending = true; // the help panel opens once the move has landed (a port screen closes when its player moves away)
        p.sendMessage("You take Umi's place in the storehouse. The warehouse worker needs three things finding - talk to him.");
    }
    static String request(Scene s) { return Native950PortEvents.REQUESTS[s.wanted[s.found]][0]; }
    /** Search one of the storehouse's barrels or crates. */
    public static String searchContainer(Player p, WorldObject o) {
        Scene s = scene(p);
        if (s == null || s.kind != Native950PortEvents.UMI || !isStoreContainer(o)) return "You find nothing of interest.";
        int item = s.contents[o.getId() - CONTAINER_FIRST];
        String what = Native950PortEvents.REQUESTS[item][1];
        if (s.carrying >= 0) return what + " You are already carrying something for the worker.";
        if (item != s.wanted[s.found]) return what + " That isn't what the worker needs.";
        s.carrying = item;
        return what + " This is what the worker needs.";
    }
    /** Talk to the warehouse worker: the request, or hand over the item. */
    public static String talkWorker(Player p, NPC worker) {
        Scene s = scene(p);
        if (s == null || s.kind != Native950PortEvents.UMI || s.worker != worker) return null;
        if (s.carrying >= 0 && s.carrying == s.wanted[s.found]) {
            s.carrying = -1; s.found++;
            if (s.found >= HH_ITEMS) {
                WorldTile back = s.returnTo;
                win(p);
                if (back != null) Native950PortArea.teleport(p, back);
                return "The warehouse worker has everything he needs. Umi's job is done.";
            }
            p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).say(WORKER, request(s)));
            return "You hand it over. (" + s.found + "/" + HH_ITEMS + ")";
        }
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).say(WORKER, request(s)));
        return null;
    }

    // ------------------------------------------------------------------ tick

    /** Once a tick for players with a scene: the Last Orders clock, and leaving the port loses the event. */
    static void tick(Player p) {
        Scene s = scene(p);
        if (s == null) return;
        if (!Native950PortArea.inPort(p)) { lose(p, "You left the port; the event is lost."); return; }
        if (s.helpPending && p.getPlane() == STORE_ARRIVAL.getPlane() && p.withinDistance(STORE_ARRIVAL, 2)) { s.helpPending = false; Native950PortEvents.help(p, Native950PortEvents.UMI); }
        if (s.kind == Native950PortEvents.SURULA && ++s.ticks >= LAST_ORDERS_TICKS) lose(p, "Time's up! Surula's patrons will have to wait for another night.");
    }
    static int[] npcIds() {
        List<Integer> ids = new ArrayList<>();
        ids.add(PATRON); for (int i = SERVED_FIRST; i <= SERVED_LAST; i++) ids.add(i); ids.add(STRANGER); ids.add(ASSASSIN); ids.add(WORKER);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
}

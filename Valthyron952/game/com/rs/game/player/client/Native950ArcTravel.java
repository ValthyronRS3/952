package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Getting to and around the Arc (RS3 wiki <i>The Arc</i> "Getting there", <i>Quartermaster Gully</i>,
 * <i>Arc journal</i>, the island teletab pages).
 *
 * <ul>
 *   <li><b>Sarim's Revenge.</b> Quartermaster Gully (22942, cache menu [Travel, -, Talk to, Cutscene, Island
 *       settings]) stands on the Port Sarim quay and on the dock of every named island. "Travel" opens the Arc travel
 *       map, interface 1776: its "Sail to ..." components (0 Tuai Leit, 1 Goshima, 2 Waiko, 3 Aminishi, 4 Turtles,
 *       10 Cyclosis, 16 Whale's Maw), "Back to Port Sarim" (41, "Sail"), the four uncharted "Voyage" buttons (29-32,
 *       their tooltips set by client script 12655) and Close (72) - OpenRS2 2721 ids (2691: 65, 40-43, 59). "Talk to" offers the same destinations in the
 *       chatbox, so the network also works if a live client refuses a map click.</li>
 *   <li><b>Arc journal</b> (37729) "Teleport" takes the player to Waiko, as the wiki's journal does before the
 *       teletab unlock; with the "Arc journal teletabs" unlock it offers every named island.</li>
 *   <li><b>Teletabs</b> (37903 Waiko, 38575-38580) "Break" to the wiki's teleport destination of each island. The
 *       Waiko tab "is not consumed if you are already on the island of Waiko".</li>
 * </ul>
 *
 * <p><b>Policy: ungated</b> (the user's standing rule). Retail needs Impressing the Locals for the Arc, player-owned
 * port unlocks for Cyclosis and the Aminishi/Whale's Maw tabs, and one Tales of the Arc miniquest per other tab;
 * none of those quests is native, so every route is open. Menaphos ("Back to Menaphos", component 62) is not offered:
 * nothing in this port puts Sarim's Revenge at Menaphos.
 */
final class Native950ArcTravel {
    static final int TRAVEL_MAP = 1776, ROOT = 1477, HOST = 736, WRAPPER = 733;
    // OpenRS2 2721 reworked 1776 (87 -> 76 components; "issues with the Arc travel interface", 21 Sep 2026 patch):
    // islands keep 0-4/10/16, voyages 40-43 -> 29-32, Back 44 -> 33, Close 59 -> 72, Port Sarim "Sail" 65 -> 41.
    static final int COMP_CLOSE = 72, COMP_PORT_SARIM = 41, COMP_BACK = 33;
    /** Uncharted voyage buttons: 42 short junket (5), 41 median expedition (12), 40 long voyage (20), 43 claimed island (3). */
    static final int COMP_VOYAGE_SHORT = 31, COMP_VOYAGE_MEDIAN = 30, COMP_VOYAGE_LONG = 29, COMP_VOYAGE_CLAIMED = 32;
    /** Varbit the travel map's supply counter reads (client script 12651, "N supplies" in component 28). */
    static final int SUPPLIES_VARBIT = 33126;
    /** Varps client script 12655 reads: 4036 bit 0 shows Cyclosis, 6406 non-zero shows the claimed-island voyage. */
    static final int CYCLOSIS_VARP = 4036, CLAIMED_VARP = 6406;
    static final int QUARTERMASTER = 22942, JOURNAL = 37729;
    /** The Arc's bank chest (Waiko 1831,11615 and Tuai Leit 1796,11959): cache [-, Use, Collect, Load Last Preset from]. The
     *  router admits it beside the Lumbridge chest, so option 2 "Use" opens the bank through the 910 chest handler. */
    static final int BANK_CHEST = 104002;

    /** The named destinations of Sarim's Revenge. */
    enum Island {
        WAIKO("Waiko", 2, 1809, 11652, 1820, 11616, 37903),
        WHALES_MAW("Whale's Maw", 16, 2012, 11781, 2060, 11800, 38576),
        AMINISHI("Aminishi", 3, 2061, 11270, 2085, 11276, 38575),
        CYCLOSIS("Cyclosis", 10, 2251, 11182, 2316, 11224, 38577),
        TURTLES("The Islands That Once Were Turtles", 4, 2245, 11423, 2279, 11503, 38579),
        GOSHIMA("Goshima", 1, 2448, 11593, 2462, 11546, 38580),
        TUAI_LEIT("Tuai Leit", 0, 1760, 12010, 1800, 11961, 38578),
        PORT_SARIM("Port Sarim", COMP_PORT_SARIM, 3054, 3247, -1, -1, -1);

        final String label; final int component; final WorldTile gully, teleport; final int teletab;
        Island(String label, int component, int gx, int gy, int tx, int ty, int teletab) {
            this.label = label; this.component = component; gully = new WorldTile(gx, gy, 0);
            teleport = tx < 0 ? null : new WorldTile(tx, ty, 0); this.teletab = teletab;
        }
        boolean arc() { return this != PORT_SARIM; }
        static Island byComponent(int component) { for (Island i : values()) if (i.component == component) return i; return null; }
        static Island byTeletab(int item) { for (Island i : values()) if (i.teletab == item && item > 0) return i; return null; }
        /** The island whose quartermaster/dock is nearest, within 200 tiles; null elsewhere. */
        static Island near(WorldTile t) {
            Island best = null; int bestDistance = Integer.MAX_VALUE;
            for (Island i : values()) {
                int d = Math.max(Math.abs(i.gully.getX() - t.getX()), Math.abs(i.gully.getY() - t.getY()));
                if (d < bestDistance && t.getPlane() == i.gully.getPlane()) { bestDistance = d; best = i; }
            }
            return bestDistance <= 200 ? best : null;
        }
    }

    /** The whole Arc, x 1700..2600, y 11100..12100 (plane-independent). */
    static boolean inArc(WorldTile t) { return t != null && t.getX() >= 1700 && t.getX() <= 2600 && t.getY() >= 11100 && t.getY() <= 12100; }

    private static final Map<Player, Island> OPEN = new WeakHashMap<>();
    private static final Map<Island, WorldTile> ARRIVALS = new java.util.EnumMap<>(Island.class);

    private Native950ArcTravel() { }

    /**
     * Where the ship puts the player down: the first floor-free tile around the quartermaster's pin (ring order
     * E, W, N, S, then diagonals, out to 3 tiles), computed once from the cache's collision data.
     */
    static synchronized WorldTile arrival(Island island) {
        WorldTile known = ARRIVALS.get(island);
        if (known != null) return known;
        WorldTile g = island.gully;
        World.getRegion(g.getRegionId(), true);
        int[][] ring = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int r = 1; r <= 3; r++) for (int[] d : ring) {
            int x = g.getX() + d[0] * r, y = g.getY() + d[1] * r;
            World.getRegion(new WorldTile(x, y, 0).getRegionId(), true);
            if (World.isFloorFree(0, x, y, 1)) { WorldTile t = new WorldTile(x, y, 0); ARRIVALS.put(island, t); return t; }
        }
        return g;
    }

    // ------------------------------------------------------------------ Quartermaster Gully

    static void quartermaster(Player p, NPC npc, int option) {
        String label = npc.getNative950MenuOption(option);
        Island here = Island.near(npc);
        if (here == null) { p.sendMessage("Quartermaster Gully has no ship to sail from here."); return; }
        if ("Travel".equalsIgnoreCase(label)) {
            // PASS 2 (wiki Castaways): "Selecting travel on Quartermaster Gully with any treasure map in your inventory will
            // prompt him to ask if you'd like to travel to the island".
            if (Native950ArcCastaways.offerVoyage(p, npc, () -> openMap(p, here))) return;
            openMap(p, here); return;
        }

        if ("Talk to".equalsIgnoreCase(label)) { talk(p, npc, here); return; }
        if ("Cutscene".equalsIgnoreCase(label)) { p.sendMessage("The Arc's miniquest cutscenes are not part of this server."); return; }
        if ("Island settings".equalsIgnoreCase(label)) { p.sendMessage("Uncharted isle settings: claimed-island customisation is not available here."); return; }
    }

    private static void talk(Player p, NPC npc, Island here) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            List<Island> dests = destinations(here);
            List<Step> page1 = new ArrayList<>(), page2 = new ArrayList<>();
            String[] first = new String[5]; @SuppressWarnings("unchecked") List<Step>[] firstBranches = new List[5];
            for (int i = 0; i < 4; i++) { Island d = dests.get(i); first[i] = d.label; firstBranches[i] = steps(perform(() -> sail(p, d))); }
            first[4] = "More destinations...";
            List<Island> rest = dests.subList(4, dests.size());
            String[] second = new String[rest.size() + 1]; @SuppressWarnings("unchecked") List<Step>[] secondBranches = new List[rest.size() + 1];
            for (int i = 0; i < rest.size(); i++) { Island d = rest.get(i); second[i] = d.label; secondBranches[i] = steps(perform(() -> sail(p, d))); }
            second[rest.size()] = "Stay here."; secondBranches[rest.size()] = steps(END);
            firstBranches[4] = steps(menu("Where shall we sail?", second, secondBranches));
            return steps(say(QUARTERMASTER, here.arc() ? "Ready to sail when you are, Captain. Where to?"
                            : "Sarim's Revenge is ready to take you east to the Arc, Captain."),
                    menu("Where shall we sail?", first, firstBranches));
        }, () -> p.withinDistance(npc, 4) && !npc.hasFinished()));
    }

    /** Every destination except the one the player is at, Waiko first. */
    static List<Island> destinations(Island here) {
        List<Island> out = new ArrayList<>();
        for (Island i : Island.values()) if (i != here) out.add(i);
        return out;
    }

    // ------------------------------------------------------------------ the travel map (interface 1776)

    static void openMap(Player p, Island here) {
        Channel channel = p.getRealChannel();
        if (channel == null) { p.sendMessage("The travel map is unavailable."); return; }
        closeMap(p);
        Native950ArcState state = Native950ArcState.get(p);
        channel.write(Native950Packets.varbitLarge(SUPPLIES_VARBIT, Math.min(state.supplies, 65535)));
        // Client script 12655: Cyclosis (components 9/10) is shown only when gosub 5257(0) - bit 0 of varp 4036 (retail's
        // player-owned-port discovery of the island) - is set; the claimed-island "Voyage" (43) only when varp 6406 is
        // non-zero. Ungated standing rule: Cyclosis is always offered; 6406 mirrors whether an island is claimed.
        // PASS 2: both varps are undeclared in the binding table, so they go direct; bit 0 of 4036 is OR-ed into what the
        // server holds so other port bits of the varp survive.
        Native950ArcVars.varp(p, CYCLOSIS_VARP, p.getVarsManager().getValue(CYCLOSIS_VARP) | 1);
        Native950ArcVars.varp(p, CLAIMED_VARP, state.claimSeed != 0 ? 1 : 0);
        channel.write(Native950Packets.openSub(ROOT, HOST, TRAVEL_MAP, false));
        p.getInterfaceManager().registerNativeOpen(TRAVEL_MAP, ROOT, HOST);
        channel.write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
        for (Island i : Island.values()) channel.write(Native950Packets.interfaceEvents(TRAVEL_MAP, i.component, -1, -1, 2));
        for (int c : new int[]{COMP_VOYAGE_LONG, COMP_VOYAGE_MEDIAN, COMP_VOYAGE_SHORT, COMP_VOYAGE_CLAIMED, COMP_BACK, COMP_CLOSE})
            channel.write(Native950Packets.interfaceEvents(TRAVEL_MAP, c, -1, -1, 2));
        OPEN.put(p, here);
    }

    static boolean mapOpen(Player p) { return OPEN.containsKey(p); }

    static void closeMap(Player p) {
        if (OPEN.remove(p) == null) return;
        Channel channel = p.getRealChannel();
        if (channel != null) {
            channel.write(Native950Packets.closeSub(ROOT, HOST));
            channel.write(Native950Packets.hideInterface(ROOT, WRAPPER, true));
        }
        p.getInterfaceManager().unregisterNativeOpen(TRAVEL_MAP);
    }

    /** A click on the open travel map. */
    static boolean button(Player p, Native950Actions.InterfaceAction a) {
        if (a == null || a.interfaceId() != TRAVEL_MAP) return false;
        Island here = OPEN.get(p);
        if (here == null) return true; // a stale map click: consumed, nothing happens
        int c = a.componentId();
        if (c == COMP_CLOSE) { closeMap(p); return true; }
        if (c == COMP_BACK) return true; // "Show named islands": the client pages the map itself
        if (c == COMP_VOYAGE_SHORT || c == COMP_VOYAGE_MEDIAN || c == COMP_VOYAGE_LONG || c == COMP_VOYAGE_CLAIMED) {
            closeMap(p);
            Native950ArcUncharted.voyage(p, c == COMP_VOYAGE_SHORT ? 0 : c == COMP_VOYAGE_MEDIAN ? 1 : c == COMP_VOYAGE_LONG ? 2 : 3);
            return true;
        }
        Island to = Island.byComponent(c);
        if (to == null) return true;
        closeMap(p);
        if (to == here) { p.sendMessage("You are already at " + to.label + "."); return true; }
        sail(p, to);
        return true;
    }

    // ------------------------------------------------------------------ journeys

    static String refusal(Player p) {
        if (p == null || p.isDead() || p.hasFinished()) return "You cannot travel right now.";
        if (p.isLocked() || p.getNextWorldTile() != null || p.hasTeleported()) return "Finish what you are doing first.";
        long now = com.rs.utils.Utils.currentTimeMillis();
        if (p.getAttackedBy() != null && p.getAttackedByDelay() + 10000 > now) return "You cannot set sail while you are under attack.";
        return null;
    }

    /** Sail on Sarim's Revenge: the player is put down next to the quartermaster of {@code to}. */
    static boolean sail(Player p, Island to) {
        String refusal = refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        WorldTile arrival = arrival(to);
        if (!p.getControlerManager().processObjectTeleport(new WorldTile(arrival))) return false;
        p.stopAll();
        if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        visited(p, to);
        p.sendMessage("You set sail on Sarim's Revenge.");
        p.useStairs(-1, arrival, 2, 3, "Sarim's Revenge drops anchor at " + to.label + ".");
        return true;
    }

    static void visited(Player p, Island i) {
        if (!i.arc()) return;
        Native950ArcState s = Native950ArcState.get(p);
        if ((s.islandsVisited & (1 << i.ordinal())) == 0) { s.islandsVisited |= 1 << i.ordinal(); s.save(p); }
    }

    // ------------------------------------------------------------------ journal and teletabs

    /** PASS 2: the journal's teleports moved to {@link Native950ArcJournal} (Port Sarim dock; teletabs stored in the journal). */
    static void journalTeleport(Player p) { Native950ArcJournal.teleport(p); }

    /** "Break" on an island teletab in backpack slot {@code slot}. */
    static void breakTab(Player p, int slot, int item) {
        Island to = Island.byTeletab(item);
        if (to == null) return;
        boolean free = to == Island.WAIKO && Island.near(p) == Island.WAIKO && inArc(p) && p.getX() < 1930;
        teleport(p, to, free ? -1 : slot, free ? -1 : item);
    }

    static boolean teleport(Player p, Island to, int slot, int item) { return teleportTo(p, to.teleport, to, slot, item); }

    /** PASS 2: a teleport to any tile (the journal's Port Sarim dock); {@code visited} is recorded in the journal when set. */
    static boolean teleportTo(Player p, WorldTile arrival, Island visited, int slot, int item) {
        String refusal = Native950MagicTeleports.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        World.getRegion(arrival.getRegionId(), true);
        if (!p.getControlerManager().processMagicTeleport(arrival)) return false;
        p.resetWalkSteps(); p.setRouteEvent(null);
        return p.getActionManager().setAction(new TabJourney(arrival, visited, slot, item));
    }

    /** Rise, three ticks, arrive (the lodestone/spell cadence of Native950MagicTeleports); the tab is used at the departure. */
    static final class TabJourney extends Action {
        final WorldTile dest; final Island to; final int slot, item; int stage; long lock;
        TabJourney(WorldTile dest, Island to, int slot, int item) { this.dest = dest; this.to = to; this.slot = slot; this.item = item; }
        @Override public boolean start(Player p) {
            if (slot >= 0 && !Native950Skilling.exchangeSlot(p, slot, item, 1, new com.rs.game.item.Item[0])) { p.sendMessage("The tablet is no longer in your backpack."); return false; }
            if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));
            p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(Native950MagicTeleports.DEPARTURE_TICKS + 2); lock = p.getLockDelay();
            setActionDelay(p, 0);
            return true;
        }
        @Override public boolean process(Player p) { return !p.isDead() && p.isActive() && !p.hasFinished(); }
        @Override public int processWithDelay(Player p) {
            if (stage++ == 0) return Native950MagicTeleports.DEPARTURE_TICKS - 1;
            if (stage == 2) {
                p.setNextWorldTile(new WorldTile(dest));
                p.getControlerManager().magicTeleported(Magic.MAGIC_TELEPORT);
                p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));
                p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));
                if (to != null) visited(p, to);
                return 1;

            }
            unlock(p); return -1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); unlock(p); }
        private void unlock(Player p) { if (lock != 0 && p.getLockDelay() == lock) p.unlock(); lock = 0; }
    }

    static void playerTick(Player p) {
        // The map is a travel prompt: leaving the quartermaster (walking away, teleporting) closes it, as retail does.
        Island here = OPEN.get(p);
        if (here != null && (!p.withinDistance(here.gully, 6) || p.getPlane() != here.gully.getPlane())) closeMap(p);
    }
}

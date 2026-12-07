package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;
import java.util.ArrayList;
import java.util.List;

/**
 * Gnome gliders (RS3 wiki "Gnome glider", fetched 27 Sep 2026): the pilots' "Glider" option offers every other
 * stop of the network. Stops and pilots are the wiki table; arrival tiles are the wiki map pins, moved to the
 * nearest free floor tile of the paired 950 map where the pin is blocked (probed: the Grand Tree stop is on
 * plane 3; White Wolf Mountain and Prifddinas stand on plane 1 of the 950 map).
 *
 * <p>Lemanto Andra (Digsite) is arrival-only: "The glider will crash and players cannot fly back on it" - its
 * pilot has no Glider option. Kai-Undri (Tuai Leit) was added with the Arc (big8 arc pass); retail needs Azalea
 * Oakheart's rescue (a castaway treasure map), which is not native, so like every other stop it is ungated.
 *
 * <p><b>Policy: ungated.</b> Retail needs The Grand Tree for the network, One Small Favour (Sanfew told) for
 * Lemantolly Undri and The Prisoner of Glouphrie for Priw Gnomo Andralo; none is ported, so, as with fairy
 * rings and spirit trees, every stop is open (the user's standing default).
 *
 * <p>DIALOGUE-UI: "Glider" opens the retail Gnome Glider Map, interface 138 ({@link #MAP}), instead of a chatbox
 * list. Its client script 10747 hides four stops behind quest varps - Lemantolly Undri (varp 2671 One Small Favour
 * &lt; 200), Priw Gnomo Andralo (varbit 9547 The Prisoner of Glouphrie &lt; 120), Dylandra (varbit 25043 = 0 or varbit
 * 23198 Plague's End &lt; 400) and Kai-Undri (varbit 33889 &lt; 1); none of those quests is ported, so the ungated
 * network shows those buttons again with IF_SETHIDE after the load instead of faking quest progress. The flight
 * animation the map plays through varp 2743 is not driven (its route table is unread); the glider departs as before.
 */
final class Native950Gliders {
    static final class Stop {
        final int number; final String name, place; final WorldTile arrival; final int[] pilots; final boolean departs;
        Stop(int number, String name, String place, int x, int y, int plane, boolean departs, int... pilots) {
            this.number = number; this.name = name; this.place = place; arrival = new WorldTile(x, y, plane); this.departs = departs; this.pilots = pilots;
        }
    }
    /** Wiki table order; pilots are the current infobox ids (the 3811/6562 map-pin ids are multi-NPC parents). */
    static final Stop[] STOPS = {
        new Stop(1, "Ta Quir Priw", "the Grand Tree", 2465, 3501, 3, true, 17126),
        new Stop(2, "Sindarpos", "White Wolf Mountain", 2849, 3493, 1, true, 3810),
        new Stop(3, "Lemanto Andra", "the Digsite", 3318, 3437, 0, false, 5249),
        new Stop(4, "Kar-Hewo", "Al Kharid", 3284, 3211, 0, true, 3809),
        new Stop(5, "Gandius", "Karamja", 2971, 2969, 0, true, 3812),
        new Stop(6, "Lemantolly Undri", "the Feldip Hills", 2549, 2971, 0, true, 1800),
        new Stop(7, "Priw Gnomo Andralo", "the Tree Gnome Village", 2496, 3191, 0, true, 6563),
        new Stop(8, "Dylandra", "Prifddinas", 2208, 3445, 1, true, 20299),
        // big8 arc: Kai-Undri, the Tuai Leit gnome colony (wiki pin 3756,2256 on map 28 = game 1772,11920; pilot Azalea
        // Oakheart 23529 [Glider, -, Talk to], placed by Native950ArcPopulation). Ungated like the rest of the network.
        new Stop(9, "Kai-Undri", "Tuai Leit", 1772, 11920, 0, true, 23529),
    };
    static final String TAKEOFF = "You climb into the glider and take off.";
    private static final Object BUSY = new Object();
    private Native950Gliders() { }

    static Stop stopFor(int npcId) {
        for (Stop s : STOPS) for (int id : s.pilots) if (id == npcId) return s;
        return null;
    }
    static boolean handles(NPC npc, int option) {
        if (npc == null || !npc.isNative950() || npc.hasFinished()) return false;
        Stop s = stopFor(npc.getId());
        return s != null && s.departs && "Glider".equalsIgnoreCase(npc.getNative950MenuOption(option));
    }
    static boolean landable(WorldTile t) { return World.isFloorFree(t.getPlane(), t.getX(), t.getY(), 1); }
    /** Every other stop, in network order. */
    static List<Stop> destinations(Stop from) {
        List<Stop> out = new ArrayList<>();
        for (Stop s : STOPS) if (s != from) out.add(s);
        return out;
    }
    /** The map: destination buttons in {@link #STOPS} order; close 34. */
    static final Native950TravelMapUi.Spec MAP = new Native950TravelMapUi.Spec(138, 512, 332, 34,
            new int[] {40, 72, 80, 88, 64, 56, 48, 96, 104}, "/native950/glider-map-ui-950.properties");
    /** Stop containers 10747 hides behind unported quests (Feldip Hills, Tree Gnome Village, Prifddinas, Kai-Undri). */
    static final int[] QUEST_HIDDEN = {12, 13, 14, 15};

    static void interact(Player p, NPC npc, int option) {
        if (p == null || !handles(npc, option) || !p.withinDistance(npc, 3) || p.getPlane() != npc.getPlane()) return;
        if (p.getTemporaryAttributtes().containsKey(BUSY)) return;
        Stop from = stopFor(npc.getId());
        WorldTile origin = new WorldTile(p); Object controller = p.getControlerManager().getControler(); Channel channel = p.getRealChannel();
        java.util.function.BooleanSupplier guard = () -> p.getRealChannel() == channel && p.matches(origin) && p.getControlerManager().getControler() == controller
                && !npc.hasFinished() && p.withinDistance(npc, 3) && !p.getTemporaryAttributtes().containsKey(BUSY);
        if (Native950TravelMapUi.open(p, MAP, guard, q -> { for (int c : QUEST_HIDDEN) Native950TravelMapUi.hide(q, MAP.face, c, false); },
                to -> depart(p, from, STOPS[to], guard))) return;
        p.getDialogueManager().startDialogue(new Flight(p, npc, from));
    }

    /** A map choice: the same flight as the chatbox list's, after the map closed. */
    static boolean depart(Player actor, Stop from, Stop to, java.util.function.BooleanSupplier guard) {
        if (to == from) { actor.sendMessage("You are already at " + to.name + "."); return false; }
        if (!guard.getAsBoolean()) return false;
        WorldTile arrival = new WorldTile(to.arrival);
        if (!landable(arrival)) { actor.sendMessage("The glider cannot land at " + to.name + " right now."); return false; }
        actor.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!actor.getControlerManager().processObjectTeleport(new WorldTile(arrival))) return false;
            actor.stopAll();
            if (actor.getNative950Combat() != null) actor.getNative950Combat().stop(actor);
            actor.sendMessage(TAKEOFF);
            actor.useStairs(-1, arrival, 2, 3, "The glider lands at " + to.name + ", " + to.place + ".");
            return true;
        } finally {
            actor.getTemporaryAttributtes().remove(BUSY);
        }
    }

    static final class Flight extends Dialogue {
        static final int PAGE = 5;
        final Player actor; final NPC pilot; final Stop from; final List<Stop> choices; final WorldTile origin;
        final Object controller; final Channel channel; final Thread thread;
        int page; boolean consumed;
        Flight(Player actor, NPC pilot, Stop from) {
            this.actor = actor; this.pilot = pilot; this.from = from; choices = destinations(from); origin = new WorldTile(actor);
            controller = actor.getControlerManager().getControler(); channel = actor.getRealChannel(); thread = Thread.currentThread();
        }
        boolean current() {
            return !consumed && thread == Thread.currentThread() && actor.getRealChannel() == channel && actor.matches(origin)
                    && actor.getControlerManager().getControler() == controller && !pilot.hasFinished() && actor.withinDistance(pilot, 3)
                    && actor.getDialogueManager().getDialogue() == this;
        }
        void dismiss() { consumed = true; if (actor.getDialogueManager().getDialogue() == this) end(); }
        @Override public void start() { menu(); }
        void menu() {
            int first = page * (PAGE - 1), remaining = choices.size() - first;
            List<String> labels = new ArrayList<>();
            if (remaining > PAGE) { for (int i = 0; i < PAGE - 1; i++) labels.add(label(choices.get(first + i))); labels.add("More destinations..."); }
            else for (int i = 0; i < remaining; i++) labels.add(label(choices.get(first + i)));
            sendOptionsDialogue("Where would you like to fly?", labels.toArray(new String[0]));
        }
        static String label(Stop s) { return s.name + " (" + s.place + ")"; }
        @Override public void run(int interfaceId, int componentId) {
            if (!current()) { dismiss(); return; }
            if (interfaceId != 1188 || componentId < OPTION_1 || (componentId - OPTION_1) % 5 != 0) return;
            int index = (componentId - OPTION_1) / 5, first = page * (PAGE - 1), remaining = choices.size() - first;
            if (remaining > PAGE && index == PAGE - 1) { page++; menu(); return; }
            if (index >= Math.min(remaining, PAGE)) return;
            fly(choices.get(first + index));
        }
        void fly(Stop to) {
            WorldTile arrival = new WorldTile(to.arrival);
            if (!landable(arrival)) { actor.sendMessage("The glider cannot land at " + to.name + " right now."); dismiss(); return; }
            actor.getTemporaryAttributtes().put(BUSY, this);
            try {
                if (!actor.getControlerManager().processObjectTeleport(new WorldTile(arrival)) || !current()) { dismiss(); return; }
                end(); actor.stopAll(); consumed = true;
                if (actor.getNative950Combat() != null) actor.getNative950Combat().stop(actor);
                actor.sendMessage(TAKEOFF);
                actor.useStairs(-1, arrival, 2, 3, "The glider lands at " + to.name + ", " + to.place + ".");
            } finally {
                consumed = true;
                if (actor.getTemporaryAttributtes().get(BUSY) == this) actor.getTemporaryAttributtes().remove(BUSY);
            }
        }
        @Override public void finish() { }
    }
}

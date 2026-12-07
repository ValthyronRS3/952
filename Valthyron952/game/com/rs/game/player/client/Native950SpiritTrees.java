package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.content.SpiritTree;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * r6/worldnav: the native owner of the spirit trees' "Talk to" and "Teleport" (goal #21). Before this
 * class the six fixed trees were placed with both options but nothing native claimed them, so every
 * click was refused; the legacy {@code SpiritTree.openInterface} was reachable only from the 910
 * {@code ObjectHandler}.
 *
 * <p><b>Sources</b> are the six trees the 950 map places with {@code Talk to|Teleport} (exact id, tile,
 * shape and rotation, probed): Tree Gnome Stronghold 68973, Tree Gnome Village 68974, Battlefield of
 * Khazard, Grand Exchange and South Feldip Hills 1317, Prifddinas 92994 (plane 1).
 *
 * <p><b>Destinations</b> reuse {@link SpiritTree#teleports()} / {@link SpiritTree#names()} (the RS3 wiki
 * *Spirit tree* locations table). A row is offered only when the 950 map proves it: its tile is a
 * free floor tile with a free neighbour AND one of the source trees above stands within
 * {@link #TREE_RADIUS} tiles on the same plane. That keeps the five fixed trees and Prifddinas and
 * leaves out, with no name list, the player-grown trees (Port Sarim, Etceteria, Brimhaven, Manor Farm:
 * the map object is an unplanted Farming patch for every native player) and Poison Waste (tree 26723
 * shows "Talk to" only until The Path of Glouphrie sets varbit 10479 to 3, so a traveller would arrive
 * at a tree that cannot send them back).
 *
 * <p><b>Policy: ungated.</b> Retail needs Tree Gnome Village for any travel, The Grand Tree for the
 * Stronghold hub and The Path of Glouphrie for tree-to-tree travel; none of those quests is ported, so
 * every source reaches every offered destination (the user's standing default for fairy rings and
 * spirit trees). Travel reuses the fairy-ring guards: the claim is bound to the clicked tree, tile,
 * channel, controller and dialogue, a controller may veto the object teleport, and the arrival floor is
 * checked again at the moment of travel. There is no teleport animation (the 910 sequences 7082/7084 and
 * graphic 1229 are not verified for the 950 client); the message is the wiki transcript's "You feel at
 * one with the spirit tree."
 */
final class Native950SpiritTrees {
    static final int TREE_RADIUS = 12;
    private static final Object BUSY = new Object();

    static final class Tree {
        final int id, type, rotation, x, y, plane; final String place;
        Tree(int id, int type, int rotation, int x, int y, int plane, String place) {
            this.id = id; this.type = type; this.rotation = rotation; this.x = x; this.y = y; this.plane = plane; this.place = place;
        }
        boolean placed(WorldObject o) {
            return o != null && o.getId() == id && o.getType() == type && o.getRotation() == rotation
                    && o.getX() == x && o.getY() == y && o.getPlane() == plane;
        }
    }

    static final Tree[] TREES = {
        new Tree(68973, 10, 0, 2460, 3447, 0, "Tree Gnome Stronghold"),
        new Tree(68974, 10, 1, 2543, 3168, 0, "Tree Gnome Village"),
        new Tree(1317, 10, 0, 2553, 3257, 0, "Battlefield of Khazard"),
        new Tree(1317, 10, 0, 3186, 3509, 0, "Grand Exchange"),
        new Tree(1317, 11, 1, 2417, 2848, 0, "South Feldip Hills"),
        new Tree(92994, 10, 3, 2267, 3368, 1, "Prifddinas"),
    };

    /** Transcript: Spirit tree, "After unlocking the spirit tree". */
    static final String GREETING = "If you are a friend of the gnome people, you are a friend of mine. Do you wish to travel, or are you here to ask about the evil tree?";
    static final String TRAVEL = "You can travel to the trees related to me. Where do you wish to travel, whisperer?";
    static final String ARRIVED = "You feel at one with the spirit tree.";

    private Native950SpiritTrees() { }

    static Tree tree(WorldObject object) {
        for (Tree tree : TREES) if (tree.placed(object)) return tree;
        return null;
    }

    static boolean accepts(WorldObject object, int option) {
        if (tree(object) == null || option < 1 || option > 2) return false;
        String[] options = object.getDefinitions().options;
        return options != null && options.length >= 2 && "Talk to".equals(options[0]) && "Teleport".equals(options[1]);
    }

    static void requirePinned(Properties pins) {
        for (Tree tree : TREES) {
            Native950WorldNav.require(pins, "object." + tree.id);
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(tree.id);
            if (d == null || d.name == null || !"spirit tree".equalsIgnoreCase(d.name) || d.transforms != null)
                throw new IllegalStateException("Spirit tree definition changed: " + tree.id);
        }
    }

    private static List<Integer> offered;
    private static Object offeredStore;

    /** Indices into {@link SpiritTree#teleports()} the 950 map proves; see the class comment. */
    static synchronized List<Integer> destinations() {
        if (offered != null && offeredStore == com.rs.cache.Cache.STORE) return offered;
        WorldTile[] tiles = SpiritTree.teleports();
        List<Integer> rows = new ArrayList<Integer>();
        for (int i = 0; i < tiles.length; i++) if (landable(tiles[i]) && nearestTree(tiles[i]) != null) rows.add(i);
        offered = Collections.unmodifiableList(rows);
        offeredStore = com.rs.cache.Cache.STORE;
        return offered;
    }

    static boolean landable(WorldTile tile) {
        World.getRegion(tile.getRegionId(), true);
        int p = tile.getPlane(), x = tile.getX(), y = tile.getY();
        return World.isFloorFree(p, x, y, 1) && (World.isFloorFree(p, x + 1, y, 1) || World.isFloorFree(p, x - 1, y, 1)
                || World.isFloorFree(p, x, y + 1, 1) || World.isFloorFree(p, x, y - 1, 1));
    }

    /** The source tree standing within {@link #TREE_RADIUS} of a destination tile, or null. */
    static Tree nearestTree(WorldTile tile) {
        for (Tree tree : TREES)
            if (tree.plane == tile.getPlane() && Math.abs(tree.x - tile.getX()) <= TREE_RADIUS && Math.abs(tree.y - tile.getY()) <= TREE_RADIUS) {
                World.getRegion(new WorldTile(tree.x, tree.y, tree.plane).getRegionId(), true);
                WorldObject placed = World.getRegion(new WorldTile(tree.x, tree.y, tree.plane).getRegionId()).getObjectWithType(tree.plane, tree.x & 63, tree.y & 63, tree.type);
                if (tree.placed(placed)) return tree;
            }
        return null;
    }

    /** The destinations offered from this tree: all offered rows except the tree's own. */
    static List<Integer> from(Tree source) {
        List<Integer> out = new ArrayList<Integer>();
        WorldTile[] tiles = SpiritTree.teleports();
        for (int index : destinations()) if (nearestTree(tiles[index]) != source) out.add(index);
        return out;
    }

    static boolean ready(Player p, WorldObject object) {
        return tree(object) != null && Native950Production.Recipe.ready(p) && !p.isStunned() && p.getNextWalkDirection() == -1
                && !p.hasWalkSteps() && p.getActionManager().getAction() == null && p.getRealChannel() != null && p.getRealChannel().isActive()
                && Native950Mining.current(object) && p.getPlane() == object.getPlane()
                && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new ObjectStrategy(object), false) == 0
                && !RouteFinder.lastIsAlternative();
    }

    /**
     * Farming wiki pass (2026-09-26): a spirit tree the player has grown and checked in a Farming patch is a travel
     * source for its owner ("Talk to" / "Teleport" on the grown morph, Spirit Tree (Farming)). It offers every
     * destination the fixed trees offer; the other players' grown trees stay out of the destination list as above.
     */
    static String usePlanted(Player player, WorldObject patch, boolean talk) {
        if (!plantedReady(player, patch) || player.getTemporaryAttributtes().containsKey(BUSY)
                || player.getDialogueManager().hasDialogue()) return "You cannot do that right now";
        player.getDialogueManager().startDialogue(new Journey(player, patch, talk,
                new Tree(patch.getId(), patch.getType(), patch.getRotation(), patch.getX(), patch.getY(), patch.getPlane(), "your spirit tree")));
        return null;
    }

    static boolean plantedReady(Player p, WorldObject patch) {
        return Native950Farming.grownSpiritTree(p, patch) && Native950Production.Recipe.ready(p) && !p.isStunned() && p.getNextWalkDirection() == -1
                && !p.hasWalkSteps() && p.getActionManager().getAction() == null && p.getRealChannel() != null && p.getRealChannel().isActive()
                && Native950Farming.inReach(p, patch);
    }

    static String use(Player player, WorldObject object, int option) {
        if (!accepts(object, option) || !ready(player, object) || player.getTemporaryAttributtes().containsKey(BUSY)
                || player.getDialogueManager().hasDialogue()) return "You cannot do that right now";
        player.getDialogueManager().startDialogue(new Journey(player, object, option == 1));
        return null;
    }

    /**
     * Talk-to (the transcript's greeting, then "Travel." / "Nothing.") and the destination picker. The
     * evil-tree topic is left out: the Evil Tree D&D is not ported natively, so no timer can be given.
     */
    static final class Journey extends Dialogue {
        static final int PAGE = 5;
        final Player actor; final WorldObject object; final Tree source; final WorldTile origin; final Object controller;
        final Channel channel; final Thread thread; final List<Integer> choices; final boolean planted;
        int stage, page; boolean consumed, busy;

        Journey(Player actor, WorldObject object, boolean talk) { this(actor, object, talk, null); }

        Journey(Player actor, WorldObject object, boolean talk, Tree plantedSource) {
            this.actor = actor; this.object = object; planted = plantedSource != null; source = planted ? plantedSource : tree(object); origin = new WorldTile(actor);
            controller = actor.getControlerManager().getControler(); channel = actor.getRealChannel(); thread = Thread.currentThread();
            choices = Native950HousingTeleports.withHouseSpiritTree(actor, from(source)); stage = talk ? 0 : 2; // POH: "Your house" when the player's house has a spirit tree
        }

        boolean current(boolean dialogue) {
            return !consumed && thread == Thread.currentThread() && actor.getRealChannel() == channel
                    && actor.getControlerManager().getControler() == controller && actor.matches(origin) && (planted ? plantedReady(actor, object) : ready(actor, object))
                    && (dialogue ? actor.getDialogueManager().getDialogue() == this : !actor.getDialogueManager().hasDialogue());
        }

        void dismiss() { consumed = true; if (thread == Thread.currentThread() && actor.getDialogueManager().getDialogue() == this) end(); }

        @Override public void start() {
            if (!current(true)) { dismiss(); return; }
            if (stage == 0) { String hint = Native950DndEvilTree.spiritTreeHint(); if (hint != null) actor.sendMessage(hint); } // BIG8 dnd: the evil tree hint
            if (stage == 0) sendDialogue(GREETING);
            else menu();
        }

        void menu() {
            stage = 2;
            if (choices.isEmpty()) { actor.sendMessage("There is nowhere to travel to from here."); dismiss(); return; }
            // DIALOGUE-UI: the retail Spirit Trees map (1145) whenever the client can show it; the chatbox list remains
            // only for a session without one.
            if (Native950InventionScreens.live(actor) && Native950InventionScreens.centralFree(actor)) {
                dismiss();
                java.util.function.BooleanSupplier still = planted ? () -> plantedReady(actor, object) : () -> ready(actor, object);
                if (!Native950SpiritTreeMapUi.open(actor, object, still)) actor.sendMessage("You cannot travel right now.");
                return;
            }
            int first = page * (PAGE - 1), remaining = choices.size() - first;
            String[] names = SpiritTree.names();
            List<String> labels = new ArrayList<String>();
            if (remaining > PAGE) { for (int i = 0; i < PAGE - 1; i++) labels.add(label(names, choices.get(first + i))); labels.add("More destinations..."); }
            else for (int i = 0; i < remaining; i++) labels.add(label(names, choices.get(first + i))); // POH: label() names the house row
            sendOptionsDialogue("Where would you like to go?", labels.toArray(new String[0]));
        }

        @Override public void run(int interfaceId, int componentId) {
            if (!current(true)) { dismiss(); return; }
            if (busy) return;
            if (stage == 0) {
                if (interfaceId != 1186 || componentId != 8) return;
                Native950FarmingSpiritTrees.heardTree(actor, object);
                stage = 1; sendOptionsDialogue("What would you like to ask about?", "Travel.", "Nothing."); return;
            }
            if (stage == 1) {
                if (interfaceId != 1188) return;
                if (componentId == OPTION_2) { dismiss(); return; }
                if (componentId != OPTION_1) return;
                stage = 3; sendDialogue(TRAVEL); return;
            }
            if (stage == 3) { if (interfaceId != 1186 || componentId != 8) return; menu(); return; }
            if (interfaceId != 1188 || componentId < OPTION_1 || (componentId - OPTION_1) % 5 != 0) return;
            int index = (componentId - OPTION_1) / 5, first = page * (PAGE - 1), remaining = choices.size() - first;
            if (remaining > PAGE && index == PAGE - 1) { page++; menu(); return; }
            if (index >= Math.min(remaining, PAGE)) return;
            travel(choices.get(first + index));
        }

        String label(String[] names, int row) { return row == Native950HousingTeleports.HOUSE_ROW ? "Your house" : names[row]; } // POH:

        void travel(int row) {
            if (row == Native950HousingTeleports.HOUSE_ROW) { dismiss(); Native950HousingTeleports.spiritTreeHome(actor); return; } // POH: wiki Spirit tree (furniture)
            WorldTile arrival = SpiritTree.teleports()[row];
            if (!landable(arrival) || nearestTree(arrival) == null) { actor.sendMessage("That spirit tree cannot be reached."); dismiss(); return; }
            busy = true; actor.getTemporaryAttributtes().put(BUSY, this);
            try {
                if (!actor.getControlerManager().processObjectTeleport(new WorldTile(arrival)) || !current(true) || !landable(arrival)) { dismiss(); return; }
                end(); actor.stopAll();
                if (!current(false) || actor.getDialogueManager().hasDialogue() || !landable(arrival)) return;
                consumed = true;
                if (actor.getNative950Combat() != null) actor.getNative950Combat().stop(actor);
                actor.useStairs(-1, new WorldTile(arrival), 0, 1);
                actor.sendMessage(ARRIVED);
            } finally {
                busy = false; consumed = true;
                if (actor.getTemporaryAttributtes().get(BUSY) == this) actor.getTemporaryAttributtes().remove(BUSY);
            }
        }

        @Override public void finish() { }
    }
}

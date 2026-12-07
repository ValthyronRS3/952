package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.client.Native950HunterCreatures.Reward;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import com.rs.game.player.client.Native950HunterCreatures.TrapDef;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Fourth-pass Hunter trapping: bird snaring, box trapping, deadfall trapping and net
 * trapping on the real 950 trap items, anchors and object morphs.
 *
 * <p>The 910 {@code TrapAction}/{@code HunterTrapNPC} pair cannot run under the native
 * client - object clicks arrive through {@link Native950Interactions} and native NPCs are
 * plain {@link NPC}s ticked by {@code processNative950Movement()}, never by
 * {@code processNPC()}. This class is the native replacement: it owns the laid traps, is
 * driven once per world tick from {@code Native950World.worldTick()}, and routes the
 * Lay / Set-trap / Check / Dismantle / Investigate / Reset menu options.
 *
 * <p>Two shapes of trap exist. ITEM traps (bird snare, box trap) consume a backpack item
 * and occupy a free floor tile. ANCHORED traps (deadfall, net trap) are built on a fixed
 * world object whose menu already publishes Set-trap, and consume their materials instead:
 * a deadfall needs any log plus a knife (the tool belt counts), a net trap needs a rope
 * and a small fishing net in the backpack (the tool belt deliberately does not count).
 *
 * <p>State is world-thread only and never saved: retail traps do not survive a logout
 * either, so the trap register is dropped when its owner leaves and every trap expires
 * after {@link #LIFETIME_TICKS}.
 */
public final class Native950HunterTraps {

    /** Five minutes, carried over from the 910 OwnedObjectManager lifetime. Not a wiki value. */
    static final int LIFETIME_TICKS = 500;
    /** Ticks a caught creature stays out of the world before its spawn row is restored. */
    static final int RESPAWN_TICKS = 100;
    /** A creature springs a trap by walking onto it or onto one of its eight neighbours. */
    static final int SPRING_RADIUS = 1;
    /** Wiki "spicy tomato ... increases capture rate by 30%" (Cobalt skillchompa (Hunter)). */
    static final int BAIT_PERCENT = 130;
    /** Net trapping needs "a rope and small fishing net in the inventory (the tool belt doesn't count)". */
    static final int ROPE = 954, SMALL_NET = 303;
    /** Deadfall trapping needs "a knife such as the one in the tool belt, and any log". */
    static final int KNIFE = 946;

    private static final Map<Long, Laid> TRAPS = new LinkedHashMap<Long, Laid>();

    private Native950HunterTraps() { }

    /** Startup gate: every table row must still resolve to its pinned 950 identity. */
    public static boolean verifyCacheBindings() {
        if (!Native950HunterAssets.verifyAll()) return false;
        for (TrapDef def : Native950HunterCreatures.traps())
            if (!Native950HunterCreatures.supported(def)) return false;
        for (Row row : Native950HunterCreatures.rows())
            if (row.trap != Trap.FALCONRY && !Native950HunterCreatures.supported(row)) return false;
        return true;
    }

    // ---------------------------------------------------------------- laid trap register

    /** One placed trap. Owned by the world thread; never serialised. */
    static final class Laid {
        final Player owner;
        final TrapDef def;
        final WorldTile tile;
        final int type, rotation, bait;
        int currentId;
        int remaining;
        Row caught;
        Laid(Player owner, TrapDef def, WorldTile tile, int type, int rotation, int bait, int currentId) {
            this.owner = owner; this.def = def; this.tile = tile; this.type = type;
            this.rotation = rotation; this.bait = bait; this.currentId = currentId;
            this.remaining = LIFETIME_TICKS;
        }
        boolean armed() { return currentId == def.laid; }
    }

    private static long key(WorldTile tile) {
        return ((long) tile.getPlane() << 56) | ((long) tile.getX() << 28) | tile.getY();
    }

    static int laidCount(Player player, Trap trap) {
        int count = trap.single()?0:Native950HunterProteans.count(player);
        // Hunter "Multiple traps": one allowance by Hunter level shared by every multi-trap method (bird snares,
        // box traps, net traps...); a deadfall is always single and counted on its own.
        for (Laid laid : TRAPS.values())
            if (laid.owner == player && (trap.single() ? laid.def.trap == trap : !laid.def.trap.single())) count++;
        return count;
    }

    /** Test and shutdown seam: forget every registered trap without touching the world. */
    static void forget() { TRAPS.clear(); Native950HunterProteans.forget(); Native950HunterSkills15Traps.forget(); /* SKILLS15 hunter */ }

    static Laid at(WorldTile tile) { return TRAPS.get(Long.valueOf(key(tile))); }

    // ---------------------------------------------------------------- backpack "Lay"

    /** True when this backpack item is one of the trap items this pass lays. */
    public static boolean isTrapItem(int itemId) {
        TrapDef def = Native950HunterCreatures.forTrapItem(itemId);
        return def != null && Native950HunterCreatures.supported(def);
    }

    /** The catalog entry for a trap item: the 950 cache publishes Lay in inventory option 1. */
    public static Native950ItemCatalog.Entry itemEntry(int id) {
        TrapDef def = Native950HunterCreatures.forTrapItem(id);
        if (def == null || !Native950HunterCreatures.supported(def)) return null;
        try {
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(id);
            if (d == null || d.certTemplateId != -1 || d.lendTemplateId != -1 || d.bindTemplateId != -1
                    || d.shardTemplateId != -1 || !(d.containsInventoryOption(0, "Lay") || d.containsInventoryOption(0, "Activate"))) return null;
            String[] options = new String[5];
            options[0] = d.containsInventoryOption(0, "Activate") ? "Activate" : "Lay"; // SKILLS11 hunter: magic box [Activate]
            return new Native950ItemCatalog.Entry(id, d.name, d.isStackable(), options);
        } catch (RuntimeException unavailable) { return null; }
    }

    /** The Hunter level a trap kind needs to be laid at all: its lowest creature row. */
    public static int layLevel(Trap trap) {
        int lowest = trap == Trap.MARASAMAW ? 70 : Integer.MAX_VALUE;
        for (Row row : Native950HunterCreatures.catchableBy(trap)) lowest = Math.min(lowest, row.level);
        return lowest == Integer.MAX_VALUE ? 99 : lowest;
    }

    /** Backpack Lay on a bird snare or box trap. */
    public static boolean lay(Player player, int slot, int itemId, int option) {
        if (!Native950ThievingHunterAssets.ready(player) || slot < 0 || slot >= 28 || option != 1) return false;
        TrapDef def = Native950HunterCreatures.forTrapItem(itemId);
        if (def == null || !Native950HunterCreatures.supported(def) || itemEntry(itemId) == null) return false;
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || held.getAttributes() != null
                || held.getCharges() != 0 || held.getInventionData() != null) return false;
        return player.getActionManager().setAction(new LayAction(def, slot, itemId, null));
    }

    /** The client publishes Lay on the dropped bird snare and box trap themselves. */
    public static boolean isGroundLay(int itemId, int option) {
        if(Native950HunterProteans.ground(itemId,option))return true;
        if (option < 1 || option > 5 || !isTrapItem(itemId)) return false;
        com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(itemId);
        return d != null && d.groundOptions != null && option <= d.groundOptions.length
                && "Lay".equalsIgnoreCase(d.groundOptions[option - 1]);
    }

    /** Re-lay from the floor without requiring a spare backpack slot for a temporary pickup. */
    public static boolean layGround(Player player, FloorItem item) {
        if(item!=null&&Native950HunterProteans.item(item.getId()))return Native950HunterProteans.deployGround(player,item);
        if (item == null || !isTrapItem(item.getId())) return false;
        TrapDef def = Native950HunterCreatures.forTrapItem(item.getId());
        return player.getActionManager().setAction(new LayAction(def, -1, item.getId(), null, item));
    }

    // ---------------------------------------------------------------- object routing

    private static String option(WorldObject object, int option) {
        if (object == null || option < 1 || option > 5) return null;
        ObjectDefinitions definition = object.getDefinitions();
        if (definition == null || definition.options == null || option > definition.options.length) return null;
        return definition.options[option - 1];
    }

    /** Router term: does this object click belong to Hunter trapping? */
    public static boolean handles(WorldObject object, int option) {
        if(Native950HunterProteans.handles(object,option))return true;
        if (Native950HunterSkills11.handlesObject(object, option)) return true; // SKILLS11 hunter: tracking, pitfalls, rabbit burrows
        String name = option(object, option);
        if (name == null) return false;
        TrapDef anchor = Native950HunterCreatures.forAnchor(object.getId());
        if (anchor != null && Native950HunterCreatures.supported(anchor)
                && ("Set-trap".equalsIgnoreCase(name) || "Set trap".equalsIgnoreCase(name)))
            return at(object) == null;
        Laid laid = at(object);
        if (laid == null || laid.currentId != object.getId()) return false;
        return "Check".equalsIgnoreCase(name) || "Dismantle".equalsIgnoreCase(name)
                || "Investigate".equalsIgnoreCase(name) || "Reset".equalsIgnoreCase(name)
                || "Rebuild".equalsIgnoreCase(name)
                || "Deactivate".equalsIgnoreCase(name) || "Retrieve".equalsIgnoreCase(name) // SKILLS11 hunter: magic box
                || "Pick".equalsIgnoreCase(name) && laid.def.trap == Trap.MARASAMAW; // BIG8P2 dnd: a laid/wilted marasamaw plant is "Pick"ed up
    }

    private static Laid at(WorldObject object) {
        return object == null ? null : TRAPS.get(Long.valueOf(
                ((long) object.getPlane() << 56) | ((long) object.getX() << 28) | object.getY()));
    }

    /** Router body: one click on an anchor, an armed trap, a sprung trap or a failed trap. */
    public static boolean interact(Player player, WorldObject object, int option) {
        if(Native950HunterProteans.handles(object,option))return Native950HunterProteans.pickup(player,object,option);
        if (!handles(object, option) || !Native950ThievingHunterAssets.ready(player)) return false;
        if (Native950HunterSkills11.handlesObject(object, option)) return Native950HunterSkills11.interactObject(player, object, option); // SKILLS11 hunter
        String name = option(object, option);
        TrapDef anchor = Native950HunterCreatures.forAnchor(object.getId());
        if (anchor != null && at(object) == null)
            return player.getActionManager().setAction(new LayAction(anchor, -1, 0, object));
        Laid laid = at(object);
        if (laid == null) return false;
        if ("Investigate".equalsIgnoreCase(name)) {
            player.sendMessage(laid.owner == player
                    ? "Your " + describe(laid) + " is set and waiting."
                    : "This trap belongs to somebody else.");
            return true;
        }
        if (laid.owner != player) { player.sendMessage("This isn't your trap!"); return true; }
        return player.getActionManager().setAction(new TakeAction(laid, name));
    }

    private static String describe(Laid laid) {
        switch (laid.def.trap) {
            case SNARE: return "bird snare";
            case BOX: return "box trap";
            case TORTLE: return "tortle trap"; // big8 arc
            case MARASAMAW: return "marasamaw plant"; // BIG8P2 dnd
            case MAGIC_BOX: return "magic box"; // SKILLS11 hunter
            case RABBIT_SNARE: return "rabbit snare"; // SKILLS11 hunter
            case DEADFALL: return "deadfall trap";
            case NET: return "net trap";
            default: return "trap";
        }
    }

    // ---------------------------------------------------------------- the world tick

    /**
     * One tick of every laid trap: creatures adjacent to an armed trap spring it, and every
     * trap ages out. Called from {@code Native950World.worldTick()} after the NPC movers.
     */
    public static void tick(List<NPC> npcs) {
        Native950HunterProteans.tick(npcs);
        Native950HunterSkills11.tick(); // SKILLS11 hunter: pitfall chases and pit lifetimes
        Native950HunterSkills15Traps.advance(); // SKILLS15 hunter: trap trigger locs (wiki Box trap: the animal "must go through the animation of entering the trap first")
        if (TRAPS.isEmpty()) return;
        for (Iterator<Map.Entry<Long, Laid>> it = TRAPS.entrySet().iterator(); it.hasNext(); ) {
            Laid laid = it.next().getValue();
            boolean expired = --laid.remaining <= 0;
            if (!expired && laid.owner.isActive() && !laid.owner.hasFinished()) continue;
            restore(laid, false);
            it.remove();
            if (expired) dropCollapsedTool(laid);
            // Box trap: "After a certain amount of time, a box trap will collapse ... The captured
            // creature will be lost if this happens." The reusable tool remains on the floor.
            if (expired && laid.owner.isActive() && !laid.owner.hasFinished())
                laid.owner.sendMessage("The " + describe(laid) + " that you laid has collapsed.");
        }
        if (npcs == null) return;
        for (NPC npc : new ArrayList<NPC>(npcs)) {
            if (npc == null || npc.hasFinished() || npc.isDead() || npc.getIndex() <= 0 || Native950HunterProteans.attempted(npc)) continue;
            Row row = Native950HerbloreHabitat.creature(npc, null, null);
            if (row == null || row.trap == Trap.FALCONRY) continue;
            Laid laid = adjacentTrap(npc, row);
            if (laid != null) { NATURAL = true; try { spring(laid, npc, Native950HerbloreHabitat.creature(npc, laid.owner, laid.def.trap), bound -> ThreadLocalRandom.current().nextInt(bound)); } finally { NATURAL = false; } } // SKILLS15 hunter: a creature walking in plays the trigger loc
        }
    }

    /** Bird snaring / Box trap: unattended traps become ground items; the catch is lost. */
    private static void dropCollapsedTool(Laid laid) {
        if (laid.def.trap != Trap.SNARE && laid.def.trap != Trap.BOX) return;
        World.addGroundItem(new Item(laid.def.trapItem, 1), new WorldTile(laid.tile), laid.owner,
                true, Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
    }

    private static Laid adjacentTrap(NPC npc, Row row) {
        for (Laid laid : TRAPS.values()) {
            row = Native950HerbloreHabitat.creature(npc, laid.owner, laid.def.trap);
            if (row == null || !laid.armed() || laid.tile.getPlane() != npc.getPlane()) continue;
            int reach = Native950LeagueRelics.animalWrangler(laid.owner) ? 4 : SPRING_RADIUS;
            if (Math.abs(laid.tile.getX() - npc.getX()) > reach
                    || Math.abs(laid.tile.getY() - npc.getY()) > reach) continue;
            // SKILLS11 hunter: Magic box - an imp "may be caught, but only when the player is not standing on the trap".
            if (laid.def.trap == Trap.MAGIC_BOX && laid.owner.getX() == laid.tile.getX() && laid.owner.getY() == laid.tile.getY()
                    && laid.owner.getPlane() == laid.tile.getPlane()) continue;
            if (!catchable(laid, row)) continue;
            return laid;
        }
        return null;
    }

    /** A trap only takes a creature its owner is qualified for and whose required bait it holds. */
    static boolean catchable(Laid laid, Row row) {
        if (row == null || laid == null || laid.def.trap != row.trap) return false;
        Player owner = laid.owner;
        if (Native950HunterPenguins.is(row) && !Native950HunterPenguins.unlocked(owner)) return false;
        if (!Native950HunterSkills15Traps.anchorAllows(laid.def, row)) return false; // SKILLS15 hunter: only a rockodile takes a plover bird, and only a plover bird
        if (owner.getSkills().getLevel(Skills.HUNTER) < row.level) return false;
        if (row.summoning > 0 && owner.getSkills().getLevel(Skills.SUMMONING) < row.summoning) return false;
        if (row.baitRequired && !baited(laid, row)) return false;
        if (laid.def.trap == Trap.MARASAMAW && !Native950DndJadinko.catchable(row)) return false; // BIG8P2 dnd: juju-potioned vine blossoms
        return Native950HunterCreatures.supported(row);
    }

    /**
     * Box trap: "The bait disappears after each successful trap." The trap records what it was
     * baited with when it was laid; the bait itself is only spent out of the owner's backpack when
     * the catch succeeds, so a trap that catches nothing costs no bait.
     */
    static boolean baited(Laid laid, Row row) {
        return laid.bait != 0 && baitMatches(row, laid.bait) && laid.owner.getInventory().containsItem(laid.bait, 1);
    }

    /** SKILLS11 hunter: Magic box - "Adding black bead, red bead, white bead or yellow bead as bait ... will increase the catch rate". */
    static final int[] BEADS = {1474, 1470, 1476, 1472};
    static boolean baitMatches(Row row, int bait) {
        if (bait == row.bait) return true;
        if (row.trap != Trap.MAGIC_BOX) return false;
        for (int bead : BEADS) if (bead == bait) return true;
        return false;
    }
    /** The bait of this row the player actually holds (any bead for a magic box), or 0. */
    static int heldBait(Player player, Row row) {
        if (player.getInventory().containsItem(row.bait, 1)) return row.bait;
        if (row.trap == Trap.MAGIC_BOX) for (int bead : BEADS) if (player.getInventory().containsItem(bead, 1)) return bead;
        return 0;
    }

    /**
     * Success chance. The wiki publishes no Hunter catch formula, so the 910 curve's shape is
     * kept (a 35% floor rising two points per level of overshoot) and the one modifier the
     * wiki does publish - preferred bait raising the capture rate by 30% - is applied on top.
     */
    static int catchChance(int hunterLevel, int required, boolean baited) {
        int base = Math.min(90, Math.max(5, 35 + Math.max(0, hunterLevel - required) * 2));
        return Math.min(95, Math.max(5, baited ? (base * BAIT_PERCENT) / 100 : base));
    }

    /**
     * How many of the first reward a catch yields. Only chinchompas and skillchompas scale:
     * "there is a chance of catching multiple in a single trap, up to a maximum of six, with
     * higher levels of Agility giving a better chance" and a guarantee at the creature's own
     * Agility level (Crystal skillchompa (Hunter), Chinchompa (Hunter)). The wiki publishes no
     * curve below the guarantee level, so the chance is scaled linearly to it - declared.
     */
    static int multiCatch(Row row, int agilityLevel, IntUnaryOperator rolls) {
        if (row.multiAgility <= 0 || agilityLevel < 1) return 1;
        if (agilityLevel < row.multiAgility && rolls.applyAsInt(row.multiAgility) >= agilityLevel) return 1;
        return 2 + rolls.applyAsInt(5);
    }

    static void spring(Laid laid, NPC npc, Row row, IntUnaryOperator rolls) {
        if (npc != null && Native950HerbloreHabitat.parent(npc.getId()) && (laid == null || !laid.armed() || row == null || row != Native950HerbloreHabitat.creature(npc,laid.owner,laid.def.trap) || !catchable(laid,row) || !World.containsNPC(npc) || !laid.tile.withinDistance(npc,Native950LeagueRelics.animalWrangler(laid.owner)?4:SPRING_RADIUS))) return;
        int level = Native950HunterBoosts.effectiveLevel(laid.owner);
        boolean bait = baited(laid, row);
        // Ring of Vitur and the trapper outfits add their published success percentage (Native950HunterBoosts).
        boolean caught = Native950LeagueRelics.hunterGuaranteed(laid.owner, laid.def.trap == Trap.MARASAMAW)
                || rolls.applyAsInt(100) < Math.min(95, catchChance(level, row.level, bait) + Native950HunterBoosts.successBonus(laid.owner));
        if (!caught) {
            // Box trap: "Sometimes, the box trap may be triggered, but the animal is not trapped."
            laid.owner.sendMessage("This trap has been triggered by something.");
            if (Native950HunterBoosts.catalystResets(laid.owner, laid.def.trap)) {
                laid.caught = null;
                laid.remaining = LIFETIME_TICKS;
                // Failure has not morphed the armed object yet. Keep that same trap and tool in place.
                laid.owner.sendMessage("Your Catalyst fragment automatically resets your " + describe(laid) + ".");
                return;
            }
            // A failed deadfall's collapsed morph (19219/28938) publishes no menu at all in 950,
            // so it would strand the player's single deadfall: put the boulder back instead.
            if (Native950HunterCreatures.clearable(laid.def.failed)) triggerMorph(laid, laid.def.failed); // SKILLS15 hunter: fail trigger loc first
            else restore(laid, true);
            return;
        }
        if (bait) Native950Skilling.exchange(laid.owner, new Item[]{new Item(laid.bait, 1)}, new Item[0]);
        laid.caught = row;
        triggerMorph(laid, row.caught != -1 ? row.caught : laid.def.caught); // SKILLS15 hunter: catch trigger loc first
        // Box trap: "It looks like there is something caught inside."
        laid.owner.sendMessage("It looks like there is something caught inside your " + describe(laid) + ".");
        if (!Native950HerbloreHabitat.captured(npc, RESPAWN_TICKS)) Native950World.getInstance().respawnCapturedCreature(npc, RESPAWN_TICKS);
    }

    // ---------------------------------------------------------------- SKILLS11 hunter: rabbit snaring

    /** The owner's armed rabbit snare on or next to this tile (a flushed rabbit runs into a snare "in front of" a burrow). */
    static Laid armedSnareNear(Player owner, WorldTile tile) {
        for (Laid laid : TRAPS.values())
            if (laid.owner == owner && laid.def.trap == Trap.RABBIT_SNARE && laid.armed() && laid.tile.getPlane() == tile.getPlane()
                    && Math.abs(laid.tile.getX() - tile.getX()) <= (Native950LeagueRelics.animalWrangler(owner) ? 4 : SPRING_RADIUS)
                    && Math.abs(laid.tile.getY() - tile.getY()) <= (Native950LeagueRelics.animalWrangler(owner) ? 4 : SPRING_RADIUS))
                return laid;
        return null;
    }

    /** A flushed rabbit reaches a snare: caught (Check morph) or it breaks the snare (Broken snare morph). */
    static void snareRabbit(Laid laid, Row row, boolean caught) {
        if (!caught) {
            laid.owner.sendMessage("The rabbit breaks free of your snare.");
            morph(laid, laid.def.failed);
            return;
        }
        laid.caught = row;
        morph(laid, row.caught);
        laid.owner.sendMessage("It looks like there is something caught in your " + describe(laid) + ".");
    }

    // ---------------------------------------------------------------- world mutation

    /** SKILLS15 hunter: set by the world tick's natural spring; a direct spring (tests, proteans) keeps the immediate morph. */
    private static boolean NATURAL;
    private static void triggerMorph(Laid laid, int objectId) { laid.currentId = objectId; if (!NATURAL || !Native950HunterSkills15Traps.begin(laid, objectId)) morph(laid, objectId); }
    private static void morph(Laid laid, int objectId) {
        // Region.spawnObject replaces the occupied slot. Removing a map anchor first would
        // make Region restore that removed original instead of publishing the requested morph.
        laid.currentId = objectId;
        World.spawnObject(new WorldObject(objectId, laid.type, laid.rotation, laid.tile));
    }

    /** Remove the trap from the world: item traps vanish, anchored traps become their anchor again. */
    private static void restore(Laid laid, boolean removeFromRegister) {
        int shown = Native950HunterSkills15Traps.cancel(laid); if (shown >= 0 && laid.def.anchor == 0) World.removeObject(new WorldObject(shown, laid.type, laid.rotation, laid.tile)); // SKILLS15 hunter: a trap leaving mid-trigger
        if (laid.def.anchor != 0)
            World.spawnObject(new WorldObject(laid.def.anchor, laid.type, laid.rotation, laid.tile));
        else World.removeObject(new WorldObject(laid.currentId, laid.type, laid.rotation, laid.tile));
        if (removeFromRegister) TRAPS.remove(Long.valueOf(key(laid.tile)));
    }

    // ---------------------------------------------------------------- materials

    /**
     * The bait a freshly laid trap is charged with: the highest-level creature of this trap
     * kind the player may catch decides it, so a required bait is always spent on the
     * creature that needs it and an optional bait is only spent when the player carries one.
     */
    static int chooseBait(Player player, Trap trap) {
        Row best = null;
        for (Row row : Native950HunterCreatures.catchableBy(trap)) {
            if (row.bait == 0 || player.getSkills().getLevel(Skills.HUNTER) < row.level) continue;
            if (row.summoning > 0 && player.getSkills().getLevel(Skills.SUMMONING) < row.summoning) continue;
            if (heldBait(player, row) == 0) continue; // SKILLS11 hunter: any bead baits a magic box
            if (best == null || row.level > best.level) best = row;
        }
        return best == null ? 0 : heldBait(player, best);
    }

    /** Anchored traps consume their materials instead of a trap item. */
    private static Item[] materials(Player player, TrapDef def) {
        if (def.trap == Trap.DEADFALL) {
            int log = log(player);
            return log == 0 ? null : new Item[]{new Item(log, 1)};
        }
        if (def.trap == Trap.NET) return new Item[]{new Item(ROPE, 1), new Item(SMALL_NET, 1)};
        return new Item[0];
    }

    /** "any log (lower level logs will be used first)" - Deadfall trapping. */
    static int log(Player player) {
        if (player.getInventory().containsItem(14834, 1)) return 14834; // Wiki: driftwood substitutes for logs in Hunter.
        int best = 0, bestLevel = Integer.MAX_VALUE;
        for (com.rs.game.player.actions.firemaking.defs.Log log : com.rs.game.player.actions.firemaking.defs.Log.values()) {
            if (log.getExperience() <= 0 || !player.getInventory().containsItem(log.getLogId(), 1)) continue;
            if (log.getLevel() < bestLevel) { bestLevel = log.getLevel(); best = log.getLogId(); }
        }
        return best;
    }

    private static String missingMaterials(Player player, TrapDef def) {
        if (def.trap == Trap.DEADFALL) {
            if (!Native950Toolbelt.has(player, KNIFE) && !player.getInventory().containsItem(KNIFE, 1))
                return "You need a knife to carve a deadfall trap.";
            if (log(player) == 0) return "You need a log to prop up the deadfall trap.";
            return null;
        }
        if (def.trap == Trap.NET) {
            if (!player.getInventory().containsItem(ROPE, 1) || !player.getInventory().containsItem(SMALL_NET, 1))
                return "You need a rope and a small fishing net in your backpack to set a net trap.";
            return null;
        }
        return null;
    }

    // ---------------------------------------------------------------- actions

    /** Lay a trap item on the tile under the player, or build one on an anchor object. */
    static final class LayAction extends Action {
        private final TrapDef def;
        private final int slot, itemId;
        private final WorldObject anchor;
        private final FloorItem ground;
        private WorldTile origin;
        private Object controller;
        private boolean resolved;
        LayAction(TrapDef def, int slot, int itemId, WorldObject anchor) {
            this(def, slot, itemId, anchor, null);
        }
        LayAction(TrapDef def, int slot, int itemId, WorldObject anchor, FloorItem ground) {
            this.def = def; this.slot = slot; this.itemId = itemId; this.anchor = anchor; this.ground = ground;
        }
        @Override public boolean start(Player player) {
            origin = new WorldTile(player);
            controller = player.getControlerManager().getControler();
            if (!process(player)) return false;
            player.setNextAnimation(new Animation(def.layAnim));
            player.sendMessage("You begin setting up the trap.");
            setActionDelay(player, Native950HunterCape.useInstant(player, def.trap) ? 0 : 3); // Activation tick + instant placement tick = two ticks total
            return true;
        }
        @Override public boolean process(Player player) {
            if (resolved || !Native950ThievingHunterAssets.ready(player, origin, controller)
                    || !Native950HunterCreatures.supported(def) || Native950Thieving.underCombat(player)) return false;
            int level = Native950HunterPenguins.anchorLevel(def.anchor, layLevel(def.trap));
            if ((def.anchor == 43462 || def.anchor == 43483) && !Native950HunterPenguins.unlocked(player)) { player.sendMessage("You must complete Hunt for Red Raktuber to hunt here."); return false; }
            if (player.getSkills().getLevel(Skills.HUNTER) < level) {
                player.sendMessage("You need a Hunter level of " + level + " to set up this trap."); return false;
            }
            int maximum = Native950HunterCreatures.maximumTraps(def.trap, player.getSkills().getLevel(Skills.HUNTER))
                    + (def.trap.single() ? 0 : Native950HunterBoosts.extraTraps(player)); // volcanic trapper outfit
            if (laidCount(player, def.trap) >= maximum) {
                player.sendMessage("You cannot place more than " + maximum + " of these traps at once."); return false;
            }
            if (anchor != null) {
                if (World.getObjectWithId(anchor, anchor.getId()) != anchor || at(anchor) != null) return false;
                String missing = missingMaterials(player, def);
                if (missing != null) { player.sendMessage(missing); return false; }
                return true;
            }
            if (ground != null) {
                if (!ground.getTile().matches(player) || ground.getId() != itemId || ground.getAmount() != 1
                        || ground.getAttributes() != null || ground.getCharges() != 0 || ground.getInventionData() != null
                        || !Native950GroundPickup.mayTake(player, ground)
                        || !player.getControlerManager().canTakeItem(ground)
                        || !Native950QuestHooks.canTake(player, ground)
                        || !World.getRegion(ground.getTile().getRegionId()).getGroundItemsSafe().stream().anyMatch(i -> i == ground)) return false;
            } else if (player.getInventory().getItem(slot) == null || player.getInventory().getItem(slot).getId() != itemId) return false;
            WorldTile tile = new WorldTile(player);
            if (at(tile) != null || World.getObjectWithSlot(tile, Region.OBJECT_SLOT_FLOOR) != null) {
                player.sendMessage("You cannot place a trap here."); return false;
            }
            return true;
        }
        @Override public int processWithDelay(Player player) {
            if (!process(player)) return -1;
            WorldTile tile = anchor != null ? new WorldTile(anchor.getX(), anchor.getY(), anchor.getPlane()) : new WorldTile(player);
            int type = anchor != null ? anchor.getType() : 10;
            int rotation = anchor != null ? anchor.getRotation() : 0;
            int bait = chooseBait(player, def.trap);
            List<Item> consumed = new ArrayList<Item>();
            if (anchor != null) {
                Item[] materials = materials(player, def);
                if (materials == null) return -1;
                Collections.addAll(consumed, materials);
            } else if (ground == null) consumed.add(new Item(itemId, 1));
            // The bait is recorded, not spent: it "disappears after each successful trap" (Box trap).
            Item[] costs = consumed.toArray(new Item[consumed.size()]);
            if (ground == null && (!Native950Skilling.canExchange(player, costs, new Item[0])
                    || !Native950Skilling.exchange(player, costs, new Item[0]))) return -1;
            resolved = true;
            if (ground != null) World.getRegion(ground.getTile().getRegionId()).getGroundItemsSafe().removeIf(i -> i == ground);
            World.spawnObject(new WorldObject(def.laid, type, rotation, tile));
            TRAPS.put(Long.valueOf(key(tile)), new Laid(player, def, tile, type, rotation, bait, def.laid));
            if (anchor == null) stepAside(player);
            player.sendMessage(bait == 0 ? "You set up the trap." : "You set up the trap and bait it.");
            return -1;
        }
        @Override public void stop(Player player) {
            if (!resolved) player.setNextAnimation(new Animation(-1));
            setActionDelay(player, 1);
        }
        private void stepAside(Player player) {
            if (!player.addWalkSteps(player.getX() - 1, player.getY(), 1))
                if (!player.addWalkSteps(player.getX() + 1, player.getY(), 1))
                    if (!player.addWalkSteps(player.getX(), player.getY() + 1, 1))
                        player.addWalkSteps(player.getX(), player.getY() - 1, 1);
        }
    }

    /** Check a sprung trap, dismantle an armed one, or reset a failed one. */
    static final class TakeAction extends Action {
        private final Laid laid;
        private final String option;
        private final IntUnaryOperator rolls;
        private WorldTile origin;
        private Object controller;
        private boolean resolved;
        private Item[] reward;
        private boolean doubled;
        private boolean habitat; private Row expectedCatch; private WorldObject physical; private int physicalId,physicalRotation;
        TakeAction(Laid laid, String option) { this(laid, option, bound -> ThreadLocalRandom.current().nextInt(bound)); }
        TakeAction(Laid laid, String option, IntUnaryOperator rolls) {
            this.laid = laid; this.option = option; this.rolls = rolls;
        }
        private boolean reset() { return "Reset".equalsIgnoreCase(option) || "Rebuild".equalsIgnoreCase(option); }
        @Override public boolean start(Player player) {
            origin = new WorldTile(player);
            controller = player.getControlerManager().getControler();
            habitat = Native950HerbloreHabitat.isHabitat(laid.caught); expectedCatch=laid.caught;
            physical=World.getObjectWithType(laid.tile,laid.type); if(physical!=null){physicalId=physical.getId();physicalRotation=physical.getRotation();}
            if (!process(player)) return false;
            player.setNextAnimation(new Animation(reset() ? laid.def.layAnim : laid.def.takeAnim));
            setActionDelay(player, reset() && Native950HunterCape.useInstant(player, laid.def.trap) ? 0 : 2);
            return true;
        }
        @Override public boolean process(Player player) {
            if (resolved || habitat && !physicalCurrent() || laid.owner != player || at(laid.tile) != laid
                    || !Native950ThievingHunterAssets.ready(player, origin, controller)
                    || Native950Thieving.underCombat(player)) return false;
            if (reset()) return true;
            // Box trap (11 October 2021): collecting an animal requires two empty slots,
            // including when its stackable loot would otherwise fit an existing stack.
            if (laid.def.trap == Trap.BOX && laid.caught != null && player.getInventory().getFreeSlots() < 2) {
                player.sendMessage("You need at least two free backpack slots to collect this catch.");
                return false;
            }
            Item[] produced = produced();
            return habitat ? Native950Skilling.containers(player)!=null && Native950Skilling.containers(player).canReceiveItems(produced) : Native950HunterPenguins.is(laid.caught) ? Native950HunterPenguins.deliver(player,laid,produced,false) : produced.length == 0 || Native950Skilling.canGiveItems(player, produced);
        }
        private boolean physicalCurrent(){return laid.caught==expectedCatch&&physical!=null&&physical.getId()==physicalId&&physical.getRotation()==physicalRotation&&physical.getType()==laid.type&&physical.matches(laid.tile)&&World.getObjectWithType(laid.tile,laid.type)==physical;}
        private boolean deliverHabitat(Player p,Item[] items){return Native950QuestExchange.exchange(p,new Item[0],items,()->laid.currentId,()->p.getActionManager().getAction()==this&&process(p)&&physicalCurrent(),()->{});}
        /** Rolled once so the room check and the payout are always the same items. */
        private Item[] produced() {
            if (reward != null) return reward;
            List<Item> out = new ArrayList<Item>();
            if (laid.caught != null) {
                boolean first = true;
                for (Reward reward : laid.caught.rewards) {
                    Item item = Native950HunterPenguins.is(laid.caught) ? Native950HunterPenguins.reward(rolls) : reward.roll(rolls);
                    if (first) {
                        first = false;
                        int multiplier = multiCatch(laid.caught, laid.owner.getSkills().getLevel(Skills.AGILITY), rolls);
                        if (multiplier > 1) item = new Item(item.getId(), item.getAmount() * multiplier);
                    }
                    out.add(item);
                }
                Item farmAnimal = Native950PofDrops.hunterCatch(laid.owner, laid.caught.name); if (farmAnimal != null) out.add(farmAnimal); // BIG8 pof: 1/1,500 unchecked chinchompa
                out.addAll(Native950HunterSkills15Traps.extraLoot(laid.caught, rolls)); // SKILLS15 hunter: yellow salamander loot (wiki Yellow salamander Loot)
                // Volcanic trapper outfit: "10% chance of double loot (experience is also awarded for the extra catch)".
                if (Native950HunterBoosts.doubleLoot(laid.owner, rolls.applyAsInt(100))) {
                    doubled = true;
                    for (Reward reward : laid.caught.rewards) out.add(Native950HunterPenguins.is(laid.caught) ? Native950HunterPenguins.reward(rolls) : reward.roll(rolls));
                }
                if (Native950LeagueRelics.animalWrangler(laid.owner)) {
                    for (int i = 0; i < out.size(); i++) out.set(i, new Item(out.get(i).getId(), out.get(i).getAmount() * 5));
                }
            }
            // SKILLS11 hunter: a caught imp turns the magic box itself into the Imp-in-a-box (2) (wiki "Magic box").
            if (laid.def.trapItem != 0 && !(laid.def.trap == Trap.MAGIC_BOX && laid.caught != null)) out.add(new Item(laid.def.trapItem, 1));
            // Net trapping: "your small fishing net and rope will appear on the ground, which you
            // must pick up" - they come straight back to the backpack here. A deadfall's log is
            // spent propping the boulder up and is not returned.
            else if (laid.def.trap == Trap.NET) { out.add(new Item(ROPE, 1)); out.add(new Item(SMALL_NET, 1)); }
            return reward = out.toArray(new Item[out.size()]);
        }
        @Override public int processWithDelay(Player player) {
            if (!process(player)) return -1;
            if (reset()) {
                resolved = true;
                laid.caught = null;
                laid.remaining = LIFETIME_TICKS;
                morph(laid, laid.def.laid);
                player.sendMessage("You reset the trap.");
                return -1;
            }
            Item[] produced = produced();
            if (Native950LeagueRelics.wranglerBank(player) && laid.caught != null) {
                List<Item> hands = new ArrayList<Item>();
                boolean sent = false;
                for (Item item : produced) {
                    if (item.getId() == laid.def.trapItem || item.getId() == ROPE || item.getId() == SMALL_NET) hands.add(item);
                    else { Native950LeagueRelics.bank(player, item); sent = true; }
                }
                if (sent) player.sendMessage("The hunter loot is sent to your bank.");
                produced = hands.toArray(new Item[hands.size()]);
            }
            // The trap is only taken apart once its whole reward has been accepted.
            if (produced.length > 0 && !(habitat ? deliverHabitat(player,produced) : Native950HunterPenguins.is(laid.caught) ? Native950HunterPenguins.deliver(player,laid,produced,true) : Native950Skilling.giveItems(player, produced))) {
                player.sendMessage("You do not have enough space to collect that.");
                return habitat && player.getActionManager().getAction()!=null && player.getActionManager().getAction()!=this ? 0 : -1;
            }
            resolved = true;
            Row caught = laid.caught;
            restore(laid, true);
            if (caught != null) {
                Native950AchievementHunter.collected(player,caught,laid.tile);
                Native950HunterBoosts.award(player, caught.xp * (doubled ? 2 : 1));
                Native950Urns.fill(player, Skills.HUNTER, caught.level, caught.xp * (doubled ? 2 : 1)); // urns: base XP
                player.addCreaturesCaught();
                Native950LeaguesGlobal.hunted(player);
                Native950LeaguesGlobal.salamander(player, caught.name);
                Native950DivinationBuffs.shard(player, Native950DivinationMemorial.Engram.SWORD_OF_EDICTS); // SKILLS11P2 divination: Decree of Mortality
                Native950LeagueRelics.wranglerBonus(player, "hunter");
                player.sendMessage("You catch a " + caught.name.toLowerCase(Locale.ROOT) + ".");
                if (Native950HunterSkills15Traps.released(caught)) player.sendMessage("You release the yellow salamander."); // SKILLS15 hunter: wiki "immediately released upon being caught" (APPROX wording)
                if (laid.def.trap == Trap.TORTLE) Native950ArcGathering.tortleFind(player); // big8 arc: chimes/taijitu in the sand
                if (laid.def.trap == Trap.MARASAMAW) Native950DndJadinko.caught(player, caught.name); // BIG8P2 dnd: Jadinko hunting
            } else player.sendMessage("You dismantle the trap.");
            return -1;
        }
        @Override public void stop(Player player) {
            if (!resolved) player.setNextAnimation(new Animation(-1));
            setActionDelay(player, 1);
        }
    }
}

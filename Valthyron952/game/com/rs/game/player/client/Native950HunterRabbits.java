package com.rs.game.player.client;

import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11 hunter: Rabbit snaring (RS3 wiki "Rabbit snaring", "White rabbit").
 *
 * <p>Wiki: "Rabbit snaring is a Hunter technique requiring level 27 Hunter. Players must have either a teasing stick or at
 * least one ferret in the backpack ... Place a rabbit snare in front of the rabbit burrows. Then flush a rabbit burrow with
 * either a teasing stick to flush out a single rabbit out of another burrow or a ferret to flush out multiple rabbits from
 * each of the burrows. From the successful snare, a hunter obtains bones, raw rabbit, and ... a rabbit foot" (144 XP).
 * "Six rabbit burrows are arranged in a circle pattern."
 *
 * <p>Success (the page's Hunter success calculator, applied with the skilling success function
 * {@link Native950HunterChance}): catching a rabbit low 56 / high 368, retrieving the ferret low 192 / high 256.
 * The snares themselves are ordinary item traps of {@link Native950HunterTraps} (Lay / Check / Dismantle / Investigate).
 *
 * <p>APPROX (wiki silent): a rabbit that escapes a snare leaves it as the cache's Broken snare; the rabbit's run
 * (spotanims 943-946) is not drawn; smoking the snare (57/379) is not offered because the port has no trap smoking.
 * The Havenhythe jackalope row (32 / 202) needs the Havenhythe burrows, which this cache does not place, so it is not built.
 */
public final class Native950HunterRabbits {
    static final int BURROW = 19337, TEASING_STICK = 10029, FERRET = 10092, RING_RADIUS = 10;
    static final int RABBIT_LOW = 56, RABBIT_HIGH = 368, FERRET_LOW = 192, FERRET_HIGH = 256;
    static IntUnaryOperator rolls = bound -> ThreadLocalRandom.current().nextInt(bound);

    private Native950HunterRabbits() { }

    static Row row() {
        for (Row r : Native950HunterCreatures.rows()) if (r.trap == Trap.RABBIT_SNARE) return r;
        return null;
    }

    public static boolean handlesObject(WorldObject object, int option) {
        return object != null && object.getId() == BURROW && option == 1 && Native950HunterAssets.verified("object", BURROW);
    }

    /**
     * The other burrows of the flushed burrow's ring: the placed Rabbit burrows linked to it through neighbours no more than
     * {@link #RING_RADIUS} tiles apart (the Piscatoris rings are three groups of six, well apart from each other).
     */
    static List<WorldObject> ring(WorldObject flushed) {
        List<WorldObject> all = new ArrayList<WorldObject>();
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            int region = (((flushed.getX() >> 6) + dx) << 8) | ((flushed.getY() >> 6) + dy);
            Region r = World.getRegion(region, true);
            if (r == null || r.getAllObjects() == null) continue;
            for (WorldObject o : r.getAllObjects()) if (o.getId() == BURROW && o.getPlane() == flushed.getPlane() && !all.contains(o)) all.add(o);
        }
        List<WorldObject> group = new ArrayList<WorldObject>();
        for (WorldObject o : all) if (o.getX() == flushed.getX() && o.getY() == flushed.getY()) group.add(o);
        if (group.isEmpty()) group.add(flushed);
        for (int i = 0; i < group.size(); i++) {
            WorldObject at = group.get(i);
            for (WorldObject o : all)
                if (!group.contains(o) && Math.abs(o.getX() - at.getX()) <= RING_RADIUS && Math.abs(o.getY() - at.getY()) <= RING_RADIUS) group.add(o);
        }
        group.remove(0);
        return group;
    }

    /** Flush: a teasing stick sends one rabbit out of another burrow; a ferret one out of every other burrow. */
    public static boolean flush(Player p, WorldObject burrow, int option) {
        if (!handlesObject(burrow, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        Row row = row();
        if (row == null) return false;
        if (p.getSkills().getLevel(Skills.HUNTER) < row.level) { p.sendMessage("You need a Hunter level of " + row.level + " to catch rabbits."); return false; }
        boolean ferret = p.getInventory().containsItem(FERRET, 1);
        if (!ferret && !p.getInventory().containsItem(TEASING_STICK, 1)) { p.sendMessage("You need a teasing stick or a ferret to flush the rabbits out."); return false; }
        List<WorldObject> ring = ring(burrow);
        if (ring.isEmpty()) return false;
        p.setNextAnimation(new com.rs.game.Animation(5208));
        List<WorldObject> exits = new ArrayList<WorldObject>();
        if (ferret) {
            exits.addAll(ring);
            p.sendMessage("You send your ferret into the burrow.");
            if (!Native950HunterChance.roll(p, FERRET_LOW, FERRET_HIGH, rolls)) {
                Native950Skilling.exchange(p, new Item[]{new Item(FERRET, 1)}, new Item[0]);
                p.sendMessage("Your ferret runs off.");
            }
        } else {
            exits.add(ring.get(rolls.applyAsInt(ring.size())));
            p.sendMessage("You poke the teasing stick into the burrow.");
        }
        for (WorldObject exit : exits) {
            Native950HunterTraps.Laid snare = Native950HunterTraps.armedSnareNear(p, new WorldTile(exit.getX(), exit.getY(), exit.getPlane()));
            if (snare == null) continue;
            Native950HunterTraps.snareRabbit(snare, row, Native950HunterChance.roll(p, RABBIT_LOW, RABBIT_HIGH, rolls));
        }
        return true;
    }
}

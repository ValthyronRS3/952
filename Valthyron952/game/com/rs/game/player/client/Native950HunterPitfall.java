package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11 hunter: Pitfall trapping (RS3 wiki "Pitfall trapping", "Spined larupia", "Horned graahk", "Sabre-toothed kyatt",
 * "Teasing stick").
 *
 * <p>Wiki: "Pitfall trapping is a Hunter technique requiring 31 Hunter. It involves building a pit, using logs and a knife
 * (tool belt will work) ... Build the pitfall trap, then tease the relevant monster with a teasing stick. Now run back to
 * the pit and jump over it. ... Since creatures will not jump the same pit twice in a row, you must move to another nearby
 * hotspot ... The pitfall trap will collapse after a certain amount of time. ... tattered furs ... perfect fur approximately
 * one-fourth of the time." Creatures: spined larupia 31 / 165 XP (Feldip), horned graahk 41 / 231 (Karamja), sabre-toothed
 * kyatt 55 / 315 (Rellekka); each pays big bones and either the tatty or the perfect fur (never both).
 *
 * <p>The pits are the real 950 scenery: 2x2 multilocs 19253-19268, each driven by its own varbit (3128-3143) whose value
 * picks 0 = Pit [Trap] (19227), 1 = Spiked pit [Jump, Dismantle] (19228), 2 = Collapsed trap (19229, no menu), 3 = the
 * area's Collapsed trap [Dismantle] with the creature in it (kyatt 19233, larupia 19232, graahk 19231). The varbit is set for
 * the pit's owner only, exactly like a retail personal pit.
 *
 * <p>APPROX (wiki silent): the fall chance is not published, so the port's box-trap curve (35% floor, +2 per level over the
 * requirement, worn Hunter boosts added) is used; the pit collapses after {@link #LIFETIME_TICKS}; a teased creature follows
 * the player for {@link #CHASE_TICKS} and must be within {@link #JUMP_RANGE} tiles when the player jumps.
 * SKILLS11P2 hunter: the teased creature now fights back ({@link Native950HunterProvoked}, the shared provoked-creature
 * capability): "They will however become aggressive after being teased and attack the player" (Spined larupia / Sabre-toothed
 * kyatt pages), "The creature will often jump over the pit and attack you" (Pitfall trapping). Teasing provokes it; it is
 * calmed while the player jumps; if it jumps over the pit it attacks again once the jump has landed (2 ticks) and the chase
 * goes on, so it can be led to another pit; if it falls in it stops. The player can never hit it back ("cannot be attacked").
 */
public final class Native950HunterPitfall {
    static final int LOGS = 1511, KNIFE = 946, TEASING_STICK = 10029, BIG_BONES = 532;
    static final int EMPTY = 0, SPIKED = 1, COLLAPSED = 2, CAUGHT = 3;
    static final int LIFETIME_TICKS = 500, COLLAPSE_TICKS = 5, CHASE_TICKS = 100, JUMP_RANGE = 8, RESPAWN_TICKS = 100;

    /** One huntable creature with its pits. */
    static final class Beast {
        final String name; final int npcId, level; final double xp; final int tatty, perfect, firstPit, lastPit;
        Beast(String name, int npcId, int level, double xp, int tatty, int perfect, int firstPit, int lastPit) {
            this.name = name; this.npcId = npcId; this.level = level; this.xp = xp; this.tatty = tatty; this.perfect = perfect;
            this.firstPit = firstPit; this.lastPit = lastPit;
        }
    }
    /** Wiki Pitfall trapping table + creature pages; pit ids by area from the 950 map (Rellekka/Feldip/Karamja). */
    static final Beast[] BEASTS = {
            new Beast("Spined larupia", 5104, 31, 165, 10093, 10095, 19259, 19263),
            new Beast("Horned graahk", 5105, 41, 231, 10097, 10099, 19264, 19268),
            new Beast("Sabre-toothed kyatt", 5103, 55, 315, 10101, 10103, 19253, 19258),
    };

    static final class Pit {
        final int objectId, varbit; final Beast beast; final WorldTile tile;
        Player owner; int value, remaining; NPC jumpedBy;
        Pit(int objectId, int varbit, Beast beast, WorldTile tile) { this.objectId = objectId; this.varbit = varbit; this.beast = beast; this.tile = tile; }
    }
    static final class Chase { final Player player; final Beast beast; final int wander; int remaining = CHASE_TICKS; Chase(Player p, Beast b, int w) { player = p; beast = b; wander = w; } }

    private static final Map<Integer, Pit> PITS = new LinkedHashMap<Integer, Pit>();
    private static final Map<NPC, Chase> CHASES = new HashMap<NPC, Chase>();
    static IntUnaryOperator rolls = bound -> ThreadLocalRandom.current().nextInt(bound);

    private Native950HunterPitfall() { }

    static Beast beastForPit(int objectId) {
        for (Beast b : BEASTS) if (objectId >= b.firstPit && objectId <= b.lastPit) return b;
        return null;
    }
    static Beast beastForNpc(int npcId) {
        for (Beast b : BEASTS) if (b.npcId == npcId) return b;
        return null;
    }

    static boolean isPit(WorldObject o) {
        if (o == null || beastForPit(o.getId()) == null) return false;
        try { return o.getDefinitions().configFileId >= 3128 && o.getDefinitions().configFileId <= 3143; }
        catch (RuntimeException e) { return false; }
    }

    static Pit pit(WorldObject o) {
        int varbit = o.getDefinitions().configFileId;
        Pit p = PITS.get(varbit);
        if (p == null) { p = new Pit(o.getId(), varbit, beastForPit(o.getId()), new WorldTile(o.getX(), o.getY(), o.getPlane())); PITS.put(varbit, p); }
        return p;
    }
    static Pit pitByVarbit(int varbit) { return PITS.get(varbit); }
    static Chase chase(NPC npc) { return CHASES.get(npc); }
    static void forget() { PITS.clear(); CHASES.clear(); }

    /** Router term: option 3 Trap, 1 Jump, 2 Dismantle on a pit multiloc. */
    public static boolean handlesObject(WorldObject o, int option) { return isPit(o) && option >= 1 && option <= 3; }

    /** Router term: Tease (option 1) on a pitfall creature. */
    public static boolean handlesNpc(NPC npc, int option) {
        return npc != null && option == 1 && beastForNpc(npc.getId()) != null && "Tease".equalsIgnoreCase(npc.getNative950MenuOption(option));
    }

    static void publish(Player p, Pit pit, int value) {
        pit.value = value;
        p.getVarsManager().setVarBit(pit.varbit, value);
        if (p.getRealChannel() != null && p.getRealChannel().isActive())
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitSmall(pit.varbit, value));
    }

    public static boolean object(Player p, WorldObject o, int option) {
        if (!handlesObject(o, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        Pit pit = pit(o);
        if (pit.owner != null && pit.owner != p && pit.value != EMPTY) { p.sendMessage("Someone else is using that pit."); return true; }
        if (option == 3) return build(p, pit);
        if (option == 1) return jump(p, pit);
        return dismantle(p, pit);
    }

    /** Trap: logs + knife (tool belt counts) turn the pit into a spiked pit. */
    static boolean build(Player p, Pit pit) {
        if (pit.value != EMPTY) return false;
        if (p.getSkills().getLevel(Skills.HUNTER) < BEASTS[0].level) { p.sendMessage("You need a Hunter level of " + BEASTS[0].level + " to set a pitfall trap."); return false; }
        if (!Native950Toolbelt.has(p, KNIFE) && !p.getInventory().containsItem(KNIFE, 1)) { p.sendMessage("You need a knife to set up a pitfall trap."); return false; }
        if (!p.getInventory().containsItem(LOGS, 1)) { p.sendMessage("You need some logs to set up a pitfall trap."); return false; }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(LOGS, 1)}, new Item[0])) return false;
        pit.owner = p; pit.remaining = LIFETIME_TICKS; pit.jumpedBy = null;
        p.setNextAnimation(new com.rs.game.Animation(5208));
        publish(p, pit, SPIKED);
        p.sendMessage("You set up a pitfall trap.");
        return true;
    }

    /** Tease: needs the teasing stick in the backpack and the creature's level. */
    public static boolean tease(Player p, NPC npc, int option) {
        if (!handlesNpc(npc, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        Beast b = beastForNpc(npc.getId());
        if (p.getSkills().getLevel(Skills.HUNTER) < b.level) { p.sendMessage("You need a Hunter level of " + b.level + " to hunt the " + b.name.toLowerCase(Locale.ROOT) + "."); return false; }
        if (!p.getInventory().containsItem(TEASING_STICK, 1)) { p.sendMessage("You need a teasing stick to tease the " + b.name.toLowerCase(Locale.ROOT) + "."); return false; }
        Chase existing = CHASES.get(npc);
        if (existing != null && existing.player != p) { p.sendMessage("Someone else is being chased by that."); return false; }
        for (Iterator<Map.Entry<NPC, Chase>> it = CHASES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<NPC, Chase> e = it.next();
            if (e.getValue().player == p && e.getKey() != npc) { release(e.getKey(), e.getValue()); it.remove(); }
        }
        CHASES.put(npc, new Chase(p, b, existing != null ? existing.wander : npc.getNative950Wander()));
        npc.setNative950Wander(0); // it stops roaming and follows its teaser
        npc.setNextFaceEntity(p);
        p.setNextFaceEntity(npc);
        p.sendMessage("You tease the " + b.name.toLowerCase(Locale.ROOT) + ". It looks angry!");
        Native950HunterProvoked.provoke(p, npc); // SKILLS11P2 hunter: it attacks its teaser (a refusal just leaves the chase)
        return true;
    }

    /** The tile across the 2x2 pit from where the player stands. */
    static WorldTile across(Player p, Pit pit) {
        int ox = pit.tile.getX(), oy = pit.tile.getY(), x = p.getX(), y = p.getY();
        if (x < ox) return new WorldTile(ox + 2, Math.max(oy, Math.min(oy + 1, y)), pit.tile.getPlane());
        if (x > ox + 1) return new WorldTile(ox - 1, Math.max(oy, Math.min(oy + 1, y)), pit.tile.getPlane());
        if (y < oy) return new WorldTile(x, oy + 2, pit.tile.getPlane());
        return new WorldTile(x, oy - 1, pit.tile.getPlane());
    }

    /** Jump the spiked pit; a teased creature close behind may fall in. */
    static boolean jump(Player p, Pit pit) {
        if (pit.value != SPIKED || pit.owner != p) return false;
        for (Map.Entry<NPC, Chase> e : CHASES.entrySet()) if (e.getValue().player == p) Native950HunterProvoked.calm(e.getKey()); // SKILLS11P2
        p.setNextWorldTile(across(p, pit));
        p.sendMessage("You jump over the pit.");
        NPC chaser = null; Chase c = null;
        for (Map.Entry<NPC, Chase> e : CHASES.entrySet())
            if (e.getValue().player == p && e.getValue().beast == pit.beast) { chaser = e.getKey(); c = e.getValue(); }
        if (chaser == null || chaser.hasFinished() || chaser.isDead() || !chaser.withinDistance(pit.tile, JUMP_RANGE)) return true;
        if (pit.jumpedBy == chaser) {
            p.sendMessage("The " + c.beast.name.toLowerCase(Locale.ROOT) + " won't fall for the same pit twice.");
            Native950HunterProvoked.provokeLater(p, chaser, 2); // SKILLS11P2: it keeps attacking
            return true;
        }
        int level = Native950HunterBoosts.effectiveLevel(p);
        boolean falls = Native950LeagueRelics.animalWrangler(p) || rolls.applyAsInt(100) < Math.min(95, Native950HunterTraps.catchChance(level, c.beast.level, false) + Native950HunterBoosts.successBonus(p));
        if (!falls) {
            // SKILLS11P2 hunter: "The creature will often jump over the pit and attack you" - the chase goes on.
            pit.jumpedBy = chaser;
            p.sendMessage("The " + c.beast.name.toLowerCase(Locale.ROOT) + " jumps over the pit.");
            Native950HunterProvoked.provokeLater(p, chaser, 2);
            return true;
        }
        CHASES.remove(chaser);
        release(chaser, c);
        publish(p, pit, CAUGHT);
        pit.remaining = LIFETIME_TICKS;
        p.sendMessage("The " + c.beast.name.toLowerCase(Locale.ROOT) + " falls into the pit and is impaled on the spikes.");
        Native950World.getInstance().respawnCapturedCreature(chaser, RESPAWN_TICKS);
        return true;
    }

    /** The fur a catch pays: "perfect fur approximately one-fourth of the time", otherwise the tatty fur. */
    static int fur(Beast b, IntUnaryOperator rolls) { return rolls.applyAsInt(4) == 0 ? b.perfect : b.tatty; }

    static boolean dismantle(Player p, Pit pit) {
        if (pit.owner != p) return false;
        if (pit.value == SPIKED) { publish(p, pit, EMPTY); pit.owner = null; p.sendMessage("You dismantle the pitfall trap."); return true; }
        if (pit.value != CAUGHT) return false;
        Item[] loot = {new Item(BIG_BONES, 1), new Item(fur(pit.beast, rolls), 1)};
        if (!Native950Skilling.canGiveItems(p, loot) || !Native950Skilling.giveItems(p, loot)) { p.sendMessage("You do not have enough space to collect that."); return false; }
        Native950HunterBoosts.award(p, pit.beast.xp);
        Native950Urns.fill(p, Skills.HUNTER, pit.beast.level, pit.beast.xp);
        p.addCreaturesCaught();
        Native950LeaguesGlobal.hunted(p);
        publish(p, pit, EMPTY);
        pit.owner = null; pit.jumpedBy = null;
        p.sendMessage("You've caught a " + pit.beast.name.toLowerCase(Locale.ROOT) + ".");
        return true;
    }

    private static void release(NPC npc, Chase c) {
        if (npc == null) return;
        Native950HunterProvoked.calm(npc); // SKILLS11P2 hunter: a released creature stops attacking
        if (npc.isNative950Movable()) npc.setNative950Wander(c.wander);
        npc.setNextFaceEntity(null);
        npc.resetWalkSteps();
    }

    /** One world tick: chasers follow their teaser, pits age and collapse. */
    static void tick() {
        for (Iterator<Map.Entry<NPC, Chase>> it = CHASES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<NPC, Chase> e = it.next();
            NPC npc = e.getKey(); Chase c = e.getValue();
            if (--c.remaining <= 0 || npc.hasFinished() || npc.isDead() || !c.player.isActive() || c.player.hasFinished()
                    || !npc.withinDistance(c.player, 20)) { release(npc, c); it.remove(); continue; }
            if (!Native950HunterProvoked.engaged(npc, c.player) && !npc.withinDistance(c.player, 1)) { npc.resetWalkSteps(); npc.addWalkSteps(c.player.getX(), c.player.getY(), 2, true); } // SKILLS11P2: combat follows while it attacks
        }
        for (Pit pit : PITS.values()) {
            if (pit.owner == null) continue;
            if (!pit.owner.isActive() || pit.owner.hasFinished()) { pit.owner = null; pit.value = EMPTY; continue; }
            if (--pit.remaining > 0) continue;
            if (pit.value == COLLAPSED) { publish(pit.owner, pit, EMPTY); pit.owner = null; }
            else if (pit.value == SPIKED || pit.value == CAUGHT) {
                publish(pit.owner, pit, COLLAPSED); pit.remaining = COLLAPSE_TICKS;
                pit.owner.sendMessage("Your pitfall trap has collapsed.");
            }
        }
    }

    /** Test/diagnostic: every pit row's object ids are pinned multilocs with the documented transforms. */
    static boolean verifyCacheBindings() {
        for (Beast b : BEASTS) {
            if (!Native950HunterAssets.verified("npc", b.npcId) || !Native950HunterAssets.item(b.tatty) || !Native950HunterAssets.item(b.perfect)) return false;
            for (int id = b.firstPit; id <= b.lastPit; id++) if (!Native950HunterAssets.verified("object", id)) return false;
        }
        return Native950HunterAssets.item(BIG_BONES) && Native950HunterAssets.verified("object", 19227) && Native950HunterAssets.verified("object", 19228);
    }

    static List<Beast> beasts() { return java.util.Arrays.asList(BEASTS); }
}

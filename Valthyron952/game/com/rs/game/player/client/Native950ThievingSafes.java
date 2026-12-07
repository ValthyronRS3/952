package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Rogues' Den wall safes. The separate level62+ Safecracking activity has real950 multiloc-root
 * placements (for example111212 at2574,3305,1 resolves to111233). The earlier whole-world scan
 * searched only visible child ids, so its no-placement conclusion was invalid. That activity still
 * needs its timing, personal cooldown and native cue bindings; it is not routed through this class.
 * This class implements four placements of wall safe7235: published success parameters,
 * the stethoscope variant, floor-spike failure and drop-log loot table.
 *
 * <p>Bound by object id <em>and</em> coordinate so the instance-template copies of the Rogues' Den
 * (x &gt; 11000) and of the Thieves' Guild (object 52306) are never reachable through this path.</p>
 */
public final class Native950ThievingSafes {

    private static final Map<String, Safe> SAFES = new LinkedHashMap<>();
    private static final List<Safe> ROWS = new ArrayList<>();
    /** The generic thieving reach animation; the cache has no separate safecracking sequence bound. */
    private static final int CRACK_ANIMATION = 881;
    /** Wiki "Wall safe" #Strategy: "A stethoscope increases the success rate of cracking the safe." */
    public static final int STETHOSCOPE = 5560;

    static {
        for (String[] r : Native950ThievingAssets.rows("thieving-safes-950.tsv")) {
            Safe s = new Safe(r);
            SAFES.put(key(s.objectId, s.x, s.y, s.plane), s);
            ROWS.add(s);
        }
    }

    private Native950ThievingSafes() {
    }

    private static String key(int id, int x, int y, int plane) {
        return id + ":" + x + ":" + y + ":" + plane;
    }

    public static final class Safe {
        public final String key, lootTable;
        public final int level, low, high, stethoscopeLow, stethoscopeHigh;
        public final int attemptTicks, retryTicks, spikePercent, spikeMin, spikeMax;
        public final int objectId, x, y, plane;
        public final double xp;
        Safe(String[] r) {
            key = r[0]; level = Integer.parseInt(r[1]); xp = Double.parseDouble(r[2]);
            low = Integer.parseInt(r[3]); high = Integer.parseInt(r[4]);
            stethoscopeLow = Integer.parseInt(r[5]); stethoscopeHigh = Integer.parseInt(r[6]);
            attemptTicks = Integer.parseInt(r[7]); retryTicks = Integer.parseInt(r[8]);
            spikePercent = Integer.parseInt(r[9]); spikeMin = Integer.parseInt(r[10]);
            spikeMax = Integer.parseInt(r[11]); objectId = Integer.parseInt(r[12]);
            x = Integer.parseInt(r[13]); y = Integer.parseInt(r[14]); plane = Integer.parseInt(r[15]);
            lootTable = r[16];
        }
        public Native950ThievingTables.LootTable loot() { return Native950ThievingTables.loot(lootTable); }
        /** The engine's stat_random chance for this safe, in basis points. */
        public int chance(int thievingLevel, boolean stethoscope) { return chance(thievingLevel, stethoscope, 0.0); }
        /** With the wiki's global Thieving boosts (Ring of Vitur, Magpie) applied as one multiplier. */
        public int chance(int thievingLevel, boolean stethoscope, double boostPercent) {
            return Native950ThievingChance.statRandomBasisPoints(thievingLevel,
                    stethoscope ? stethoscopeLow : low, stethoscope ? stethoscopeHigh : high, boostPercent);
        }
        /** Wiki: the floor spikes deal 20-60 life points. */
        public int spikeDamage(IntUnaryOperator rolls) {
            int span = Math.max(1, spikeMax - spikeMin + 1);
            return spikeMin + (span == 1 ? 0 : rolls.applyAsInt(span));
        }
    }

    /**
     * r6 skillingfix: wiki life points to engine hit points. This engine counts one hit point per TEN life
     * points (Player max = Constitution x 10); the wiki damage figures here are life points. A remainder
     * rounds up with probability remainder/10 through the action's own rolls, so the expected damage is the
     * wiki figure. Private on purpose (round-6 rule: no shared unit helper yet).
     */
    private static int engineHitpointsFromWikiLifePoints(int lifePoints, IntUnaryOperator rolls) {
        if (lifePoints <= 0) return 0;
        int whole = lifePoints / 10, remainder = lifePoints % 10;
        return remainder > 0 && rolls.applyAsInt(10) < remainder ? whole + 1 : whole;
    }

    public static java.util.Collection<Safe> safes() { return Collections.unmodifiableList(ROWS); }

    /** The wiki row for this exact placement, or null. */
    public static Safe safe(WorldObject o) {
        if (o == null) return null;
        return SAFES.get(key(o.getId(), o.getX(), o.getY(), o.getPlane()));
    }

    static boolean isCrackOption(String option) {
        return option != null && option.toLowerCase(java.util.Locale.ROOT).startsWith("crack");
    }

    public static boolean accepts(WorldObject o, int option) {
        Safe safe = safe(o);
        if (safe == null || option < 1 || option > 5 || safe.loot() == null
                || !Native950ThievingAssets.object(o.getId())) return false;
        ObjectDefinitions d = o.getDefinitions();
        return d != null && d.loaded && d.options != null && option <= d.options.length
                && isCrackOption(d.options[option - 1]);
    }

    static boolean hasStethoscope(Player p) {
        return p.getInventory() != null && p.getInventory().containsItem(STETHOSCOPE, 1)
                && Native950ThievingAssets.item(STETHOSCOPE);
    }

    public static boolean start(Player p, WorldObject o, int option) {
        Safe safe = safe(o);
        if (p == null || !p.isNative950() || safe == null || !accepts(o, option)) return false;
        if (p.getSkills().getLevel(Skills.THIEVING) < safe.level) {
            p.sendMessage("You need Thieving level " + safe.level + " to crack this safe.");
            return false;
        }
        return p.getActionManager().setAction(new SafeAction(o, safe));
    }

    /**
     * One attempt every {@code attemptTicks}; a failure that does not spring the spikes retries after
     * {@code retryTicks}, a failure that does springs them, damages the player and stops the action.
     */
    public static final class SafeAction extends Action {
        private final WorldObject object;
        private final Safe safe;
        private final IntUnaryOperator rolls;
        private WorldTile origin;
        private Object controller;
        private boolean resolved;

        public SafeAction(WorldObject object, Safe safe) {
            this(object, safe, bound -> ThreadLocalRandom.current().nextInt(bound));
        }

        SafeAction(WorldObject object, Safe safe, IntUnaryOperator rolls) {
            this.object = object; this.safe = safe; this.rolls = rolls;
        }

        @Override public boolean start(Player p) {
            origin = new WorldTile(p);
            controller = p.getControlerManager().getControler();
            if (!process(p) || !Native950ThievingHunterAssets.verified("sequence", CRACK_ANIMATION)) return false;
            face(p);
            p.sendMessage("You attempt to crack the safe.");
            setActionDelay(p, safe.attemptTicks - 1);
            return true;
        }

        private void face(Player p) {
            p.setNextFaceWorldTile(object);
            p.setNextAnimation(new Animation(CRACK_ANIMATION));
        }

        @Override public boolean process(Player p) {
            if (resolved || !Native950ThievingHunterAssets.ready(p, origin, controller)
                    || Native950Thieving.underCombat(p) || safe(object) != safe
                    || !Native950Woodcutting.current(object) || !Native950Mining.inReach(p, object)) return false;
            return p.getSkills().getLevel(Skills.THIEVING) >= safe.level;
        }

        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int chance = safe.chance(p.getSkills().getLevel(Skills.THIEVING), hasStethoscope(p), Native950ThievingBoosts.globalBonus(p));
            if (Native950LeagueRelics.goldenTouch(p)) chance = 10000;
            if (rolls.applyAsInt(10000) >= chance) {
                if (rolls.applyAsInt(100) < safe.spikePercent) {
                    resolved = true;
                    // Wiki "Wall safe": "dealing 20-60 life points of damage" - life points, not engine hit points.
                    int damage = Math.min(engineHitpointsFromWikiLifePoints(safe.spikeDamage(rolls), rolls), Math.max(0, p.getHitpoints() - 1));
                    if (damage > 0) {
                        // Native life points/display are owned here, as in Native950Thieving's stun.
                        p.setHitpoints(p.getHitpoints() - damage);
                        p.getNextHits().add(new Hit(p, damage, Hit.HitLook.MELEE_DAMAGE, 0));
                        p.addHitBars();
                        p.refreshHitPoints();
                    }
                    p.sendMessage("You set off a floor trap and stop cracking the safe.");
                    return -1;
                }
                p.sendMessage("You fail to crack the safe.");
                face(p);
                return safe.retryTicks - 1;
            }
            Item[] reward = Native950LeagueRelics.stolen(p, safe.loot().roll(rolls));
            if (reward.length > 0 && !Native950Skilling.giveItems(p, reward)) {
                resolved = true;
                p.sendMessage("Your backpack has no room for the safe's contents. You stop cracking it.");
                return -1;
            }
            Native950LeagueRelics.thievingHerbBundle(p);
            p.addTimesStolen();
            Native950Thieving.addXp(p, safe.xp);
            p.sendMessage("You crack the safe open.");
            if (!process(p)) return -1;
            face(p);
            return safe.attemptTicks - 1;
        }

        @Override public void stop(Player p) {
            if (!resolved) p.setNextAnimation(new Animation(-1));
            setActionDelay(p, 3);
        }
    }
}

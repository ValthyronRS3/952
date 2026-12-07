package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Round 6 stream vitals: a native character's life-point regeneration and the life points they
 * wake up with. Owned by the native session tick; nothing here is saved.
 *
 * <h2>Why this class exists (live defect D1)</h2>
 * Before round 6 the only player regeneration was the legacy world task
 * {@code World.addRestoreHitPointsTask}, which skips every player with {@code !isAcceptingAid()}.
 * Accept Aid is a Lunar-spellbook setting that says whether OTHER players may cast Heal Other,
 * Cure Other, Energy Transfer or Vengeance Other on you; it defaults to off and nothing native ever
 * turns it on, so a native character regenerated nothing at all and walked into every fight at
 * whatever the last one left them. That legacy toggle keeps its Lunar meaning untouched: the world
 * task simply leaves native characters to this owner.
 *
 * <h2>The wiki rules implemented</h2>
 * <ul>
 * <li><b>Natural regeneration.</b> RS3 wiki "Life points", Regeneration of life points: "Natural
 *     life point regeneration is equal to 0.1% of the maximum life points every 6 seconds ... The life
 *     points in the calculation are rounded down on multiples of 1,000. If a player has 9,900 life
 *     points, the regeneration calculation uses 9 as base value". The table gives the frequency as
 *     {{ticks|10}}. So one natural heal is {@code floor(maxLP / 1000)} life points every 10 ticks.</li>
 * <li><b>Only out of combat.</b> Wiki "Constitution": "A player naturally heals at the rate of 0.1% of
 *     maximum life points (rounded down) every six seconds when not in combat". Wiki "Combat": "Combat
 *     lasts until 10.2 seconds have passed since one participant is killed or fled, and no further
 *     combat actions are performed. The end of combat can be stalled by performing combat actions
 *     such as activating abilities." That is exactly the stance clock the adrenaline meter already
 *     keeps ({@link Native950Abilities#inCombatStance}, 17 ticks); both now read the same clock.</li>
 * <li><b>Rapid Heal / Rapid Renewal.</b> Wiki "Rapid Heal": "halves the interval at which the user's
 *     life points are restored from 6 seconds to 3 seconds per heal outside of combat" (5 ticks). Wiki
 *     "Rapid Renewal": "life points are restored every 1.2 seconds, rather than the standard 6" (2
 *     ticks); "The player will not recover life points in combat unless the Constitution cape's perk
 *     is active". Native prayers are the 910 {@code Prayer} numbers ({@link Native950PrayerSlots}:
 *     normal 8 Rapid Heal, normal 18 Rapid Renewal).</li>
 * <li><b>Fortitude</b> (curse 31, {@link Native950PrayerSlots}). Wiki "Fortitude": "Doubles base
 *     regeneration, and allows regeneration in combat"; the Life points table: "+0.1% base rate". So
 *     the natural amount is doubled and the combat condition is lifted; the frequency multipliers of
 *     Rapid Heal/Renewal still apply only out of combat.</li>
 * <li><b>Resting.</b> Wiki "Constitution": "Resting restores 1% of life points (rounded up) every 6
 *     seconds, in addition to the 0.1% normally", and "resting and listening to music are on one
 *     clock, while the player's natural regeneration is on a second clock"; the Life points table:
 *     "Separate from base cycle; unaffected by Rapid Heal/Renewal". Read from the engine's existing
 *     {@code Player.isResting()} state. Native Rest is still refused by the router
 *     ({@code Native950ActionRouter.runOrb}), so today this branch runs only when that is routed.</li>
 * </ul>
 *
 * <h2>The engine unit</h2>
 * One engine hitpoint is 10 life points ({@code Player.refreshHitPoints} sends {@code hp x 10} on varp
 * 13537). A 1,000-LP character heals 1 LP per cycle, which the engine cannot hold, so the heal is
 * carried in life points: {@code carriedLifePoints} accumulates each cycle's LP and releases whole
 * engine units. At 1,000 LP that is one engine unit every ten cycles - 1 LP per 10 ticks on average,
 * never 0 and never 10. The carry is cleared at full life points and on death.
 *
 * <h2>Not modelled (stated in the report)</h2>
 * Regen bracelet (+0.2%), Dream and stored Constitution cape perks remain unmodelled here.
 * Worn Constitution capes use the existing pinned, earned cape catalogue; bank healing has its own owner.
 * Life points ABOVE
 * the maximum are left alone, exactly as they were for every native character before (the legacy
 * task that decayed them never ran for them).
 */
public final class Native950Vitals {
    /** Wiki "Life points" regeneration table: every regeneration row is {{ticks|10}}. */
    public static final int CYCLE_TICKS = 10;
    /** Wiki "Rapid Heal": 6 seconds to 3 seconds. */
    public static final int RAPID_HEAL_TICKS = 5;
    /** Wiki "Rapid Renewal": every 1.2 seconds. */
    public static final int RAPID_RENEWAL_TICKS = 2;
    /** The engine's hitpoint unit, in life points. */
    public static final int LP_PER_UNIT = 10;
    /** 910 prayer numbers (normal book 0, curses 1), as translated by {@link Native950PrayerSlots}. */
    static final int RAPID_HEAL = 8, RAPID_RENEWAL = 18, FORTITUDE = 31;

    private static final Object KEY = new Object();

    private Native950Vitals() { }

    /** Session-only regeneration state. Never saved: the carry is at most 9 LP. */
    static final class State {
        long ticks, restTicks;
        int carriedLifePoints;
        long healedLifePoints, cycles;
    }

    static State state(Player player) {
        if (player == null) return null;
        Object state = player.getTemporaryAttributtes().get(KEY);
        if (state instanceof State) return (State) state;
        State created = new State();
        player.getTemporaryAttributtes().put(KEY, created);
        return created;
    }

    /** Life points one natural cycle restores: 0.1% of maximum on multiples of 1,000, doubled by Fortitude. */
    public static int naturalLifePoints(int maxLifePoints, boolean fortitude) {
        return naturalLifePoints(maxLifePoints,fortitude,false);
    }

    /** Life points37171333: natural0.1%, Fortitude+0.1%, Constitution cape+0.1% are additive. */
    static int naturalLifePoints(int maxLifePoints,boolean fortitude,boolean constitutionCape) {
        if (maxLifePoints <= 0) return 0;
        int base = maxLifePoints / 1000;
        return base*(1+(fortitude?1:0)+(constitutionCape?1:0));
    }

    /** Life points one resting cycle restores: 1% of maximum, rounded up (wiki "Constitution"). */
    public static int restingLifePoints(int maxLifePoints) {
        if (maxLifePoints <= 0) return 0;
        return (maxLifePoints + 99) / 100;
    }

    /** The natural cycle length this tick: Rapid Renewal 2, Rapid Heal 5, else 10; always 10 in combat. */
    public static int naturalInterval(boolean inCombat, boolean rapidHeal, boolean rapidRenewal) {
        return naturalInterval(inCombat,rapidHeal,rapidRenewal,false);
    }

    /** Rapid Renewal37156549 works during combat with the cape; Rapid Heal36912949 remains out-of-combat. */
    static int naturalInterval(boolean inCombat,boolean rapidHeal,boolean rapidRenewal,boolean constitutionCape) {
        if (inCombat&&!constitutionCape) return CYCLE_TICKS;
        if (rapidRenewal) return RAPID_RENEWAL_TICKS;
        if (rapidHeal&&!inCombat) return RAPID_HEAL_TICKS;
        return CYCLE_TICKS;
    }

    /** Eight exact worn cape variants, including mastery requirements and modified-item exclusions. */
    static boolean constitutionCape(Player p) {
        Native950SkillcapeBoost.Cape cape=Native950SkillcapeBoost.wornCape(p);
        return cape!=null&&cape.skill==Skills.HITPOINTS;
    }

    /**
     * One native world tick. Called from {@code Native950Session.tickInput} straight after
     * {@link Native950Abilities#tick}, so the combat stance it reads is this tick's.
     */
    public static void tick(Player player) {
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished()) return;
        State s = state(player);
        if (player.isDead()) { s.carriedLifePoints = 0; s.restTicks = 0; return; }
        s.ticks++;
        boolean inCombat = Native950Abilities.inCombatStance(player);
        boolean fortitude = usingPrayer(player, 1, FORTITUDE);
        boolean constitutionCape=constitutionCape(player);
        boolean rapidHeal = usingPrayer(player, 0, RAPID_HEAL), rapidRenewal = usingPrayer(player, 0, RAPID_RENEWAL);
        int maxUnits = player.getMaxHitpoints();
        int maxLifePoints = maxUnits * LP_PER_UNIT;
        int healLifePoints = 0;
        if (!inCombat || fortitude || constitutionCape) {
            int interval = naturalInterval(inCombat, rapidHeal, rapidRenewal,constitutionCape);
            if (s.ticks % interval == 0) { healLifePoints += naturalLifePoints(maxLifePoints, fortitude,constitutionCape); s.cycles++; }
        }
        if (player.isResting() && !inCombat) {
            s.restTicks++;
            if (s.restTicks % CYCLE_TICKS == 0) healLifePoints += restingLifePoints(maxLifePoints);
        } else s.restTicks = 0;
        int hp = player.getHitpoints();
        if (hp >= maxUnits) { s.carriedLifePoints = 0; return; }
        if (healLifePoints <= 0) return;
        s.carriedLifePoints += healLifePoints;
        int units = s.carriedLifePoints / LP_PER_UNIT;
        s.carriedLifePoints %= LP_PER_UNIT;
        if (units <= 0) return;
        int next = Math.min(maxUnits, hp + units);
        player.setHitpoints(next);
        s.healedLifePoints += (long) (next - hp) * LP_PER_UNIT;
        if (next >= maxUnits) s.carriedLifePoints = 0;
        player.refreshHitPoints();
    }

    /** Life points carried toward the next whole engine unit (0..9), for tests and diagnostics. */
    public static int carriedLifePoints(Player player) {
        Object state = player == null ? null : player.getTemporaryAttributtes().get(KEY);
        return state instanceof State ? ((State) state).carriedLifePoints : 0;
    }

    /**
     * The native respawn: every skill back to its experience level, THEN life points to the maximum
     * that level gives. Wiki "Death (mechanic)", Death's office: the player respawns "with full life
     * points and restored stats"; "Constitution": "Life points are fully replenished upon
     * respawning". The order is the fix for live defect D2: the maximum is read from the Constitution
     * level, so reading it before the restore respawned a drained character at the drained maximum.
     * Every respawn logs the numbers that decide it, because the live capture could not.
     */
    public static void respawn(Player player, String path) {
        if (player == null) return;
        Skills skills = player.getSkills();
        int drainedLevel = skills.getLevel(Skills.HITPOINTS);
        skills.restoreSkills();
        int max = player.getMaxHitpoints();
        player.setHitpoints(max);
        player.refreshHitPoints();
        Object state = player.getTemporaryAttributtes().get(KEY);
        if (state instanceof State) { ((State) state).carriedLifePoints = 0; ((State) state).restTicks = 0; }
        System.out.println("[Valthyron952] Native respawn player=" + player.getIndex() + " path=" + path
                + " hp=" + player.getHitpoints() + " max=" + max
                + " constitution=" + skills.getLevel(Skills.HITPOINTS) + " (was " + drainedLevel + ", xp level "
                + skills.getLevelForXp(Skills.HITPOINTS) + ", xp " + skills.getXp(Skills.HITPOINTS) + ")"
                + " equipHp=" + player.getEquipment().getEquipmentHpIncrease()
                + " hpReduction=" + player.getHPReduction());
    }

    private static volatile Object verifiedStore;

    /**
     * The stream's startup contract ({@code Native950CachePreflight}): the pinned kept-on-death table and
     * two of its rows against the live cache, the Wilderness wall family and its y-3521 row that
     * {@link Native950Wilderness} is built on, and the wiki respawn tile's floor. The office Death 8867
     * is asserted by {@link Native950DeathsOffice#verifyCacheBindings}.
     */
    public static synchronized void verifyCacheBindings() {
        if (com.rs.cache.Cache.STORE == null || !com.rs.cache.Cache.isFlatReadOnly())
            throw new IllegalStateException("Read-only 950 cache required");
        if (verifiedStore == com.rs.cache.Cache.STORE) return;
        java.util.Properties pins = Native950KeptOnDeath.pins();
        if (!"950".equals(pins.getProperty("revision"))) throw new IllegalStateException("Vitals pins are not revision 950");
        if (Native950KeptOnDeath.size() < 20000) throw new IllegalStateException("The kept-on-death table is truncated");
        if (Native950KeptOnDeath.rule(1265) != Native950KeptOnDeath.Rule.ALWAYS || Native950KeptOnDeath.rule(590) != Native950KeptOnDeath.Rule.ALWAYS)
            throw new IllegalStateException("Bronze pickaxe 1265 / Tinderbox 590 no longer carry the wiki's \"always\" rule on this cache");
        for (String key : pins.stringPropertyNames()) {
            if (!key.startsWith("object.")) continue;
            int id = Integer.parseInt(key.substring("object.".length()));
            byte[] raw = com.rs.cache.Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
            if (raw == null || !pins.getProperty(key).equals(Native950KeptOnDeath.sha256(raw)))
                throw new IllegalStateException("Wilderness wall definition changed: " + id);
        }
        expectWall(65076, 2953);
        expectWall(65084, 2950);
        com.rs.game.WorldTile hub = new com.rs.game.WorldTile(Native950Death.RESPAWN);
        com.rs.game.World.getRegion(hub.getRegionId(), true);
        if (!com.rs.game.World.isFloorFree(hub.getPlane(), hub.getX(), hub.getY()) || !Native950MeleeReach.clearFootprint(hub, 1))
            throw new IllegalStateException("The Lumbridge respawn tile " + hub.getX() + "," + hub.getY() + " is blocked on this cache");
        verifiedStore = com.rs.cache.Cache.STORE;
    }

    private static void expectWall(int id, int x) {
        com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || !"Wilderness wall".equals(d.name) || d.options == null || !"Cross".equals(d.options[0]))
            throw new IllegalStateException("Object " + id + " is no longer the Wilderness wall (Cross)");
        com.rs.game.WorldTile tile = new com.rs.game.WorldTile(x, Native950Wilderness.WALL_Y, 0);
        com.rs.game.World.getRegion(tile.getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) {
            com.rs.game.WorldObject placed = com.rs.game.World.getObjectWithSlot(tile, slot);
            if (placed != null && placed.getId() == id) return;
        }
        throw new IllegalStateException("Wilderness wall " + id + " is no longer placed at " + x + "," + Native950Wilderness.WALL_Y
                + "; the native Wilderness bounds must be re-derived");
    }

    private static boolean usingPrayer(Player player, int book, int prayer) {
        try { return player.getPrayer() != null && player.getPrayer().getPrayerpoints()>0&&player.getPrayer().usingPrayer(book, prayer); }
        catch (RuntimeException unavailable) { return false; }
    }
}

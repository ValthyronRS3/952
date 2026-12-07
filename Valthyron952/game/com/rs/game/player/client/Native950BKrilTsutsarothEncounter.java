package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * BOSSAUTH gwd1: K'ril Tsutsaroth (6203 normal, 17093 hard mode) - wiki "K'ril Tsutsaroth" rev 37171422 and
 * "K'ril Tsutsaroth/Strategies" rev 37144702; numbers in {@code R/bosses/kril-tsutsaroth/attacks.tsv}.
 *
 * <ul>
 *   <li>Melee (two scimitar slices) and magic (a shockwave of orange flame) on his target, both up to 1,500.</li>
 *   <li>Prayer destruction ("YARRRRRRR!"), normal mode only, never before 20 seconds into the fight and more often while
 *       the target has any prayer active: up to 6,600 soft typeless divided between the target and every player on or
 *       next to the target, each of whom loses half of their current prayer points and gets the game notice.</li>
 *   <li>Hard mode: attacks every 4 ticks, the stand-under stomp (bound for 3.6 seconds, wiki Bind) and three specials -
 *       Charge (straight at his target until the wall, invulnerable, hitting anyone under or in front of him; he takes
 *       some damage hitting the wall, The World Wakes), Spikes (an earth spike under his target for 10 seconds, 900-1,200
 *       every two ticks to whoever stands on it, 100-500 every tick to K'ril while he stands over it) and Enraged mode
 *       (runs at his target for roughly 8 ticks with 100 %-accurate cleaves of up to 2,500 in the direction he faces).
 *       Spikes or Charge come first, never the same special twice in a row; every special has the wiki's red notice.</li>
 * </ul>
 */
final class Native950BKrilTsutsarothEncounter extends Native950BGwdGeneralEncounter {
    static final String[] CRIES = {"Attack them, you dogs!", "Attack!", "Forward!", "Death to Saradomin's dogs!", "Kill them, you cowards!",
            "The Dark One will have their souls!", "Zamorak curse them!", "Rend them limb from limb!", "No retreat!", "Flay them all!"};
    /** Wiki Bucket sound_id of "File:K'ril Tsutsaroth - <line>.ogg", index for index with {@link #CRIES}; YARR is separate. */
    static final int[] VOICES = {3278, 3282, 3276, 3277, 3290, 3280, 3270, 3273, 3286, 3279};
    static final int VOICE_YARR = 3274;
    static final int SEQ_MELEE = 14963, SEQ_MAGIC = 14962, SEQ_PRAYER_DESTRUCTION = 14968, SEQ_CHARGE = 19851, SEQ_WALL = 19852, SEQ_SLICE = 19853;
    static final int SPOT_MAGIC_CAST = 1210, PROJ_MAGIC = 1211, LOC_SPIKES = 83098;
    static final Native950BossPresentation.Geometry FLAME = new Native950BossPresentation.Geometry(41, 16, 41, 35);
    /** Legacy 910 wording; the wiki only paraphrases the post-June-2013 notice (APPROXIMATED, see the report). */
    static final String PRAYER_MESSAGE = "K'ril Tsutsaroth slams through your protection prayer, leaving you feeling drained.";
    static final String CHARGE_NOTICE = "K'ril prepares to charge.", SPIKES_NOTICE = "K'ril smashes his blade into the ground, which bursts into spikes from the impact.",
            ENRAGE_NOTICE = "K'ril becomes enraged, swiping at you with wild but inaccurate strikes. You should try to avoid them.";
    static final int CHARGE = 1, SPIKES = 2, ENRAGE = 3;
    private static final int SPIKE_CAST_TICKS = 2, CHARGE_LIMIT_TICKS = 24;

    private int special, lastSpecial;
    private long began = -1, firstAttack = -1, spikeBegan = -1, chargeHold = -1;
    private int dx, dy;
    private WorldTile lastPosition;
    private final Set<Player> charged = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
    private Native950BossObjects.Handle spike;
    private WorldTile spikeTile;

    Native950BKrilTsutsarothEncounter(Family family) { super(family); }

    /** The boss-clock tick of K'ril's first attack in this life (-1 before it): "at least 20 seconds into" the fight counts from here. */
    long firstAttack() { return firstAttack; }

    String[] cries() { return CRIES; }
    int[] voices() { return VOICES; }
    @Override int special() { return special; }
    int lastSpecial() { return lastSpecial; }
    WorldTile spikeTile() { return spike != null && spike.live() ? spikeTile : null; }

    boolean canAttack(Native950BossFight f, Player p) { return f.inMelee(p); }
    @Override boolean busy(Native950BossFight f) {
        if (special == 0) return false;
        long age = f.now() - began;
        return special != SPIKES || age < SPIKE_CAST_TICKS;
    }
    /** Enraged mode chases at a run; every other special is scripted. */
    @Override boolean holds(Native950BossFight f) { return busy(f) && special != ENRAGE; }

    void attack(Native950BossFight f, Player p) {
        if (firstAttack < 0) firstAttack = f.now();
        String pool;
        if (hardMode) pool = "hardInReach";
        else if (f.now() - firstAttack < A.constant("prayerDestructionAfterTicks")) pool = "early";
        else pool = p.getPrayer().hasPrayersOn() ? "praying" : "notPraying";
        String name = A.pick(f.random(), pool);
        if (name.equals("Prayer destruction")) { prayerDestruction(f, p); return; }
        if (name.startsWith("Twin")) { f.animate(SEQ_MELEE); f.hit(p, A.attack(name)); return; }
        f.animate(SEQ_MAGIC);
        f.graphic(SPOT_MAGIC_CAST);
        Native950BossAttack.Builder flame = copy(A.attack(name));
        if (f.random().chance(A.constant("poisonChancePercent") / 100.0)) flame.poisons(A.constant("poisonStartLp"));
        f.projectileHit(p, flame.build(), PROJ_MAGIC, FLAME);
    }

    private void prayerDestruction(Native950BossFight f, Player target) {
        family.achievement.prayerSmashes++;
        f.say("YARRRRRRR!");
        Native950BossPresentation.voice(f.battle(), VOICE_YARR);
        f.animate(SEQ_PRAYER_DESTRUCTION);
        int radius = A.constant("prayerSplitRadius"), drain = A.constant("prayerDrainPercent");
        List<Player> struck = new ArrayList<Player>();
        for (Player q : f.eligible()) if (q.withinDistance(target, radius)) struck.add(q);
        if (!struck.contains(target)) struck.add(target);
        Native950BossAttack smash = copy(A.attack("Prayer destruction")).onLand(l -> {
            Player victim = l.target();
            l.fight().drainPrayer(victim, victim.getPrayer().getPrayerpoints() * drain / 100);
            victim.sendMessage(PRAYER_MESSAGE);
        }).build();
        f.splitHit(struck, smash);
    }

    @Override boolean special(Native950BossFight f, Player p) {
        if (!hardMode || special != 0) return false;
        if (!f.random().chance(A.constant("specialChancePercent") / 100.0)) return false;
        int choice;
        if (lastSpecial == 0) choice = f.random().chance(0.5) ? CHARGE : SPIKES;           // "usually ... Spikes or Charge first"
        else { int a = lastSpecial == CHARGE ? SPIKES : CHARGE, b = lastSpecial == ENRAGE ? SPIKES : ENRAGE; choice = f.random().chance(0.5) ? a : b; }
        beginSpecial(f, choice);
        return true;
    }

    @Override void beginSpecial(Native950BossFight f, int type) {
        special = type; lastSpecial = type; began = f.now();
        Player target = f.target();
        f.npc().resetWalkSteps();
        if (type == CHARGE) {
            WorldTile aim = target == null ? new WorldTile(f.npc().transform(0, 1, 0)) : new WorldTile(target);
            dx = axis(f.npc().getX(), f.npc().getSize(), aim.getX());
            dy = axis(f.npc().getY(), f.npc().getSize(), aim.getY());
            if (dx == 0 && dy == 0) dy = 1;
            charged.clear(); lastPosition = null;
            if (target != null) f.face(target);
            f.say("Run, coward!");
            notice(f, CHARGE_NOTICE);
            f.animate(SEQ_CHARGE);
            f.setInvulnerable(true);
            later(f, CHARGE_LIMIT_TICKS);
            chargeHold = f.nextAttackTick();
        } else if (type == SPIKES) {
            f.say("You cannot stand against Zamorakian might!");
            notice(f, SPIKES_NOTICE);
            f.animate(SEQ_SLICE);
            removeSpike();
            WorldTile at = target == null ? null : new WorldTile(target);
            if (at != null) {
                WorldTile source = family.battle.instance() == null ? at : Native950BossAreas.sourceOf(family.battle.instance(), at);
                spike = family.battle.placeObject(LOC_SPIKES, 10, 0, source, A.constant("spikeLifetimeTicks"));
                spikeTile = at; spikeBegan = f.now();
            }
            later(f, SPIKE_CAST_TICKS + f.profile().attackSpeed - 1);
        } else {
            f.say("Die in the name of Zamorak!");
            notice(f, ENRAGE_NOTICE);
            f.setRun(true);
            later(f, A.constant("enrageTicks") + f.profile().attackSpeed - 1);
        }
    }

    @Override void script(Native950BossFight f) {
        spikes(f);
        if (special == 0) return;
        long age = f.now() - began;
        if (special == CHARGE) charge(f, age);
        else if (special == SPIKES) { if (age >= SPIKE_CAST_TICKS) special = 0; }
        else enrage(f, age);
    }

    /** After the pause he runs straight toward where his target stood until the chamber wall stops him. */
    private void charge(Native950BossFight f, long age) {
        NPC n = f.npc();
        int pause = A.constant("chargePauseTicks");
        if (age < pause) return;
        Native950BossAttack hit = A.attack("Charge");
        for (Player p : f.eligible()) if ((under(n, p) || inFront(n, dx, dy, 1, p)) && charged.add(p)) f.hit(p, hit);
        WorldTile here = new WorldTile(n);
        boolean stopped = age > pause && lastPosition != null && lastPosition.matches(here) && !n.hasWalkSteps();
        lastPosition = here;
        if (age == pause) {
            int steps = 0; WorldTile end = here;
            while (steps < 32) {
                WorldTile next = end.transform(dx, dy, 0);
                if (!family.battle.arena().contains(next) || !family.battle.arena().contains(next.transform(n.getSize() - 1, n.getSize() - 1, 0))
                        || !Native950BossAreas.floorFree(next, n.getSize())) break;
                end = next; steps++;
            }
            if (steps == 0) { wall(f); return; }
            f.setRun(true);
            n.resetWalkSteps();
            n.addWalkSteps(end.getX(), end.getY(), steps, false);
            return;
        }
        if (stopped || age >= CHARGE_LIMIT_TICKS) wall(f);
    }

    /** "he will hit a wall front of him and take some damage" (The World Wakes; HM uses its abilities - wiki Hard mode). */
    private void wall(Native950BossFight f) {
        f.animate(SEQ_WALL);
        f.setInvulnerable(false);
        f.setRun(false);
        special = 0;
        f.damageNpc(f.npc(), f.random().between(A.constant("chargeWallMinLp"), A.constant("chargeWallMaxLp")), Hit.HitLook.REGULAR_DAMAGE);
        if (f.nextAttackTick() == chargeHold) f.setNextAttack(f.profile().attackSpeed);  // the hold we set; a longer external hold stays
        chargeHold = -1;
    }

    /** Roughly 8 ticks of 100 %-accurate cleaves in the direction he faces, at the run. */
    private void enrage(Native950BossFight f, long age) {
        int ticks = A.constant("enrageTicks"), cadence = A.cooldownTicks("Enrage cleave");
        if (age >= ticks) { special = 0; f.setRun(false); later(f, f.profile().attackSpeed); return; }
        if (age % cadence != 0) return;
        Player target = f.target();
        NPC n = f.npc();
        int fx = target == null ? 0 : axis(n.getX(), n.getSize(), target.getX()), fy = target == null ? 1 : axis(n.getY(), n.getSize(), target.getY());
        if (fx == 0 && fy == 0) fy = 1;
        if (target != null) f.face(target);
        f.animate(SEQ_SLICE);
        Native950BossAttack cleave = A.attack("Enrage cleave");
        for (Player p : front(f, fx, fy, 1)) f.hit(p, cleave);
    }

    /** The earth spike: 900-1,200 every two ticks to whoever stands on it; 100-500 every tick to K'ril over it. */
    private void spikes(Native950BossFight f) {
        if (spike == null) return;
        if (!spike.live()) { spike = null; spikeTile = null; return; }
        long age = f.now() - spikeBegan;
        if (age > 0 && age % A.cooldownTicks("Earth spike") == 0)
            for (Player p : f.eligible()) if (p.matches(spikeTile)) f.hit(p, A.attack("Earth spike"));
        if (under(f.npc(), spikeTile))
            f.damageNpc(f.npc(), f.random().between(A.constant("spikeSelfMinLp"), A.constant("spikeSelfMaxLp")), Hit.HitLook.REGULAR_DAMAGE);
    }

    private void removeSpike() { if (spike != null) spike.remove(); spike = null; spikeTile = null; }

    @Override void clearState(Native950BossFight f) {
        special = 0; lastSpecial = 0; began = -1; firstAttack = -1; charged.clear(); lastPosition = null;
        removeSpike();
        f.setInvulnerable(false);
        f.setRun(false);
    }
}

package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * BOSSAUTH gwd1: Commander Zilyana (6247 normal; 17084 hard mode, 17085 her collapsed "Ultimate Death" form) - wiki
 * "Commander Zilyana" rev 37171420 and "Commander Zilyana/Strategies" rev 37137174; numbers in
 * {@code R/bosses/commander-zilyana/attacks.tsv}.
 *
 * <ul>
 *   <li>"Both her magic and melee attacks only work at close range. She attacks every 1.2 seconds and both of her attacks
 *       hit at the same time"; the melee slash is single-target, the magic hits every player in the room ("Her magic
 *       attack targets all players in the room", God Wars Dungeon) and shows the wall of lightning only on a player it
 *       hits.</li>
 *   <li>"She targets the player closest to her upon spawning, but she switches to the player who has currently done the
 *       most damage to her."</li>
 *   <li>Blood spells used on her "consistently" enrage her: the wiki's chat message and a damage bonus that stacks to a
 *       cap (Exsanguinate excluded; the stack size, cap and hit count are unpublished - APPROXIMATED).</li>
 *   <li>Hard mode: two 50,000 pools with a 17-tick damage-proof transition; in the second, Lightning (one bolt per player
 *       in the arena, sent at that player, then bouncing around the chamber, hard typeless every 2 ticks; first batch
 *       after two auto-attacks, the next after 8-10) and Ultimate Death (collapse; only a damaging ultimate finishes her,
 *       otherwise 25,000 life points and "This isn't over!"). She drops from the ceiling on every hard-mode spawn.</li>
 * </ul>
 */
final class Native950BCommanderZilyanaEncounter extends Native950BGwdGeneralEncounter {
    static final String[] CRIES = {"Death to the enemies of the light!", "Slay the evil ones!", "Saradomin lend me strength!",
            "All praise Saradomin!", "May Saradomin be my sword!", "Good will always triumph!", "Forward! Our allies are with us!",
            "Saradomin is with us!", "In the name of Saradomin!", "Attack! Find the Godsword!"};
    /** Wiki Bucket sound_id of "File:Commander Zilyana - <line>.ogg", index for index with {@link #CRIES}. */
    static final int[] VOICES = {3247, 3242, 3263, 3262, 3251, 3260, 3245, 3266, 3250, 3258};
    static final int SEQ_MELEE = 6964, SEQ_MAGIC = 6967, SEQ_DROP = 19876, SEQ_COLLAPSED = 10419;
    static final int SPOT_LIGHTNING_WALL = 1194, SPOT_STORM = 5019;
    static final String BLOOD_MESSAGE = "Commander Zilyana becomes more enraged by your spells and tries to channel them to increase her own power!";
    static final int NORMAL = 6247, HARD = 17084, COLLAPSED = 17085;
    /** Hard-mode phases: 1 first pool, 0 transition, 2 second pool, 3 Ultimate Death. */
    static final int TRANSITION = 0, FIRST = 1, SECOND = 2, ULTIMATE_DEATH = 3;

    private int phase = FIRST, autos, nextStorm, bloodHits, bloodStacks;
    private long until = -1;
    private final List<Bolt> bolts = new ArrayList<Bolt>();

    static final class Bolt {
        WorldTile tile; long due; int hitsLeft;
        Bolt(WorldTile tile, long due, int hits) { this.tile = tile; this.due = due; this.hitsLeft = hits; }
    }

    Native950BCommanderZilyanaEncounter(Family family) { super(family); }

    String[] cries() { return CRIES; }
    int[] voices() { return VOICES; }
    int phase() { return phase; }
    int bloodStacks() { return bloodStacks; }
    List<Bolt> bolts() { return bolts; }

    boolean canAttack(Native950BossFight f, Player p) { return f.inMelee(p); }
    @Override boolean busy(Native950BossFight f) { return hardMode && (phase == TRANSITION || phase == ULTIMATE_DEATH); }

    @Override void spawned(Native950BossFight f) { if (hardMode) f.animate(SEQ_DROP); }

    /** Closest on spawning, then whoever has done the most damage to her (her own received-damage ledger, this life). */
    @Override public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        Map<Entity, Integer> ledger = f.npc().getReceivedDamage();
        Player best = null; int most = 0;
        if (ledger != null) for (Player p : eligible) { Integer d = ledger.get(p); if (d != null && d > most) { most = d; best = p; } }
        if (best != null) return best;
        return current != null && eligible.contains(current) ? current : f.nearest(eligible);
    }

    void attack(Native950BossFight f, Player p) {
        String name = A.pick(f.random(), hardMode ? "hardInReach" : "inReach");
        double power = 1.0 + bloodStacks * A.constant("bloodStackDamagePercent") / 100.0;
        if (name.startsWith("Sword")) {
            f.animate(SEQ_MELEE);
            f.hit(p, scaled(A.attack(name), power).build());
        } else {
            f.animate(SEQ_MAGIC);
            Native950BossAttack lightning = scaled(A.attack(name), power).onLand(l -> l.fight().graphic(l.target(), SPOT_LIGHTNING_WALL)).build();
            for (Player q : f.eligible()) f.hit(q, lightning);
        }
        if (hardMode && phase == SECOND) {
            autos++;
            if (autos >= nextStorm) { storm(f); autos = 0; nextStorm = f.random().between(A.constant("stormNextAutosMin"), A.constant("stormNextAutosMax")); }
        }
    }

    /** One batch: a bolt sent at every player in the arena, landing on that tile 2 ticks later. */
    private void storm(Native950BossFight f) {
        int hits = A.constant("stormHits"), fall = A.telegraphTicks("Lightning storm");
        for (Player p : f.eligible()) {
            Bolt b = new Bolt(new WorldTile(p), f.now() + fall, hits);
            bolts.add(b);
            f.tileGraphic(b.tile, SPOT_STORM);
        }
    }

    @Override void script(Native950BossFight f) {
        long t = f.now();
        if (hardMode && phase == TRANSITION && t >= until) {
            phase = SECOND; autos = 0; nextStorm = A.constant("stormFirstAutos");
            f.transform(HARD, false);                                   // a fresh 50,000 pool
            f.setInvulnerable(false);
            f.animate(SEQ_DROP);
            later(f, f.profile().attackSpeed);
        }
        if (hardMode && phase == ULTIMATE_DEATH && t >= until) {
            phase = SECOND;
            f.transform(HARD, true);
            f.heal(Math.max(0, A.constant("ultimateDeathRestoreLp") - f.lifePoints()));
            f.say("This isn't over!");
            later(f, f.profile().attackSpeed);
        }
        Native950BossAttack strike = A.attack("Lightning storm");
        int bounce = A.constant("stormBounce"), interval = A.cooldownTicks("Lightning storm");
        for (Iterator<Bolt> it = bolts.iterator(); it.hasNext(); ) {
            Bolt b = it.next();
            if (t < b.due) continue;
            for (Player p : f.eligible()) if (p.matches(b.tile)) f.hit(p, strike);
            if (--b.hitsLeft <= 0) { it.remove(); continue; }
            b.tile = bounce(f, b.tile, bounce);
            b.due = t + interval;
            f.tileGraphic(b.tile, SPOT_STORM);
        }
    }

    /** "The lightning randomly bounces around the chamber": a random free arena tile within {@code range}. */
    private WorldTile bounce(Native950BossFight f, WorldTile from, int range) {
        for (int attempt = 0; attempt < 8; attempt++) {
            WorldTile to = from.transform(f.random().between(-range, range), f.random().between(-range, range), 0);
            if (family.battle.arena().contains(to) && Native950BossAreas.floorFree(to, 1)) return to;
        }
        return from;
    }

    /** True when a live bolt stands on {@code p}'s tile (Sunshine Through the Rain). */
    boolean lightningAt(Player p) { for (Bolt b : bolts) if (p.matches(b.tile)) return true; return false; }

    @Override public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (hardMode && phase == ULTIMATE_DEATH && !Native950Gwd1HardMechanics.finisher(hit)) hit.setLifePoints(0);
        Native950Magic.Spell spell = hit.spell();
        if (spell != null && hit.source() != null && hit.lifePoints() > 0 && Native950AncientMagicks.zarosian(spell) && spell.element == Native950AncientMagicks.BLOOD) {
            if (++bloodHits % A.constant("bloodHitsPerStack") == 0 && bloodStacks < A.constant("bloodStackCap")) {
                bloodStacks++;
                hit.source().sendMessage(BLOOD_MESSAGE);
            }
        }
    }

    @Override public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (!hardMode) return 0;
        if (phase == ULTIMATE_DEATH) return Native950Gwd1HardMechanics.finisher(hit) ? 0 : 10;
        if (phase == FIRST) {
            phase = TRANSITION; until = f.now() + A.constant("transitionTicks");
            f.setInvulnerable(true); f.clearPlayerDots(); bolts.clear();
        } else if (phase == SECOND) {
            phase = ULTIMATE_DEATH; until = f.now() + A.constant("ultimateDeathTicks");
            f.clearPlayerDots(); bolts.clear();
            f.transform(COLLAPSED, true); f.animate(SEQ_COLLAPSED);
        } else return 10;
        later(f, A.constant(phase == TRANSITION ? "transitionTicks" : "ultimateDeathTicks"));
        return 10;
    }

    @Override public void died(Native950BossFight f, Player killer) {
        if (hardMode) for (Player p : f.eligible())
            if (lightningAt(p) && Native950RangedMagicAbilityExpansion.insideSunshine(p)) family.achievement.sunshineLightning = true;
        super.died(f, killer);
    }

    @Override void clearState(Native950BossFight f) {
        phase = FIRST; autos = 0; nextStorm = 0; until = -1; bloodHits = 0; bloodStacks = 0; bolts.clear();
        f.setInvulnerable(false);
        if (hardMode && f.npc().getId() != HARD && !f.npc().isDead()) f.transform(HARD, false);
    }

    @Override void beginSpecial(Native950BossFight f, int type) {
        if (type == 1 && hardMode && phase == SECOND) { storm(f); autos = 0; }
    }
}

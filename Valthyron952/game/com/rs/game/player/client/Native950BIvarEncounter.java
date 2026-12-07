package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * Ivar rotation: 4 autos (melee in reach / magic out of reach) then a random special aimed at the player's tile as a 3x3.
 * Secondary special effects only land when the matching protection prayer is not active (Strategies Mechanics).
 *
 * <p>Presentation: club swing 37742 on melee/Bludgeon, spit gesture + projectiles on magic specials
 * ({@link Native950BIvarVisuals}).</p>
 */
final class Native950BIvarEncounter implements Native950BossEncounter, Native950BossBattle.Script {
    static final String KEY = Native950BIvar.KEY;
    static final String MELEE_AUTO = "Melee auto-attack", MAGIC_AUTO = "Magic auto-attack";
    static final String BLUDGEON = "Bone Bludgeon", SHRAPNEL = "Skeletal Shrapnel", CONK = "Conk Blast";
    static final int BAR_ABILITY = 43, HUD = 52841;
    /** Profile attackAnim - retail club swing; block stays −1. */
    static final int SEQ_ATTACK = Native950BIvarVisuals.SEQ_CLUB;
    /** Lowest boss-band modernInt25 (pet Ivarsson band ends at 2761). */
    static final int BOSS_ANIMAYA_MIN = 2762;
    private static final Native950BossAttacks A = Native950BossAttacks.load(KEY);

    int autos;
    int killsInBattle;
    int respawnGeneration;
    long barSent = Long.MIN_VALUE;
    Native950BossFight fight;

    public void attached(Native950BossFight f) {
        fight = f;
        f.setDefences(Native950BossProfiles.defences(KEY, Native950BIvar.BOSS));
        f.setRespawn(Native950BossFight.Respawn.MODULE);
        f.setBlocksTiles(true);
        Native950BossHud.track(f.battle(), f.npc(), HUD);
        Native950BIvarVisuals.stand(f);
        f.setNextAttack(A.constant("initialAttackDelayTicks"));
        autos = 0;
        abilityBar();
    }

    public void died(Native950BossFight f, Player credited) {
        Native950BossHud.untrack(f.battle(), f.npc());
        killsInBattle++;
        scheduleRespawn(f);
    }

    public void respawned(Native950BossFight f) {
        Native950BossHud.track(f.battle(), f.npc(), HUD);
        Native950BIvarVisuals.stand(f);
        autos = 0;
        f.setNextAttack(A.constant("initialAttackDelayTicks"));
        abilityBar();
    }

    /**
     * Hold the enclosure tile. Engine follow was walking the server copy onto the player while the
     * client still drew him at home, so both sides looked like they were meleeing across a gap.
     */
    public boolean move(Native950BossFight f) {
        if (f.target() != null) f.face(f.target());
        return true;
    }

    /**
     * Melee loadouts may only swing on footprint contact. Ranged/magic keep weapon reach; returning
     * true consumes the step (no engine swing).
     */
    public boolean playerCombatStep(Native950BossFight f, Player p) {
        if (p == null || f == null || f.owner() == null) return true;
        Native950MeleeCombat.Loadout gear;
        try { gear = f.owner().loadouts.get(p); }
        catch (RuntimeException refused) { return true; }
        if (gear == null || gear.melee == null) return false;
        return !meleeContact(f, p);
    }

    public boolean tick(Native950BossFight f) {
        Player p = f.target();
        if (p == null || f.npc().isDead() || f.now() < f.nextAttackTick()) return false;
        f.face(p);
        int per = A.constant("autosPerSpecial");
        if (autos < per) {
            auto(f, p);
            autos++;
        } else {
            autos = 0;
            special(f, p);
        }
        abilityBar();
        return false;
    }

    void auto(Native950BossFight f, Player p) {
        boolean melee = meleeContact(f, p);
        String name = melee ? MELEE_AUTO : MAGIC_AUTO;
        if (melee) {
            Native950BIvarVisuals.meleeAuto(f);
            f.hit(p, A.attack(name));
            f.setNextAttack(A.cooldownTicks(name));
        } else {
            Native950BIvarVisuals.magicAuto(f, p);
            f.hitLater(p, A.attack(name), A.telegraphTicks(name));
            f.setNextAttack(A.cooldownTicks(name));
        }
    }

    /** Cardinal or diagonal contact with the size-3 footprint - not Chebyshev alone. */
    static boolean meleeContact(Native950BossFight f, Player p) {
        return f != null && p != null && Native950MeleeReach.canReachAdjacent(f.npc(), p);
    }

    void special(Native950BossFight f, Player p) {
        String name = A.pick(f.random(), "special");
        WorldTile aimed = new WorldTile(p);
        f.faceTile(aimed);
        shout(f, cue(name, f));
        int telegraph = A.telegraphTicks(name);
        Native950BIvarVisuals.special(f, name, aimed, A.constant("specialRadius"), telegraph, () -> Native950BIvarVisuals.live(f));
        Native950BossAttack attack = withEffects(name);
        f.areaHit(aimed, A.constant("specialRadius"), attack, telegraph);
        f.setNextAttack(telegraph + A.cooldownTicks(name));
    }

    /** Body clips the encounter / profile may play (club swing + stand). */
    static int[] combatSequences() {
        return new int[]{Native950BIvarVisuals.SEQ_CLUB, Native950BIvarVisuals.SEQ_STAND};
    }

    static String cue(String name, Native950BossFight f) {
        if (BLUDGEON.equals(name)) return "MRGH!";
        if (SHRAPNEL.equals(name)) return "RAARRRGGHH!";
        return f.random().chance(0.5) ? "Conk Blast!" : "HRRNNNNGH!";
    }

    static void shout(Native950BossFight f, String line) {
        f.say(line);
        for (Player p : f.eligible())
            p.sendMessage("<col=ffff00>Ivar, King of Bones</col>: <col=99ff99>" + line + "</col>");
    }

    /** Prayer-gated knockback / prayer-disable / stun (Strategies: matching protect blocks secondary effects). */
    Native950BossAttack withEffects(String name) {
        Native950BossAttack base = A.attack(name);
        Native950BossAttack.Builder b = Native950BossAttack.of(base.type()).name(base.name())
            .range(base.minLifePoints(), base.maxLifePoints()).prayer(base.prayer()).accuracy(base.accuracy())
            .resolveAt(base.resolve()).telegraphTicks(base.telegraphTicks());
        final int style = base.style();
        if (BLUDGEON.equals(name)) {
            b.onLand(l -> {
                Player t = l.target();
                if (t == null || Native950BossPlayer.protecting(t, style)) return;
                Native950BossPlayer.disableProtectionPrayers(t, A.constant("prayerDisableTicks"));
                knockAway(l.fight(), t, A.constant("knockbackTiles"));
            });
        } else if (CONK.equals(name)) {
            b.onLand(l -> {
                Player t = l.target();
                if (t == null || Native950BossPlayer.protecting(t, style)) return;
                l.fight().stun(t, A.constant("stunTicks"));
            });
        }
        return b.build();
    }

    static void knockAway(Native950BossFight f, Player p, int tiles) {
        if (f == null || p == null || tiles < 1) return;
        int cx = f.npc().getX() + Math.max(0, f.npc().getSize() / 2);
        int cy = f.npc().getY() + Math.max(0, f.npc().getSize() / 2);
        int dx = Integer.signum(p.getX() - cx), dy = Integer.signum(p.getY() - cy);
        if (dx == 0 && dy == 0) dx = 1;
        WorldTile to = p.transform(dx * tiles, dy * tiles, 0);
        if (f.battle().arena().contains(to) && Native950BossAreas.floorFree(to, 1)) f.knockback(p, to, 1);
    }

    int respawnTicks(Native950BossFight f) {
        Native950BossInstances.Session s = f.battle().session();
        if (killsInBattle <= 1) return A.constant("firstRespawnTicks");
        if (s == null) return A.constant("respawnStandard");
        int speed = s.settings().spawnSpeed;
        return A.constant(speed == 2 ? "respawnFastest" : speed == 1 ? "respawnFast" : "respawnStandard");
    }

    void scheduleRespawn(Native950BossFight f) {
        final int generation = ++respawnGeneration;
        if (f.battle().closed()) return;
        f.battle().after(respawnTicks(f), "Ivar respawn", b -> tryRespawn(f, generation));
    }

    void tryRespawn(Native950BossFight f, int generation) {
        Native950BossBattle b = f.battle();
        if (generation != respawnGeneration || b.closed() || f.state() != Native950BossFight.State.HIDDEN) return;
        if (b.session() != null && b.session().expired()) return;
        f.respawn();
        if (f.state() == Native950BossFight.State.HIDDEN && !b.closed())
            b.after(1, "Ivar respawn retry", x -> tryRespawn(f, generation));
    }

    static int abilityFill(int autosDone, int perSpecial) {
        return Math.max(0, Math.min(255, autosDone * 255 / Math.max(1, perSpecial)));
    }

    void abilityBar() {
        if (fight == null || fight.npc() == null || fight.npc().hasFinished() || fight.npc().isDead()) return;
        Native950BossPresentation.bar(fight.npc(), BAR_ABILITY, abilityFill(autos, A.constant("autosPerSpecial")));
        barSent = Native950BossClock.now();
    }

    public void tick(Native950BossBattle b) {
        if (fight != null && !fight.npc().isDead() && Native950BossClock.now() - barSent >= 5) abilityBar();
    }

    public void closed(Native950BossBattle b) { }
}

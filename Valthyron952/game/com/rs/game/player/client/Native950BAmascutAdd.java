package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSES10 amascut: one script for every akh, chain, obelisk and phase-6 NPC of the encounter (wiki minion pages, see
 * attacks.tsv/enrage.tsv). Behaviour per {@link Kind}; the owning {@link Native950BAmascutEncounter} decides spawns.
 */
final class Native950BAmascutAdd implements Native950BossEncounter {
    enum Kind { GORILLA, CHAINWARDEN, CHAIN, CROCODILE, FELINE, SALAWA, VOLATILE, EXPLOSIVE, OBELISK, SHADOW, DEVOURED, ENGULFING }

    final Native950BAmascutEncounter e;
    final Kind kind;
    /** Prison index for gorillas, chainwardens and chains (-1 otherwise). */
    final int prison;
    NPC npc;
    Native950BossFight fight;
    /** Phase-4 "Carapace": immune to all damage until an explosive scarab is thrown at it. */
    boolean carapace;
    long carapaceBackAt = -1;
    boolean dead;
    // chains: downed and waiting for a cleanse; removed permanently by a cleanse
    boolean downed, removed;
    long regenAt = -1;
    // volatile/explosive scarabs
    boolean vulnerable, subdued;
    long fuseAt = -1;
    double overkill;
    // obelisks
    long inactiveUntil = -1, nextHeal, nextBlast;
    // crocodiles
    int attacks;
    // salawa (phase 5): the fragment or Tumeken it walks to, and its sacrifice bar
    int fragment = -1;
    boolean forTumeken;
    long sacrificeAt = -1;
    Player fixate;
    // shadows (phase 6)
    boolean leapt;
    long burstAt = -1;

    Native950BAmascutAdd(Native950BAmascutEncounter e, Kind kind, int prison) { this.e = e; this.kind = kind; this.prison = prison; }

    static int npcId(Kind k) {
        switch (k) {
            case GORILLA: return 22679; case CHAINWARDEN: return 22681; case CHAIN: return 19279; case CROCODILE: return 22684;
            case FELINE: return 22680; case SALAWA: return 22685; case VOLATILE: return 22682; case EXPLOSIVE: return 22683;
            case OBELISK: return 32057; case SHADOW: return 22687; case ENGULFING: return 22691; default: return 22689;
        }
    }
    /** enrage.tsv row holding this kind's life points by enrage (null = the profile's infobox value). */
    static String lifeRow(Kind k) {
        switch (k) {
            case GORILLA: return "gorilla"; case CHAINWARDEN: return "chainwarden"; case CHAIN: return "chain"; case CROCODILE: return "crocodile";
            case FELINE: return "feline"; case SALAWA: return "salawa"; case SHADOW: return "shadow"; case DEVOURED: return "devoured"; case ENGULFING: return "engulfing";
            default: return null;
        }
    }

    public void attached(Native950BossFight f) {
        fight = f; npc = f.npc();
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        f.setDefences(Native950BossProfiles.defences(Native950BAmascut.KEY, npc.getId()));
        String row = lifeRow(kind);
        if (row != null && e.enrage > 0)
            f.setProfile(Native950BossProfiles.derive(Native950BAmascut.KEY, npc.getId(), new Native950BossProfiles.Scale().lifePoints(Native950BAmascutData.value(row, e.enrage))), false);
        if (kind == Kind.FELINE || kind == Kind.SALAWA) f.setRun(true);
        if (kind == Kind.GORILLA && e.enrage >= 2000) f.setRun(true);          // "the akh now runs at the player instead of walking"
        if (kind == Kind.OBELISK) {                                              // "The soul obelisks spawn with half health"
            e.setLifePoints(f, f.maxLifePoints() / 2);
            nextHeal = f.now() + Native950BAmascutData.constant("obeliskHealInterval");
        }
        if (kind == Kind.VOLATILE) fuseAt = f.now() + Native950BAmascutData.A.telegraphTicks("Volatile scarab explosion");
        f.setNextAttack(2);
    }

    public boolean wantsIdleTicks(Native950BossFight f) { return true; }
    public boolean aggressive(Native950BossFight f) { return kind == Kind.CROCODILE || kind == Kind.FELINE || kind == Kind.GORILLA || kind == Kind.SHADOW || kind == Kind.CHAINWARDEN || kind == Kind.DEVOURED; }
    /** Crocodile demons are "Provoke Immune and will target the first player within their line-of-sight". */
    public boolean provokable(Native950BossFight f, Player p) { return kind != Kind.CROCODILE; }

    boolean passive() {
        return kind == Kind.CHAIN || kind == Kind.VOLATILE || kind == Kind.EXPLOSIVE || kind == Kind.OBELISK || kind == Kind.ENGULFING
            || kind == Kind.SALAWA && e.phase == 5;
    }

    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        if (passive() || dead) return null;
        List<Player> ps = new ArrayList<>(eligible);
        ps.retainAll(e.players());
        if (ps.isEmpty()) return null;
        if (fixate != null && ps.contains(fixate)) return fixate;
        if (current != null && ps.contains(current)) return current;
        if (kind == Kind.SALAWA && e.prisons.carrier != null && ps.contains(e.prisons.carrier)) return e.prisons.carrier;
        Player best = null; int d = Integer.MAX_VALUE;
        for (Player p : ps) { int dd = f.distance(p); if (dd >= 0 && dd < d && (kind != Kind.CROCODILE || f.lineOfSight(p, 16))) { d = dd; best = p; } }
        return best;
    }

    public String attackRequested(Native950BossFight f, Player p) {
        if (removed) return "The chain has been broken.";
        if (kind == Kind.EXPLOSIVE && subdued) return null;
        if (carapace) {
            if (e.throwScarab(p, this)) return "The explosive scarab cracks open the carapace.";
            Native950GatheringPopups.centre(p, "<col=ff0000>The " + npc.getName() + " is protected by a rough carapace.</col>", false);   // BOSSAUTH zamorak: transcript pop-up
            return "The " + npc.getName() + " is protected by a rough carapace.";
        }
        if (kind == Kind.CHAIN && e.prisons.wardenAlive(prison)) return "The chain is protected by the chainwarden.";
        if (kind == Kind.CHAIN && downed) return "The chain has been subdued.";
        return null;
    }

    public boolean move(Native950BossFight f) {
        if (dead || passive() && kind != Kind.SALAWA) return true;
        if (kind == Kind.SALAWA && e.phase == 5) return e.finale.salawaMove(this);
        if (kind == Kind.GORILLA && e.phase != 5) {                            // gatekeepers guard their gateway
            Player t = f.target();
            return t == null || e.prisons.inPrison(t) >= 0;
        }
        return false;
    }

    public boolean tick(Native950BossFight f) {
        if (dead || e.complete) return false;
        long now = f.now();
        if (carapace && carapaceBackAt < 0) { /* permanent until thrown */ }
        if (!carapace && carapaceBackAt > 0 && now >= carapaceBackAt) { carapace = true; carapaceBackAt = -1; }
        switch (kind) {
            case CHAIN:
                if (downed && !removed && regenAt >= 0 && now >= regenAt) {        // the blue bar filled: the chain restores its health
                    downed = false; regenAt = -1; e.setLifePoints(f, f.maxLifePoints()); f.setUntargetable(false);
                }
                return false;
            case VOLATILE:
                if (fuseAt >= 0 && now >= fuseAt) { e.explode(this, "Volatile scarab explosion"); }
                return false;
            case EXPLOSIVE:
                if (subdued && fuseAt >= 0 && now >= fuseAt) e.explode(this, "Explosive scarab explosion");
                return false;
            case OBELISK:
                return e.finale.obeliskTick(this);
            case ENGULFING:
                return false;
            case SALAWA:
                if (e.phase == 5) { e.finale.salawaTick(this); return false; }
                break;
            case CROCODILE: {
                // "If players are within melee distance, then the demons will attack with heavy-hitting melee attacks; otherwise,
                // they use accurate ranged attacks. After they deal 5 auto-attacks, they will perform a special attack"
                Player t = f.target();
                if (t == null || now < f.nextAttackTick()) return false;
                if (!f.inMelee(t) && !f.lineOfSight(t, 10)) return false;               // walk into range (engine follow)
                f.setNextAttack(f.profile().attackSpeed);
                f.face(t);
                if (++attacks % (Native950BAmascutData.constant("crocodileSpecialEvery") + 1) == 0) {
                    Native950BossAttack water = Native950BAmascutData.builder("Water throw", e.damageScale(t)).onLand(l -> {
                        if (l.result() == null || !l.result().applied()) return;
                        f.scaleAdrenaline(l.target(), 0.8D);                      // "reducing their current adrenaline by 20%"
                        l.target().sendMessage("<col=ff0000>The Modest crocodile demon drains your adrenaline.</col>");   // BOSSAUTH zamorak: transcript colour #FF0000
                        Native950BossStatus.apply(l.target(), "amascut-water", 1, 20, new Native950BossStatus.Spec());   // "reduces adrenaline gain by 50% for 12 seconds" (LIMIT: gain not modelled)
                    }).build();
                    f.hitLater(t, water, 1);
                    return false;
                }
                int max = Native950BossProfiles.row(Native950BAmascut.KEY, npc.getId()).maxLifePoints[f.inMelee(t) ? 0 : 1];   // wiki max 1,368
                if (f.inMelee(t)) Native950BAmascutVisuals.animate(f, "crocodile.melee");      // BOSSES10-VIS: Dagannoth Rex rig (ranged/water: UNBOUND)
                if (f.inMelee(t)) f.hit(t,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Crocodile melee").range(0, (int) Math.round(max * e.damageScale(t))).build());
                else f.hitLater(t, Native950BossAttack.of(Native950BossAttack.Type.RANGED).name("Crocodile ranged").range(0, (int) Math.round(max * e.damageScale(t))).build(), 1);
                return false;
            }
            case SHADOW:
                return e.finale.shadowTick(this);
            default:
                break;
        }
        if (kind == Kind.GORILLA && e.enrage >= 1000 && f.target() != null && now >= f.nextAttackTick() && f.inMelee(f.target())) {
            // "At 1,000% enrage and greater, the akh's attacks have a chance to stun the player. At 2,000% ... guaranteed to stun."
            if (e.enrage >= 2000 || f.random().chance(0.25D)) f.stun(f.target(), 2);
        }
        return f.target() != null;
    }

    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (removed || dead) { hit.setLifePoints(0); return; }
        if (hit.source() != null) hit.setLifePoints(hit.lifePoints() * e.status.output(hit.source()));   // BOSSAUTH zamorak: Resurrection Sickness
        if (carapace) { hit.setLifePoints(0); return; }
        switch (kind) {
            case CHAIN:
                if (downed || e.prisons.wardenAlive(prison)) hit.setLifePoints(0);
                return;
            case VOLATILE:
                if (!vulnerable) hit.setLifePoints(0);                             // "They must be stunned in order to be damaged."
                return;
            case EXPLOSIVE:
                if (subdued) {                                                      // "overkilling them (dealing 5,000 more damage)"
                    overkill += hit.lifePoints(); hit.setLifePoints(0);
                    if (overkill >= Native950BAmascutData.constant("scarabOverkill")) { overkill = 0; fuseAt = f.now() + Native950BAmascutData.A.telegraphTicks("Explosive scarab explosion"); }
                }
                return;
            case CROCODILE:
                // Modesty: "Any damage taken from a source other than auto-attacks, basic abilities, or conjured spirits is reflected"
                if (hit.kind() == Native950BossFight.Kind.REFLECTED || hit.kind() == Native950BossFight.Kind.RETRIBUTION) { hit.setLifePoints(0); return; }
                if (hit.source() != null && !modest(hit)) {
                    double lp = hit.lifePoints();
                    hit.setLifePoints(0);
                    if (lp > 0) {
                        hit.source().sendMessage("The Modest crocodile demon seems unimpressed by the lack of modesty shown with that attack.");
                        if (!e.status.immune(hit.source()))   // BOSSAUTH zamorak: Recently Resurrected "Immunity to damage"
                        f.hit(hit.source(), Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Modesty").hardness(Native950BossAttack.Hardness.SOFT)
                            .range((int) lp, (int) lp).oversized().build());
                    }
                }
                return;
            case OBELISK:
                if (hit.lifePoints() > 0) e.finale.obeliskDamaged(this);
                return;
            case ENGULFING:
                return;
            default:
                return;
        }
    }

    /** Auto-attacks, conjures and basic abilities only (wiki Modesty); hits without a known ability are treated as basic. */
    static boolean modest(Native950BossFight.Incoming hit) {
        switch (hit.kind()) {
            case BASIC: case CONJURE: case DOT: case NPC: case HAZARD: case SPLASH: case FAMILIAR: return true;
            case ABILITY: return hit.ability() == null || Native950BAmascutAdd.basicAbility(hit.ability());
            default: return false;
        }
    }
    /** The basic (auto-rotation) abilities the ability layer names; enhanced/ultimate abilities are reflected. */
    static boolean basicAbility(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        for (String b : new String[]{"slice", "backhand", "havoc", "smash", "barge", "sever", "kick", "punish", "dismember", "fury", "cleave",
            "decimate", "piercing shot", "snipe", "binding shot", "tight bindings", "fragmentation shot", "ricochet", "needle strike",
            "dazing shot", "wrack", "impact", "chain", "combust", "dragon breath", "sonic wave", "concentrated blast", "magma tempest",
            "touch of death", "soul sap", "finger of death", "bloat", "spectral scythe", "conjure", "command", "skeleton", "ghost", "zombie", "phantom", "lich"})
            if (n.contains(b)) return true;
        return false;
    }

    public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) {
        switch (kind) {
            case CHAIN:                                                             // "When they are defeated, they do not disappear"
                if (!downed) { downed = true; regenAt = f.now() + Native950BAmascutData.constant("chainRegenTicks"); f.setUntargetable(true); e.prisons.chainDowned(this); }
                return 1;
            case EXPLOSIVE:                                                         // "Once killed, rather than disappear the scarabs will instead flip over"
                if (!subdued) e.subdue(this);
                return 1;
            case OBELISK:                                                           // "If depleted to 0 health, they will remain inactive for a short time"
                e.finale.obeliskDepleted(this);
                return 1;
            case SHADOW:                                                            // "When a shadow reaches 0 health, it will charge up a secondary green bar"
                e.finale.shadowDown(this);
                return 1;
            default:
                return 0;
        }
    }

    public void statusApplied(Native950BossFight f, Player source, Native950BossFight.StatusKind kind, int ticks) {
        if (this.kind == Kind.VOLATILE && kind == Native950BossFight.StatusKind.STUN && !vulnerable) {
            vulnerable = true;
            if (source != null) source.sendMessage("Stunning the Volatile scarab akh has made it suspectible to damage.");
        }
        // BOSSAUTH zamorak: Transcript "Stunning a shadow clone": "Your stun locks the Shadow of Amascut in place." and Amascut's
        // overhead "Your companions will betray you... they always do." (voiced, 58153) - master had neither.
        if (this.kind == Kind.SHADOW && kind == Native950BossFight.StatusKind.STUN && !dead) {
            if (source != null) source.sendMessage("Your stun locks the Shadow of Amascut in place.");
            if (e.live()) Native950BAmascutVoice.amascut(e, "Your companions will betray you... they always do.");
        }
    }

    public void died(Native950BossFight f, Player credited) {
        dead = true;
        e.addDied(this, credited);
    }

    public void reset(Native950BossFight f) { }
}

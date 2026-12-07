package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950BZamorakRules.Mode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * BOSSES10 zamorak: the special attacks, rune pads (hexes and edicts), Infernus, Choking, adds and the phase-7 last stand
 * of one {@link Native950BZamorakFight}. Wiki: {@code The Zamorakian Undercity/Strategies} rev 37163315 (sections
 * "Pads", "Phase 1 to 6", "Phase 7", "Enrage"), boss-tactics cache structs 26/524/3439/3523/3705/3706/3708, {@code Choking}
 * rev 36476161, {@code Inner Chaos} rev 36201920. Every number is an attacks.tsv row (cited or APPROXIMATED).
 *
 * <p>Visuals: {@link Native950BZamorakVisuals} (BOSSES10-VIS - sequences, body effects, projectiles with their cache
 * evidence). Still LIMIT (no role evidence, LIMITATIONS.md): black-flame lines, the Rune of Destruction markings and sludge,
 * the cage circle and chaos traps are server-side only. The rune symbols (spotanims 7733-7744) mark the Infernal Tomb and
 * the phase-7 indicators.
 */
final class Native950BZamorakMechanics {
    static final int PAD_B = 0, PAD_E1 = 1, PAD_H = 2, PAD_A = 3, PAD_V = 4, PAD_E2 = 5;
    static final String BLOCKED = "Zamorak's connection is currently too strong to the runes. You'll need to find a way to break the connection.";
    static final String FIXATED = "A Chaos Demon is fixated on you. Watch out!";
    /**
     * BOSSAUTH zamorak: Transcript:Zamorak, Lord of Chaos gives both lines as {{RSFont|...|colour=#EB2F2F}} plus a
     * {{Pop-up|...|warning=yes}} (master sent the connection line uncoloured and neither pop-up): the chat line in #EB2F2F and
     * the client's warning pop-up (CS2 1211 through Native950GatheringPopups, the native route other features use).
     */
    static void warn(Player p, String text) {
        if (p == null) return;
        p.sendMessage("<col=eb2f2f>" + text + "</col>");
        Native950GatheringPopups.centre(p, text, true);
    }

    final Native950BZamorakFight z;
    final int[] padPhase = new int[6];
    final List<Integer> padOrder = new ArrayList<Integer>();
    int chargingPad = -1, chargeTicks;
    NPC witch;
    boolean witchAlive;
    final Map<Player, Integer> choking = new IdentityHashMap<Player, Integer>();
    final Map<Player, Long> chokingNext = new IdentityHashMap<Player, Long>();
    final Set<Long> flames = new HashSet<Long>();
    final Map<Player, int[]> flameStacks = new IdentityHashMap<Player, int[]>();   // {stacks, dueTick}
    final Set<Long> traps = new HashSet<Long>();
    final Map<Player, long[]> sword = new IdentityHashMap<Player, long[]>();       // {activeUntil, cooldownUntil}
    NPC lifeweaver, protector;
    long covenHealAt;
    final List<NPC> demons = new ArrayList<NPC>();
    final Map<Player, Long> blockedTold = new IdentityHashMap<Player, Long>();

    // Decimate
    boolean decimating;
    long decimateStart;
    int stunsNeeded, stuns;
    double damageAfterStuns;

    // Infernal Tomb
    boolean tombActive;
    final Map<Player, Integer> tombSymbol = new IdentityHashMap<Player, Integer>();
    final Map<Player, WorldTile> tombReturn = new IdentityHashMap<Player, WorldTile>();
    final Map<Player, Long> wrongTold = new IdentityHashMap<Player, Long>();

    // Rune of Destruction
    boolean rodActive;
    long rodStart, rodEnd;
    double sludgeAngle;
    int sludgeDirection = 1;
    final Map<Player, Integer> sludgeHits = new IdentityHashMap<Player, Integer>();

    // Phase 7
    enum Last { NONE, PENDING, MAGIC, CHARGING, STUMBLE }
    Last last = Last.NONE;
    int lastMagic;
    long lastAt, interruptedUntil, stumbleStart;
    int charge, blastValue, progress;
    final List<Integer> required = new ArrayList<Integer>();
    final NPC[] runes = new NPC[6];
    final int[] disruptions = new int[6];
    int stumbleStep;
    boolean recovered;   // BOSSES10-VIS: the recover sequence of this stumble was played

    Native950BZamorakMechanics(Native950BZamorakFight z) { this.z = z; }

    int c(String name) { return z.c(name); }
    long now() { return z.now(); }
    static long key(WorldTile t) { return ((long) t.getX() << 16) | t.getY(); }
    WorldTile src(Player p) { return z.source(p); }
    Native950BossRandom random() { return z.battle.random(); }

    // ================================================================= attacks (enrage scale, player modifiers, hexes)

    /** An attacks.tsv attack re-built so it lands with the encounter's scale, the target's modifiers and the active hexes. */
    Native950BossAttack attack(String name) { return attack(name, 1.0); }

    Native950BossAttack attack(String name, final double factor) {
        final Native950BossAttack base = z.table.attack(name);
        final double scale = Native950BZamorakRules.damageScale(z.mode, z.enrage) * factor;
        final int min = base.minLifePoints(), max = base.maxLifePoints();
        Native950BossAttack.Builder b = Native950BossAttack.of(base.type()).name(name)
            .lifePoints((landing, r) -> (min == max ? min : r.between(min, max)) * scale * taken(landing.target()))
            .accuracy(base.accuracy()).telegraphTicks(base.telegraphTicks());
        if (base.typeless()) b.hardness(base.hardness()); else b.prayer(base.prayer());
        if ((double) max * scale * 2 > Native950BossAttack.DISPLAY_MAX) b.oversized();
        for (Native950BossAttack.Effect e : base.effects()) if (e.kind == Native950BossAttack.Effect.Kind.STUN) b.stuns(e.value);
        for (java.util.function.Consumer<Native950BossFight.Landing> on : base.onLand()) b.onLand(on);
        b.onLand(this::hexes);
        return b.build();
    }

    /** A fixed-LP typeless hit (charges, eruptions, choking) with the same player modifiers. */
    Native950BossAttack fixed(String name, final double lp, Native950BossAttack.Hardness hardness, boolean hexes) {
        Native950BossAttack.Builder b = Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name(name).hardness(hardness)
            .lifePoints((landing, r) -> lp * (hardness == Native950BossAttack.Hardness.HARD ? 1.0 : taken(landing.target())));
        if (lp * 2 > Native950BossAttack.DISPLAY_MAX) b.oversized();
        if (hexes) b.onLand(this::hexes);
        return b.build();
    }

    /** Twinshot (second hit, 10 %/stack) and Smite (execute below 5 %/stack of max life points) after a landed hit. */
    void hexes(Native950BossFight.Landing l) {
        Player p = l.target();
        if (p == null || l.result() == null || !l.result().applied() || l.result().missed() || p.isDead() || z.fight == null) return;
        int twin = hexStacks(PAD_B);
        if (twin > 0 && l.result().lifePoints() > 0) {
            double lp = l.result().lifePoints() * c("twinshotPercent") * twin / 100.0;
            if (lp >= 1) z.fight.hitLater(p, Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Twinshot").hardness(Native950BossAttack.Hardness.SOFT)
                .lifePoints((x, r) -> lp).oversized().build(), 1);
        }
        int smite = hexStacks(PAD_E1);
        if (smite > 0) {
            int lpNow = p.getHitpoints() * 10, maxLp = p.getMaxHitpoints() * 10;
            if (lpNow > 0 && lpNow < maxLp * c("smitePercent") * smite / 100.0)
                z.fight.hitLater(p, Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Smite").hardness(Native950BossAttack.Hardness.HARD)
                    .instakill().bypass(Native950BossAttack.Bypass.LIFE_SIGNS).build(), 0);
        }
    }

    /** BOSSAUTH zamorak: in the phase-7 last stand the stacks are reversed (calculator {@code pad[7] = i}, see Rules.stacks). */
    int hexStacks(int pad) { return Native950BZamorakRules.stacks(padPhase[pad], z.stage == Native950BZamorakFight.Stage.LAST_STAND ? 7 : Math.max(1, z.phase)); }
    boolean padActive(int pad) { return padPhase[pad] > 0; }

    /** Damage-taken multiplier of a player: Inner Chaos +5 %, Sword of Edicts -5 %, Choking + per stack in Infernus. */
    double taken(Player p) {
        if (p == null) return 1;
        double m = 1;
        if (innerChaos(p)) m *= 1 + c("innerChaosPercent") / 100.0;
        if (swordActive(p)) m *= 1 - c("swordPercent") / 100.0;
        if (inInfernal(p)) m *= 1 + c("chokingModifierPercent") * chokingStacks(p) / 100.0;
        return m;
    }

    /** Outgoing multiplier of a player's hit (on Zamorak when {@code boss}): Shrouded in flames, Protector, edicts, Choking. */
    double outgoing(Player p, double lp, boolean boss) {
        double m = 1;
        if (boss) {
            m *= Math.max(0, 1 - c("shroudedPercent") * flames.size() / 100.0);
            if (protectorActive()) m *= 1 - c("protectorPercent") / 100.0;
        }
        if (p != null) {
            if (innerChaos(p)) m *= 1 + c("innerChaosPercent") / 100.0;
            if (swordActive(p)) m *= 1 - c("swordPercent") / 100.0;
            int balance = hexStacks(PAD_E2);
            if (balance > 0 && p.getHitpoints() < p.getMaxHitpoints() * c("balanceThreshold") / 100.0) m *= 1 + c("balancePercent") * balance / 100.0;
            if (inInfernal(p)) m *= Math.max(0, 1 - c("chokingModifierPercent") * chokingStacks(p) / 100.0);
        }
        return lp * m;
    }

    boolean inInfernal(Player p) { return z.inInfernus(p) || z.inLastStand(p); }
    int chokingStacks(Player p) { Integer n = choking.get(p); return n == null ? 0 : n; }

    /** Inner Chaos: once the H rune (pad 3) is active, players within the 13x13 area of any hexed rune. */
    boolean innerChaos(Player p) {
        if (!padActive(PAD_H) || !z.inCrater(p)) return false;
        WorldTile s = src(p);
        for (int i = 0; i < 6; i++) if (padActive(i) && Native950BZamorakArena.chebyshev(s, Native950BZamorakArena.PADS[i]) <= c("innerChaosRadius")) return true;
        return false;
    }

    boolean swordActive(Player p) {
        long[] s = sword.get(p);
        return s != null && now() < s[0] && z.inCrater(p) && Native950BZamorakArena.chebyshev(src(p), Native950BZamorakArena.SWORD) <= c("swordRadius");
    }

    /** Sword of Edicts ("Check"): the V edict's 30-second siphon, 60-second cooldown. */
    String useSword(Player p) {
        if (!padActive(PAD_V)) return "The Sword of Edicts has no defensive power to siphon yet.";
        long[] s = sword.get(p);
        if (s != null && now() < s[1]) return "The Sword of Edicts needs more time before you can siphon it again.";
        sword.put(p, new long[]{now() + c("swordTicks"), now() + c("swordCooldownTicks")});
        return "You siphon the dwindling defensive power from the Sword of Edicts.";
    }

    boolean protectorActive() {
        return protector != null && !protector.isDead() && !protector.hasFinished() && z.boss != null
            && Native950BZamorakArena.toFootprint(z.source(protector), Native950BZamorakArena.BOSS_HOME, 5) <= 3;
    }

    boolean busy() { return decimating; }

    // ================================================================= specials
    List<Player> crater() { return z.crater(); }

    /** "This world will burn" (transcript text). Two melee hits (closer = more), then a black-fire line toward a random target. */
    void flames() {
        Native950BZamorakVoice.say(z, "This world will burn");   // BOSSAUTH zamorak: Transcript text (no full stop) + voice 54729
        Native950BZamorakVisuals.flames(z.fight);   // BOSSES10-VIS: seq 34910 (struct 524) + spots 7720/7686
        for (Player p : crater()) {
            z.fight.hitLater(p, falloff("Flames of Zamorak impact"), z.table.telegraphTicks("Flames of Zamorak impact"));
            z.fight.hitLater(p, falloff("Flames of Zamorak wings"), z.table.telegraphTicks("Flames of Zamorak wings"));
        }
        List<Player> targets = crater();
        if (targets.isEmpty()) return;
        Player target = random().pick(targets);
        for (WorldTile t : line(src(target))) flames.add(key(t));
    }

    Native950BossAttack falloff(String name) {
        final Native950BossAttack base = attack(name);
        return Native950BossAttack.of(base.type()).name(name).prayer(base.prayer()).accuracy(base.accuracy()).telegraphTicks(base.telegraphTicks())
            .lifePoints((l, r) -> {
                double rolled = base.roll(l, r);
                int d = Math.max(0, l.distanceToNpc());
                return rolled * Math.max(0.1, 1 - c("flamesFalloffPercentPerTile") * d / 100.0);
            }).onLand(this::hexes).build();
    }

    /** Tiles from the edge of Zamorak's footprint to the target's tile (the black flames). */
    List<WorldTile> line(WorldTile to) {
        List<WorldTile> out = new ArrayList<WorldTile>();
        WorldTile home = Native950BZamorakArena.BOSS_HOME;
        int cx = home.getX() + 2, cy = home.getY() + 2, dx = to.getX() - cx, dy = to.getY() - cy;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        for (int i = 1; i <= steps; i++) {
            WorldTile t = new WorldTile(cx + (int) Math.round(dx * (double) i / steps), cy + (int) Math.round(dy * (double) i / steps), 0);
            if (Native950BZamorakArena.toFootprint(t, home, 5) == 0) continue;
            out.add(t);
        }
        return out;
    }

    /** "Step into the dark... Meet your death." (transcript) Symbols, then Infernus, a demon per player, and Decimate charging. */
    void tomb() {
        Native950BZamorakVoice.say(z, "Step into the dark... Meet your death.");   // BOSSAUTH zamorak: Transcript capitalisation + voice 54912
        Native950BZamorakVisuals.tomb(z.fight);   // BOSSES10-VIS: seq 34904 (struct 3439) + spot 7709
        final List<Player> targets = crater();
        List<Integer> symbols = new ArrayList<Integer>();
        for (int i = 0; i < 6; i++) symbols.add(i);
        for (int i = symbols.size() - 1; i > 0; i--) Collections.swap(symbols, i, random().between(0, i));
        int n = 0;
        for (Player p : targets) {
            int s = symbols.get(n++ % 6);
            tombSymbol.put(p, s);
            z.fight.graphic(p, Native950BZamorakArena.SYMBOL_SPOT[s]);
        }
        tombActive = !targets.isEmpty();
        final int epoch = z.epoch;
        z.battle.after(c("tombDelayTicks"), "Zamorak Infernal Tomb", b -> {
            if (epoch != z.epoch || !z.open()) { tombActive = false; tombSymbol.clear(); return; }
            int i = 0;
            for (Player p : targets) {
                if (!z.inCrater(p) || !tombSymbol.containsKey(p)) { tombSymbol.remove(p); continue; }
                tombReturn.put(p, src(p));
                WorldTile a = Native950BZamorakArena.INFERNUS_ARRIVAL;
                z.fight.relocate(p, z.tile(new WorldTile(a.getX(), a.getY() + (i++ % 3) - 1, 0)), Native950BossFight.Relocate.TELEPORT);
                enterInfernus(p);
                spawnDemon(true, null);
            }
            if (tombSymbol.isEmpty()) tombActive = false;
            showSymbols();
            decimate(true);
        });
    }

    void showSymbols() {
        for (int i = 0; i < 6; i++) z.fight.tileGraphic(z.tile(Native950BZamorakArena.SYMBOLS[i]), Native950BZamorakArena.SYMBOL_LOOP[i]);
    }

    void tombTick() {
        if (!tombActive) return;
        if ((now() & 3) == 0) showSymbols();
        boolean all = z.enrage >= c("enrageTombAllPads") && tombSymbol.size() > 1;
        List<Player> onOwn = new ArrayList<Player>();
        for (Player p : new ArrayList<Player>(tombSymbol.keySet())) {
            if (!z.live(p)) { tombSymbol.remove(p); tombReturn.remove(p); continue; }
            if (!z.inInfernus(p)) continue;
            WorldTile s = src(p);
            for (int i = 0; i < 6; i++) if (s.matches(Native950BZamorakArena.SYMBOLS[i])) {
                if (i == tombSymbol.get(p)) onOwn.add(p);
                else wrongSymbol(p);
            }
        }
        if (all ? onOwn.size() == tombSymbol.size() : !onOwn.isEmpty())
            for (Player p : onOwn) escapeTomb(p);
        if (tombSymbol.isEmpty()) tombActive = false;
    }

    void wrongSymbol(Player p) {
        Long told = wrongTold.get(p);
        if (told != null && now() - told < 3) return;
        wrongTold.put(p, now());
        for (Player q : z.members()) z.fight.hit(q, fixed("Infernal Tomb wrong symbol", z.table.attack("Infernal Tomb wrong symbol").maxLifePoints() * Native950BZamorakRules.damageScale(z.mode, z.enrage), Native950BossAttack.Hardness.SOFT, false));
    }

    void escapeTomb(Player p) {
        tombSymbol.remove(p);
        WorldTile back = tombReturn.remove(p);
        z.fight.relocate(p, z.tile(back == null ? Native950BZamorakArena.ARRIVAL : back), Native950BossFight.Relocate.TELEPORT);
    }

    /** "CHAOS, UNFETTERED!" Overheads dropped for 3 s, then a barrage on the main target's position. */
    void cage(boolean red) {
        Native950BZamorakVoice.say(z, "CHAOS, UNFETTERED!");
        Native950BZamorakVisuals.cage(z.fight);   // BOSSES10-VIS: seq 34905 (struct 3705) + spot 7721
        List<Player> arena = crater();
        if (arena.isEmpty()) return;
        for (Player p : arena) {
            if (p.getPrayer() != null && p.getPrayer().hasPrayersOn()) p.getPrayer().closeAllPrayers();
            Native950BossPlayer.disablePrayers(p, c("cagePrayerTicks"));
            prayersOff.put(p, now() + c("cagePrayerTicks"));   // BOSSAUTH zamorak: the 37423 debuff entry with its countdown (off in buffs())
            Native950BossPresentation.buff(p, BUFF_PRAYERS_OFF, c("cagePrayerTicks"));
        }
        final Player target = z.fight.target() != null && arena.contains(z.fight.target()) ? z.fight.target() : random().pick(arena);
        final WorldTile centre = src(target);
        if (red) z.auto(c("autoSpeedShield"), false);   // "an auto-attack will land at the same time he uses this special attack" (the Cage keeps the body)
        final int epoch = z.epoch;
        // BOSSES10-VIS: the barrage lands on seq 34905's three barrage sounds (cycles 141/194/235 -> ticks 5/6/8, APX-zamorak-5)
        int[] at = {c("cageBarrage1Ticks"), c("cageBarrage2Ticks"), c("cageBarrage3Ticks")};
        for (int i = 1; i <= c("cageHits"); i++) {
            int delay = i <= at.length ? at[i - 1] : at[at.length - 1] + c("cageIntervalTicks") * (i - at.length);
            z.battle.after(delay, "Zamorak Adrenaline Cage", b -> { if (epoch == z.epoch && z.open()) cageHit(target, centre); });
        }
    }

    /**
     * BOSSAUTH zamorak: the barrage is the TARGET's alone - Undercity/Strategies rev 37163315 "Adrenaline Cage": "the targeted
     * player will be subjected to additional attacks as indicated with a yellow circle around them. If the target runs away
     * from this circle, they'll take soft typeless damage, have their adrenaline drained by 10% ... If standing in the circle,
     * the hits only deal magic damage." (master split it over everyone inside and, with nobody inside, hit the whole crater.)
     */
    void cageHit(Player target, WorldTile centre) {
        if (target == null || !z.inCrater(target)) return;
        if (Native950BZamorakArena.chebyshev(src(target), centre) <= c("cageRadius")) z.fight.hit(target, attack("Adrenaline Cage barrage"));
        else z.fight.hit(target, attack("Adrenaline Cage escape"));
    }

    /** "I will tear you asunder!" Charge; one stun per player (then a damage requirement) or a stun past half releases it. */
    void decimate(boolean tomb) {
        if (decimating) return;
        Native950BZamorakVoice.say(z, "I will tear you asunder!");
        Native950BZamorakVisuals.charge(z.fight);   // BOSSES10-VIS: seq 34911 (struct 3523, loops) + spots 7729/7728
        decimating = true;
        decimateStart = now();
        stuns = 0;
        damageAfterStuns = 0;
        // BOSSAUTH zamorak: "The player must stun Zamorak equal to the number of players in the arena ... If one or more players die
        // before the mechanic, the amount of stuns required decreases as they are no longer in the arena." (Undercity/Strategies
        // rev 37163315, Decimate & Chaos Blast) - players in the crater, not every member (master counted Infernus too).
        stunsNeeded = Math.max(1, crater().size());
        z.fight.setDefences(Native950BossDefences.builder().stunImmune(false).bindImmune(true).poisonImmune(true).build());
    }

    void decimateStun(Player source) {
        if (!decimating) return;
        stuns++;
        if (now() - decimateStart >= c("decimateFullTicks") / 2) launch();
    }

    void decimateDamage(Player source, double lp) {
        if (!decimating || stuns < stunsNeeded) return;
        damageAfterStuns += lp;
        if (damageAfterStuns >= (double) c("decimateDamagePerPlayer") * stunsNeeded) launch();
    }

    void decimateTick() { if (decimating && now() - decimateStart >= c("decimateFullTicks")) launch(); }

    void launch() {
        if (!decimating) return;
        decimating = false;
        double fraction = Math.min(1.0, (now() - decimateStart) / (double) c("decimateFullTicks"));
        z.fight.setDefences(Native950BossProfiles.defences(Native950BZamorakRules.KEY, Native950BZamorakFight.BOSS));
        Native950BZamorakVoice.say(z, "FEEL THE RAGE OF A GOD");
        Native950BZamorakVisuals.release(z.fight);   // BOSSES10-VIS: seq 34912 + spot 7696
        for (Player p : z.members()) if (z.inCrater(p) || z.inInfernus(p)) z.fight.hit(p, attack("Decimate", fraction));
        z.fight.setNextAttack(z.c("autoSpeed"));
    }

    /** "You're already dead." Red markings + outside, a rotating sludge ring; no Infernus or pads meanwhile. */
    void destruction() {
        Native950BZamorakVoice.say(z, "You're already dead.");
        Native950BZamorakVisuals.destruction(z.fight);   // BOSSES10-VIS: seq 34903 (struct 26) + spot 7719
        rodActive = true;
        rodStart = now();
        rodEnd = now() + c("rodTicks");
        sludgeAngle = random().unit() * Math.PI * 2;
        sludgeDirection = random().chance(0.5) ? 1 : -1;
        sludgeHits.clear();
    }

    void destructionTick() {
        if (!rodActive) return;
        if (now() >= rodEnd) { rodActive = false; return; }
        long t = now() - rodStart;
        if (t > 0 && t % 8 == 0 && random().chance(0.5)) sludgeDirection = -sludgeDirection;   // "will sometimes change direction"
        sludgeAngle += sludgeDirection * Math.PI / 8;
        WorldTile home = Native950BZamorakArena.BOSS_HOME;
        double cx = home.getX() + 2, cy = home.getY() + 2;
        for (Player p : crater()) {
            WorldTile s = src(p);
            int d = Native950BZamorakArena.toFootprint(s, home, 5);
            if (d <= c("rodInner") || d >= c("rodOuter")) { if (t % 2 == 0) z.fight.hit(p, attack("Rune of Destruction marking")); continue; }
            double a = Math.atan2(s.getY() - cy, s.getX() - cx), diff = Math.abs(Math.IEEEremainder(a - sludgeAngle, Math.PI * 2));
            if (diff <= Math.PI / 8) {
                z.fight.hit(p, attack("Rune of Destruction sludge"));
                int hits = sludgeHits.containsKey(p) ? sludgeHits.get(p) + 1 : 1;
                if (hits >= 2) { z.fight.stun(p, c("rodSludgeStunTicks")); hits = 0; }
                sludgeHits.put(p, hits);
            }
        }
    }

    void cancelSpecials() {
        if (decimating) {
            decimating = false;
            z.fight.setDefences(Native950BossProfiles.defences(Native950BZamorakRules.KEY, Native950BZamorakFight.BOSS));
            z.fight.animate(Native950BZamorakVisuals.SEQ_RELEASE);   // BOSSES10-VIS: leave the looping curl (priority 35) - no burst, no damage
        }
        rodActive = false;
    }

    // ================================================================= pads, witch, coven, traps
    void summonWitch() {
        witch = z.battle.spawn(Native950BZamorakFight.WITCH, Native950BZamorakArena.WITCH,
            z.profile(Native950BZamorakFight.WITCH, Native950BZamorakRules.witchLp(z.enrage)), new Native950BZamorakAdds.Witch(z));
        witchAlive = true;
    }

    void witchDied(NPC n) { if (n == witch) { witchAlive = false; witch = null; } }

    void padTick() {
        if (z.stage != Native950BZamorakFight.Stage.FIGHT || z.bar != Native950BZamorakFight.Bar.GREY) { chargingPad = -1; return; }
        int standing = -1; Player by = null;
        for (Player p : crater()) {
            WorldTile s = src(p);
            for (int i = 0; i < 6; i++) if (!padActive(i) && Native950BZamorakArena.chebyshev(s, Native950BZamorakArena.PADS[i]) <= 1) { standing = i; by = p; break; }
            if (standing >= 0) break;
        }
        if (standing < 0) { chargingPad = -1; chargeTicks = 0; return; }
        if (witchAlive || rodActive) {
            Long told = blockedTold.get(by);
            if (told == null || now() - told >= 10) { blockedTold.put(by, now()); warn(by, BLOCKED); }
            chargingPad = -1; chargeTicks = 0;
            return;
        }
        if (standing != chargingPad) { chargingPad = standing; chargeTicks = 0; }
        if (++chargeTicks >= c("padChargeTicks")) activatePad(standing, by);
    }

    void activatePad(int pad, Player by) {
        chargingPad = -1; chargeTicks = 0;
        padPhase[pad] = z.phase + 1;
        padOrder.add(pad);
        z.fight.tileGraphic(z.tile(Native950BZamorakArena.PADS[pad]), Native950BZamorakArena.SYMBOL_SPOT[pad]);
        z.tell("As you restore the Edict, Zamorak draws the remaining power from the rune, draining it and enrages.");
        for (Player p : z.members()) Native950BossPlayer.addAdrenaline(p, 1000);
        z.padCharged(pad, by);
        Native950BZamorakVisuals.siphon(z.fight, pad);   // BOSSES10-VIS: seq 34895 + the rune's symbol one-shot on Zamorak
        if (pad == PAD_H) spawnCoven();
        if (padActive(PAD_V)) spawnTraps();
    }

    void spawnCoven() {
        if (lifeweaver != null || protector != null) return;   // "Unlike the other hexes, this does not stack."
        lifeweaver = z.battle.spawn(Native950BZamorakFight.LIFEWEAVER, Native950BZamorakArena.LIFEWEAVER, z.profile(Native950BZamorakFight.LIFEWEAVER, 20000), new Native950BZamorakAdds.Coven(z, false));
        protector = z.battle.spawn(Native950BZamorakFight.PROTECTOR, Native950BZamorakArena.PROTECTOR, z.profile(Native950BZamorakFight.PROTECTOR, 20000), new Native950BZamorakAdds.Coven(z, true));
    }

    void covenTick() {
        if (lifeweaver == null || lifeweaver.isDead() || lifeweaver.hasFinished() || z.fight == null || z.stage != Native950BZamorakFight.Stage.FIGHT) return;
        if (Native950BZamorakArena.toFootprint(z.source(lifeweaver), Native950BZamorakArena.BOSS_HOME, 5) > 3) return;
        if (now() < covenHealAt) return;
        covenHealAt = now() + c("covenHealTicks");
        z.fight.heal(c("covenHeal"));
    }

    void spawnTraps() {
        traps.clear();
        for (WorldTile pad : Native950BZamorakArena.PADS) traps.add(key(pad));
        int placed = 0, tries = 0;
        while (placed < c("trapCount") && tries++ < 400) {
            WorldTile t = new WorldTile(random().between(1504, 1569), random().between(1696, 1758), 0);
            if (!Native950BossAreas.floorFree(t, 1) || Native950BZamorakArena.toFootprint(t, Native950BZamorakArena.BOSS_HOME, 5) == 0) continue;
            if (traps.add(key(t))) placed++;
        }
    }

    void trapTick() {
        if (traps.isEmpty()) return;
        for (Player p : crater()) {
            if (!traps.remove(key(src(p)))) continue;
            if (swordActive(p)) continue;   // "Also protects against the damage, stun and bind when setting off Chaos Traps."
            z.fight.hit(p, attack("Chaos trap"));
        }
    }

    // ================================================================= Infernus and Choking
    void enterInfernus(Player p) {
        int stacks = Math.min(c("chokingMaxStacks"), chokingStacks(p) + 1);
        choking.put(p, stacks);
        chokingNext.put(p, now() + c("chokingIntervalTicks"));
        int[] f = flameStacks.remove(p);
        if (f != null && f[0] > 0) erupt(p, f[0]);   // "Jumping into Infernus while possessing the bar causes it to explode immediately"
    }

    void chokingTick() {
        for (Player p : z.members()) {
            if (!inInfernal(p)) continue;
            Long due = chokingNext.get(p);
            if (due == null) { chokingNext.put(p, now() + c("chokingIntervalTicks")); continue; }
            if (now() < due) continue;
            chokingNext.put(p, now() + c("chokingIntervalTicks"));
            final int[] range = Native950BZamorakRules.chokingRange(chokingStacks(p));
            z.battle.hazardHit(p, Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Choking").hardness(Native950BossAttack.Hardness.SOFT).range(range[0], range[1]).build());
        }
    }

    /** The arena rift / Infernus portal (the authentic alternative to the unbound extra action button). */
    String enterRefusal(Player p) {
        if (z.stage == Native950BZamorakFight.Stage.DONE) return null;
        if (rodActive) return "The Rune of Destruction prevents you from moving between the realms.";
        return null;
    }
    String leaveRefusal(Player p) {
        if (tombSymbol.containsKey(p)) return "You must step into your own rune symbol to escape Infernus.";
        return null;
    }

    // ================================================================= flames pickup and eruption
    void flamesTick() {
        for (Player p : crater()) {
            if (!flames.remove(key(src(p)))) continue;
            int[] f = flameStacks.get(p);
            if (f == null) { f = new int[]{0, (int) (now() + c("flamesEruptionTicks"))}; flameStacks.put(p, f); }
            f[0]++;
        }
        for (Player p : new ArrayList<Player>(flameStacks.keySet())) {
            int[] f = flameStacks.get(p);
            if (!z.live(p)) { flameStacks.remove(p); continue; }
            if (now() >= f[1]) { flameStacks.remove(p); erupt(p, f[0]); }
        }
    }

    void erupt(Player p, int stacks) {
        if (z.fight == null || stacks <= 0) return;
        double lp = z.table.attack("Flames of Zamorak eruption").maxLifePoints() * stacks * Native950BZamorakRules.damageScale(z.mode, z.enrage);
        z.fight.hit(p, fixed("Flames of Zamorak eruption", lp, Native950BossAttack.Hardness.SOFT, false));
    }

    // ================================================================= demons
    void spawnDemon(boolean inInfernus, Player fixated) {
        WorldTile at = inInfernus ? Native950BZamorakArena.DEMON_SPAWN : Native950BZamorakArena.DEMON_EXITS[random().between(0, 2)];
        int lp = Native950BZamorakRules.demonLp(z.enrage) * (inInfernus ? 1 : c("demonEscapeMultiplier"));
        demons.add(z.battle.spawn(Native950BZamorakFight.DEMON, at, z.profile(Native950BZamorakFight.DEMON, lp), new Native950BZamorakAdds.Demon(z, inInfernus, fixated)));
    }

    /** A demon reached the portal: it enters Gielinor with double life points and fixates on a random player. */
    void demonEscaped(NPC n) {
        demons.remove(n);
        z.battle.remove(n);
        List<Player> arena = crater();
        List<Player> pool = arena.isEmpty() ? z.infernus() : arena;
        Player fixated = pool.isEmpty() ? null : random().pick(pool);
        spawnDemon(false, fixated);
        if (fixated != null) warn(fixated, FIXATED);
    }

    void demonDied(NPC n) { demons.remove(n); }

    // ================================================================= phase 7: Zamorak's last stand
    /** Called from lethal(): survive at 1, then the script moves everyone to Infernus next tick. */
    void startLastStand() {
        if (last != Last.NONE) return;
        last = Last.PENDING;
        z.fight.setInvulnerable(true);
        cancelSpecials();
        tombActive = false;
    }

    void beginLastStand() {
        z.stage = Native950BZamorakFight.Stage.LAST_STAND;
        z.epoch++;
        Native950BZamorakVoice.say(z, "You think you've won? It will never be over until you lay broken!");
        int lp = Native950BZamorakRules.phaseSevenLp(z.enrage, z.team);
        z.fight.setProfile(z.profile(Native950BZamorakFight.BOSS, lp), false);
        z.fight.setHome(z.tile(Native950BZamorakArena.LAST_BOSS));
        z.fight.teleport(z.tile(Native950BZamorakArena.LAST_BOSS));
        z.fight.setInvulnerable(true);
        int i = 0;
        for (Player p : z.members()) {
            WorldTile a = Native950BZamorakArena.LAST_ARRIVAL;
            z.fight.relocate(p, z.tile(new WorldTile(a.getX() - (i % 3), a.getY() + (i++ / 3), 0)), Native950BossFight.Relocate.TELEPORT);
            enterInfernus(p);
        }
        for (int r = 0; r < 6; r++)
            runes[r] = z.battle.spawn(Native950BZamorakFight.RUNE, Native950BZamorakArena.LAST_RUNES[r], z.profile(Native950BZamorakFight.RUNE, Native950BZamorakRules.runeLp(z.team)), new Native950BZamorakAdds.Rune(z, r));
        lastDemon();
        last = Last.MAGIC;
        lastMagic = 0;
        lastAt = now() + c("autoSpeed");
    }

    void lastDemon() {
        List<Player> here = z.members();
        Player fixated = here.isEmpty() ? null : random().pick(here);
        demons.add(z.battle.spawn(Native950BZamorakFight.DEMON, Native950BZamorakArena.LAST_DEMON, z.profile(Native950BZamorakFight.DEMON, Native950BZamorakRules.demonLp(z.enrage)), new Native950BZamorakAdds.Demon(z, false, fixated)));
        if (fixated != null) warn(fixated, FIXATED);
    }

    boolean stumbling() { return last == Last.STUMBLE && !z.fight.invulnerable(); }

    List<Player> lastPlayers() { return z.lastStand(); }

    void lastStandTick() {
        if (last == Last.MAGIC && now() >= lastAt) {
            int land = z.table.telegraphTicks("Magic auto-attack");
            Native950BZamorakVisuals.autoCast(z.fight, true, c("autoSpeed"));   // BOSSES10-VIS: the phase-7 fireballs
            for (Player p : lastPlayers()) { z.fight.hitLater(p, attack("Magic auto-attack"), land); Native950BZamorakVisuals.autoProjectile(z.fight, p, true, c("autoSpeed"), land); }
            lastAt = now() + c("autoSpeed");
            if (++lastMagic >= c("phase7MagicAttacks")) startCharging();
        } else if (last == Last.CHARGING) {
            if (now() >= interruptedUntil)
                charge = (int) Math.min(c("phase7ChargeCap"), charge + Math.round(c("phase7ChargePerTick") * Native950BZamorakRules.damageScale(z.mode, z.enrage)));
        } else if (last == Last.STUMBLE) stumbleTick();
    }

    void startCharging() { startCharging(true); }

    /** @param visualNow false when a blast played this tick: the charge's curl follows two ticks later (visual only). */
    void startCharging(boolean visualNow) {
        last = Last.CHARGING;
        progress = 0;
        required.clear();
        int count = Math.min(6, z.team <= 1 ? c("phase7SoloRunes") : z.team);
        List<Integer> order = new ArrayList<Integer>();
        for (int i = 0; i < 6; i++) order.add(i);
        for (int i = order.size() - 1; i > 0; i--) Collections.swap(order, i, random().between(0, i));
        required.addAll(order.subList(0, count));
        z.tell("<col=ff0000>Zamorak begins to conjure a world ending attack.</col>");
        final int epoch = z.epoch;
        // BOSSES10-VIS: the world-ending charge reuses the Decimate channel (a charged hit growing with time, struct 3708)
        if (visualNow) Native950BZamorakVisuals.charge(z.fight);
        else z.battle.after(2, "Zamorak charge visual", b -> { if (epoch == z.epoch && last == Last.CHARGING && z.fight != null) Native950BZamorakVisuals.charge(z.fight); });
        for (int k = 0; k < required.size(); k++) {
            final int rune = required.get(k);
            // "a set amount of runes will fly towards Zamorak": the rune's symbol flies to him, then shows on him
            z.battle.after(1 + 2 * k, "Zamorak rune indicator", b -> {
                if (epoch != z.epoch || z.fight == null) return;
                NPC from = runes[rune];
                Native950BossFight rf = from == null ? null : z.battle.fight(from);
                int flight = rf == null || from.isDead() ? 0 : Native950BZamorakVisuals.runeToZamorak(rf, z.boss, Native950BZamorakArena.SYMBOL_SPOT[rune], 2);
                if (flight <= 0) z.fight.graphic(Native950BZamorakArena.SYMBOL_SPOT[rune]);
                else z.battle.after(flight, "Zamorak rune indicator lands", c2 -> { if (epoch == z.epoch && z.fight != null) z.fight.graphic(Native950BZamorakArena.SYMBOL_SPOT[rune]); });
            });
        }
    }

    /** A rune's life points reached 0: the right one weakens the connection, a wrong one discharges; it revives stronger. */
    void runeDisrupted(int rune) {
        disruptions[rune]++;
        final NPC n = runes[rune];
        final int lp = Native950BZamorakRules.runeReviveLp(z.team, disruptions[rune], z.enrage);
        z.battle.after(1, "Zamorak rune revives", b -> { Native950BossFight f = z.battle.fight(n); if (f != null && !n.isDead()) f.setProfile(z.profile(Native950BZamorakFight.RUNE, lp), false); });
        if (last != Last.CHARGING || progress >= required.size()) return;
        int expected = required.get(progress);
        if (rune == expected || Native950BZamorakArena.sameLetter(rune, expected) && !required.subList(0, progress).contains(rune)) {
            progress++;
            interruptedUntil = now() + (z.enrage >= c("enrageInterruptShort") ? c("phase7InterruptTicksHigh") : c("phase7InterruptTicks"));
            if (progress >= required.size()) sever();
            else z.tell("<col=66ff00>Zamorak's connection is weakened!</col>");
            return;
        }
        double lpHit = z.table.attack("Wrong rune discharge").maxLifePoints() * Native950BZamorakRules.damageScale(z.mode, z.enrage);
        for (Player p : lastPlayers()) z.fight.hit(p, fixed("Wrong rune discharge", lpHit, Native950BossAttack.Hardness.SOFT, false));
    }

    void sever() {
        z.tell("<col=66ff00>You sever Zamorak's connection completely! Strike now!</col>");
        last = Last.STUMBLE;
        stumbleStart = now();
        stumbleStep = 0;
        recovered = false;
        blastValue = charge;
        z.fight.setInvulnerable(false);
        Native950BZamorakVisuals.stumble(z.fight);   // BOSSES10-VIS: seq 34914 (loops) + spot 7746
    }

    void stumbleTick() {
        long t = now() - stumbleStart;
        int recover = c("phase7RecoverTicks"), small = c("phase7SmallBlasts");
        if (stumbleStep == 0 && !recovered && t >= recover - 2) { recovered = true; Native950BZamorakVisuals.recover(z.fight); }   // BOSSES10-VIS: seq 34915 + spot 7747
        if (stumbleStep == 0 && t >= recover) { stumbleStep = 1; slam(); }
        else if (stumbleStep == 1 && t >= recover + 2) { stumbleStep = 2; Native950BZamorakVisuals.blast(z.fight); blast(1.0, true); }
        else if (stumbleStep >= 2 && stumbleStep < 2 + small && t >= recover + 2 + 2L * (stumbleStep - 1)) { stumbleStep++; Native950BZamorakVisuals.smallBlast(z.fight); smallBlast(); }
        else if (stumbleStep == 2 + small && t >= recover + 2 + 2L * small + 2) { stumbleStep++; Native950BZamorakVisuals.blastEnd(z.fight); }   // BOSSES10-VIS: seq 34909 + spot 7725
        else if (t >= c("phase7StumbleTicks") && stumbleStep < 100) {
            stumbleStep = 100;
            z.fight.setInvulnerable(true);
            lastDemon();
            slam();
            final int epoch = z.epoch;
            z.battle.after(2, "Zamorak blast of energy", b -> { if (epoch == z.epoch && z.open()) { Native950BZamorakVisuals.blast(z.fight); blast(1.0, true); if (z.enrage < c("enragePhase7Retain")) charge = 0; startCharging(false); } });
        }
    }

    void slam() {
        Native950BZamorakVisuals.flames(z.fight);   // struct 3708 "Zamorak's last stand" binds seq 34910 (+ the slam's spots 7720/7686)
        for (Player p : lastPlayers()) z.fight.hit(p, falloff("Last stand slam"));
    }

    void blast(double fraction, boolean hard) {
        double lp = Math.min(c("phase7ChargeCap"), blastValue) * fraction;
        if (lp <= 0) return;
        for (Player p : lastPlayers()) z.fight.hit(p, fixed("World-ending blast", lp, hard ? Native950BossAttack.Hardness.HARD : Native950BossAttack.Hardness.SOFT, true));
    }

    /** 25-50 % of the first blast, soft typeless, "can miss, seemingly rolling against the player's magic defence". */
    void smallBlast() {
        for (Player p : lastPlayers()) {
            final double pct = random().between(c("phase7SmallBlastMinPercent"), c("phase7SmallBlastMaxPercent")) / 100.0;
            final double lp = blastValue * pct;
            if (lp <= 0) continue;
            Native950BossAttack.Builder b = Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Blast of energy").hardness(Native950BossAttack.Hardness.SOFT)
                .accuracy(Native950BossAttack.Accuracy.ROLL).defenceType(2).accuracyValue(6371).lifePoints((l, r) -> lp * taken(l.target())).onLand(this::hexes);
            if (lp * 2 > Native950BossAttack.DISPLAY_MAX) b.oversized();
            z.fight.hit(p, b.build());
        }
    }

    // ================================================================= buff bar (BOSSAUTH zamorak)
    /** Infobox Buff ids (Choking, Inner Chaos, Flames of Zamorak) and the stack varbits CS2 11077 reads for them. */
    static final int BUFF_CHOKING = 41787, BUFF_INNER_CHAOS = 41788, BUFF_FLAMES = 41806, VARBIT_CHOKING = 51494, VARBIT_FLAMES = 51509;
    /**
     * Sword of Edicts (status) 41789 (rev 36202230: "players standing near the Sword of Edicts have Sword of Edicts applied to
     * them", "Removed upon moving away from the Sword of Edicts") and "Protection prayers and deflection curses disabled" 37423
     * (debuff with a timer; the Adrenaline Cage drops overheads "for 3 seconds").
     */
    static final int BUFF_SWORD = 41789, BUFF_PRAYERS_OFF = 37423;
    /** What each member was last sent: {choking stacks, flame stacks, inner chaos 0/1, sword 0/1, prayers off 0/1}. */
    final Map<Player, int[]> shownBuffs = new IdentityHashMap<Player, int[]>();
    /** The Adrenaline Cage's prayer lock-out per player (server tick it ends), for the 37423 debuff entry. */
    final Map<Player, Long> prayersOff = new IdentityHashMap<Player, Long>();

    /**
     * BOSSAUTH zamorak: the player buff/debuff bar. Choking (wiki: "1 stack is applied to players when they teleport to Infernus",
     * "Removed upon leaving the encounter"), Flames of Zamorak (while black-flame stacks are held, until the eruption) and Inner
     * Chaos ("Removed upon moving away from the Hexed Rune"; "cleared after killing Zamorak"). Stack counts ride the varbits
     * the client's stack script reads. Shrouded in flames is a TARGET status (on Zamorak): no player-bar entry (LIMIT).
     */
    void buffs(boolean done) {
        for (Player p : z.members()) {
            int[] was = shownBuffs.get(p);
            if (was == null) shownBuffs.put(p, was = new int[5]);
            int[] f = flameStacks.get(p);
            Long off = prayersOff.get(p);
            int offTicks = off == null ? 0 : (int) Math.max(0, off - now());
            int[] now = done ? new int[5] : new int[]{chokingStacks(p), f == null ? 0 : f[0], innerChaos(p) ? 1 : 0, swordActive(p) ? 1 : 0, offTicks > 0 ? 1 : 0};
            entry(p, BUFF_CHOKING, VARBIT_CHOKING, was[0], now[0]);
            entry(p, BUFF_FLAMES, VARBIT_FLAMES, was[1], now[1]);
            entry(p, BUFF_INNER_CHAOS, -1, was[2], now[2]);
            entry(p, BUFF_SWORD, -1, was[3], now[3]);
            if (now[4] <= 0 && Native950BossHud.shownBuffs(p).contains(BUFF_PRAYERS_OFF)) Native950BossPresentation.clearBuff(p, BUFF_PRAYERS_OFF);   // shown by cage()
            if (offTicks <= 0) prayersOff.remove(p);
            System.arraycopy(now, 0, was, 0, 5);
        }
        shownBuffs.keySet().retainAll(z.members());
        prayersOff.keySet().retainAll(z.members());
    }

    private static void entry(Player p, int struct, int varbit, int was, int now) {
        if (was == now) return;
        if (now <= 0) { Native950BossPresentation.clearBuff(p, struct); if (varbit >= 0) Native950BossPresentation.var(p, varbit, 0, true); return; }
        if (varbit >= 0) Native950BossPresentation.var(p, varbit, now, true);
        if (was <= 0) Native950BossPresentation.buff(p, struct, 0);
    }

    // ================================================================= per-tick driver and cleanup
    void tick() {
        if (last == Last.PENDING && z.stage == Native950BZamorakFight.Stage.FIGHT) { beginLastStand(); return; }
        if (z.stage == Native950BZamorakFight.Stage.FIGHT) {
            padTick();
            decimateTick();
            tombTick();
            destructionTick();
            covenTick();
            trapTick();
            flamesTick();
        }
        if (z.stage == Native950BZamorakFight.Stage.FIGHT || z.stage == Native950BZamorakFight.Stage.LAST_STAND) chokingTick();
    }

    void forget(Player p) {
        tombSymbol.remove(p); tombReturn.remove(p); flameStacks.remove(p); sludgeHits.remove(p); chokingNext.remove(p);
    }

    void clearAll() {
        decimating = false; rodActive = false; tombActive = false;
        tombSymbol.clear(); tombReturn.clear(); flames.clear(); flameStacks.clear(); traps.clear(); sludgeHits.clear();
        last = last == Last.NONE ? Last.NONE : Last.NONE;
    }

    Map<String, Object> snapshot() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("pads", java.util.Arrays.toString(padPhase)); m.put("order", padOrder); m.put("witch", witchAlive); m.put("flames", flames.size());
        m.put("traps", traps.size()); m.put("decimating", decimating); m.put("tomb", tombSymbol.size()); m.put("rod", rodActive); m.put("last", last);
        m.put("charge", charge); m.put("progress", progress + "/" + required.size());
        return m;
    }
}

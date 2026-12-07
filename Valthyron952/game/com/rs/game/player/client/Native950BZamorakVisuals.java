package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.Locale;

/**
 * BOSSES10-VIS zamorak: every animation, spot animation and projectile of Zamorak, Lord of Chaos and his adds, with the
 * 950-cache evidence for each id (report: {@code temp/bosses10/status/v-zamorak-report.md}; rows: presentation.tsv).
 * Only facade calls ({@link Native950BossFight#animate}, {@code graphic}, {@code projectile}) - every id is a
 * presentation.tsv row, so the same id from other code stays refused.
 *
 * <h3>Where the ids come from</h3>
 * <ul>
 * <li><b>Zamorak</b> (23762, render 4639, stand 34891): an animaya NPC whose keyframe sets (SeqType opcode 25 -> index 56,
 * bytes 1-2 of file 0) all sit on skeleton <b>5186</b>. The whole cache has exactly 25 sequences on that skeleton,
 * 34891..34915 - so every candidate is render-compatible by construction and nothing else can be. CACHE-PROVEN roles: the
 * boss-tactics structs of enum 11982 (Beasts 46290 p4831) name 34903 Rune of Destruction (struct 26), 34904 Infernal Tomb
 * (3439), 34905 Chaos blast = Adrenaline Cage (3705), 34910 Flames of Zamorak and the last-stand slam (524, 3708), 34911
 * Decimate (3523). INFERRED roles (timing, allocation, sound): see each constant.</li>
 * <li><b>Spot animations</b>: one FX batch, models 126187..126211 animated by legacy frame archives 33019..33044 (created
 * in model order), spot ids 7686..7747, legacy sequences 34920..34944 allocated right after Zamorak's skeleton block.
 * Where a spot's own sequence has exactly the frame length of a Zamorak sequence it is that sequence's body effect
 * (7719..7725 against 34903/34910/34905..34909 in the same order; 7745..7747 against 34913..34915).</li>
 * <li><b>Chaos Demon</b> (25086, render 4630, stand 29876 on skeleton 5183; the rig's 9 sequences are 29876 and
 * 34821..34828): Chronozon 14550/17342 (same render 4630) carries the typed NPC params 2098 (ANIMATION) = 34828 and 3325
 * (SPOTANIM) = 7661 - every param-2098 value in the cache is a death sequence (loop offset 1, "hold the last pose"), and
 * 34828/7661's sequence 34832 are both 150 cycles with loop offset 1.</li>
 * <li><b>Chaos witch channeller</b> 29295 (render 2699, a legacy-frame human stand): typed NPC param 2816 = weapon-family
 * struct 14938, whose ANIMATION-typed params 2914/2917 are the attack 18269 / block 18292 (the round-4 npcanim route);
 * compatibleWithRender(2699, ...) is true. The same struct on 25650/29229/29230 (render 2687, animaya) is refused.</li>
 * </ul>
 * Sequence sound tables play client-side with the sequence, so the wired sequences also bring Zamorak's own sound effects
 * (the framework itself has no SOUND primitive).
 */
final class Native950BZamorakVisuals {
    private Native950BZamorakVisuals() { }

    // ================================================================= Zamorak (render 4639, skeleton 5186)
    /** CACHE-PROVEN: boss-tactics structs 26 / 3439 / 3705 / 524+3708 / 3523, param 4835 (typed ANIMATION). */
    static final int SEQ_DESTRUCTION = 34903, SEQ_TOMB = 34904, SEQ_CAGE = 34905, SEQ_FLAMES = 34910, SEQ_DECIMATE = 34911;
    /**
     * INFERRED: the rune-pad siphon ("Zamorak retaliates and siphons the hexed rune's power"). 140 cycles = exactly the
     * rune symbols' one-shot sequence 34937 (spots 7734..7744), the only other 140-cycle sequence in the batch; 4.67 ticks
     * fit the 5-tick pause after a charge.
     */
    static final int SEQ_SIPHON = 34895;
    /**
     * INFERRED: the two auto-attacks, each in three speeds (120 / 90 / 60 cycles). Ranged (right-hand spikes) = 34896..34898,
     * magic (left-hand fireball) = 34899..34901: the spike spot family (7711..7714, sequences 34916..34919) was allocated
     * before the fireball family (7715..7718, 34920..34924) exactly as 34896.. precedes 34899..; the animaya export order
     * (sets 1496..1498 < 1499 < 1500..1502) puts 34899.. first, as "magic" sorts before "ranged"; and the wiki's
     * "longer, guttural growls" for magic match 34899..'s longer sound family (55343..55345 average 3.6 s against
     * 55349..55351 3.3 s). Speed variant: cadence 5+ ticks, 4 ticks, 3- ticks.
     */
    static final int[] SEQ_RANGED = {34896, 34897, 34898}, SEQ_MAGIC = {34899, 34900, 34901};
    /**
     * INFERRED: the chaos-blast pieces (sets 1504..1507, the modular cut of 34905): 34906 burst (180 cycles, the Cage's
     * burst sound 55352), 34907 one blast (60 cycles, the Cage's barrage sound 55354), 34909 the silent return. Used for
     * the phase-7 "1 blast of energy" + "4 blasts of energy".
     */
    static final int SEQ_BLAST = 34906, SEQ_BLAST_SMALL = 34907, SEQ_BLAST_END = 34909;
    /** INFERRED: Decimate released ("FEEL THE RAGE OF A GOD"): 90 cycles, priority 40 over Decimate's 35, a roar (54950). */
    static final int SEQ_RELEASE = 34912;
    /**
     * INFERRED: the priority-45 trio (sets 1515..1517): 34914 stumble (240 cycles, loops from 120 - "falls" then holds),
     * 34915 recover (60), 34913 defeat (330, a single one-off sound 55378): "he briefly staggers as he tries to recover
     * before noticing you run for the portal. As he leaps to catch you..."
     */
    static final int SEQ_DEFEAT = 34913, SEQ_STUMBLE = 34914, SEQ_RECOVER = 34915;

    // ================================================================= spot animations (FX batch 126187..126211)
    /** INFERRED: hand effects, 120/90/60 cycles like the auto sequences; projectiles 7714 (30 cycles on the projectile skeleton 5134) / 7718 (30 cycles, loops from 8). */
    static final int[] SPOT_RANGED_HAND = {7711, 7712, 7713}, SPOT_MAGIC_HAND = {7715, 7716, 7717};
    static final int PROJ_SPIKES = 7714, PROJ_FIREBALL = 7718;
    /** INFERRED body effects: sequence length equals the Zamorak sequence (7719 241/240, 7720 210, 7686 210 + priority 40 like 34910). */
    static final int SPOT_DESTRUCTION = 7719, SPOT_FLAMES = 7720, SPOT_FLAMES_WINGS = 7686, SPOT_TOMB = 7709;
    /** INFERRED: 7721..7725 = 330/180/60/30/60 cycles, the exact lengths of 34905..34909 in order. */
    static final int SPOT_CAGE = 7721, SPOT_BLAST = 7722, SPOT_BLAST_SMALL = 7723, SPOT_BLAST_END = 7725;
    /** INFERRED: model 126194 - 7729 (120 cycles, looping like Decimate 34911), 7728 (the 22-tick growing loop), 7696 (the 2-tick burst). */
    static final int SPOT_DECIMATE = 7729, SPOT_DECIMATE_CHARGE = 7728, SPOT_RELEASE = 7696;
    /** INFERRED: contiguous 7745..7747 = 330 / 240 (loop) / 60 cycles, the lengths of the trio 34913..34915. */
    static final int SPOT_DEFEAT = 7745, SPOT_STUMBLE = 7746, SPOT_RECOVER = 7747;

    // ================================================================= adds
    /** INFERRED attack/block (legacy demon sound families 4427..4430 / 4419..4431); death CACHE-PROVEN on the same render (Chronozon p2098/p3325). */
    static final int DEMON_ATTACK = 34824, DEMON_BLOCK = 34823, DEMON_DEATH = 34828, DEMON_DEATH_SPOT = 7661;
    /** CACHE-PROVEN: 29295 p2816 = struct 14938, 2914 = 18269 (attack, profiles.tsv attackAnim), 2917 = 18292 (block). */
    static final int CHANNELLER_ATTACK = 18269, CHANNELLER_BLOCK = 18292;

    // ================================================================= timing
    /** Release frame (client cycles) of each auto variant: the variant's own sound frame in its sequence (cache). */
    static final int[] MAGIC_RELEASE = {25, 18, 11}, RANGED_RELEASE = {39, 21, 18};
    /** APPROXIMATED: launch/arrival heights (x16 world units in the client); Zamorak throws from about two and a half tiles up. */
    static final int PROJECTILE_START = 80, PROJECTILE_END = 16, RUNE_START = 32;
    // The Adrenaline Cage barrage lands on 34905's three barrage sounds (cycles 141 / 194 / 235 -> ticks 5 / 6 / 8):
    // attacks.tsv const:cageBarrage1Ticks..3Ticks (APX-zamorak-5, read by Native950BZamorakMechanics.cage).

    /**
     * BOSSAUTH zamorak: the grey state of the secondary health bar - HUD bar 3 colour override (varp 10945). INFERRED: 3682352
     * (0x383030) is the cache default of param 8861, the bar-3 colour that struct 46256 overrides with red (0xFF3737).
     */
    static final int GREY_BAR = 3682352;

    static int variant(int cadenceTicks) { return cadenceTicks >= 5 ? 0 : cadenceTicks == 4 ? 1 : 2; }

    // ================================================================= Zamorak
    /** The auto-attack cast on the tick it starts: body sequence + hand effect of the style and cadence. */
    static void autoCast(Native950BossFight f, boolean magic, int cadenceTicks) {
        if (f == null) return;
        int v = variant(cadenceTicks);
        f.animate(magic ? SEQ_MAGIC[v] : SEQ_RANGED[v]);
        f.graphic(magic ? SPOT_MAGIC_HAND[v] : SPOT_RANGED_HAND[v]);
    }

    /** The fireball / spikes to one player: launched on the release frame, arriving before the damage tick. Returns flight ticks. */
    static int autoProjectile(Native950BossFight f, Player p, boolean magic, int cadenceTicks, int landTicks) {
        if (f == null || p == null) return 0;
        int v = variant(cadenceTicks);
        int release = magic ? MAGIC_RELEASE[v] : RANGED_RELEASE[v];
        return f.projectile(p, magic ? PROJ_FIREBALL : PROJ_SPIKES, geometry(f.npc(), p, release, landTicks));
    }

    /**
     * Geometry whose end cycle (launchDelay + distance*30/(speed/10), Native950BossPresentation) is at most
     * {@code landTicks * 30 - 1}: the projectile arrives on the tick its hit lands, at every distance.
     */
    static Native950BossPresentation.Geometry geometry(NPC from, Entity to, int release, int landTicks) {
        int size = Math.max(1, from.getSize());
        int dx = to.getX() - from.getCoordFaceX(size), dy = to.getY() - from.getCoordFaceY(size);
        int distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        int budget = Math.max(1, landTicks * 30 - 1 - release);
        int perTen = Math.max(1, (distance * 30 + budget - 1) / budget);
        return new Native950BossPresentation.Geometry(PROJECTILE_START, PROJECTILE_END, release, perTen * 10);
    }

    static void flames(Native950BossFight f) { if (f == null) return; f.animate(SEQ_FLAMES); f.graphic(SPOT_FLAMES); f.graphic(SPOT_FLAMES_WINGS); }
    static void tomb(Native950BossFight f) { if (f == null) return; f.animate(SEQ_TOMB); f.graphic(SPOT_TOMB); }
    static void cage(Native950BossFight f) { if (f == null) return; f.animate(SEQ_CAGE); f.graphic(SPOT_CAGE); }
    static void destruction(Native950BossFight f) { if (f == null) return; f.animate(SEQ_DESTRUCTION); f.graphic(SPOT_DESTRUCTION); }
    /** Decimate and the phase-7 world-ending charge: curl (looping) + the charging sphere. */
    static void charge(Native950BossFight f) { if (f == null) return; f.animate(SEQ_DECIMATE); f.graphic(SPOT_DECIMATE); f.graphic(SPOT_DECIMATE_CHARGE); }
    /** Decimate breaks: also played when a charge is cancelled so the looping curl (priority 35) is left. */
    static void release(Native950BossFight f) { if (f == null) return; f.animate(SEQ_RELEASE); f.graphic(SPOT_RELEASE); }
    /** A pad was charged: Zamorak siphons the rune (its symbol's one-shot on him). */
    static void siphon(Native950BossFight f, int pad) {
        if (f == null) return;
        f.animate(SEQ_SIPHON);
        if (pad >= 0 && pad < Native950BZamorakArena.SYMBOL_LOOP.length) f.graphic(Native950BZamorakArena.SYMBOL_LOOP[pad]);
    }
    static void stumble(Native950BossFight f) { if (f == null) return; f.animate(SEQ_STUMBLE); f.graphic(SPOT_STUMBLE); }
    static void recover(Native950BossFight f) { if (f == null) return; f.animate(SEQ_RECOVER); f.graphic(SPOT_RECOVER); }
    static void blast(Native950BossFight f) { if (f == null) return; f.animate(SEQ_BLAST); f.graphic(SPOT_BLAST); }
    static void smallBlast(Native950BossFight f) { if (f == null) return; f.animate(SEQ_BLAST_SMALL); f.graphic(SPOT_BLAST_SMALL); }
    static void blastEnd(Native950BossFight f) { if (f == null) return; f.animate(SEQ_BLAST_END); f.graphic(SPOT_BLAST_END); }
    static void defeat(Native950BossFight f) { if (f == null) return; f.animate(SEQ_DEFEAT); f.graphic(SPOT_DEFEAT); }

    /** A phase-7 rune flies its symbol to Zamorak (the "runes will fly towards Zamorak" indicator). Returns flight ticks. */
    static int runeToZamorak(Native950BossFight rune, NPC zamorak, int symbolSpot, int landTicks) {
        if (rune == null || zamorak == null) return 0;
        // APPROXIMATED heights: from the rune's symbol (about a tile up) to Zamorak's chest
        return rune.projectile(zamorak, symbolSpot, new Native950BossPresentation.Geometry(RUNE_START, PROJECTILE_START, 0, speedFor(rune.npc(), zamorak, landTicks)));
    }
    private static int speedFor(NPC from, Entity to, int landTicks) {
        int size = Math.max(1, from.getSize());
        int dx = to.getX() - from.getCoordFaceX(size), dy = to.getY() - from.getCoordFaceY(size);
        int distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        int budget = Math.max(1, landTicks * 30 - 1);
        return Math.max(1, (distance * 30 + budget - 1) / budget) * 10;
    }

    // ================================================================= adds
    static void demonAttack(Native950BossFight f) { if (f != null) f.animate(DEMON_ATTACK); }
    static void demonBlock(Native950BossFight f) { if (f != null) f.animate(DEMON_BLOCK); }
    static void demonDeath(Native950BossFight f) { if (f == null) return; f.animate(DEMON_DEATH); f.graphic(DEMON_DEATH_SPOT); }
    static void channellerBlock(Native950BossFight f) { if (f != null) f.animate(CHANNELLER_BLOCK); }

    // ================================================================= live-check preview (;;nxt boss zamorakfx ...)
    static final String USAGE = "Usage: ;;nxt boss zamorakfx <magic|ranged [cadence]|flames|tomb|cage|decimate|release|destruction|siphon <pad 1-6>"
        + "|stumble|recover|blast|smallblast|blastend|defeat|demon <attack|block|death>|seq <id>|spot <id>|proj <id>> - visuals only, no damage.";

    /** Plays one wired visual in the caller's own Zamorak encounter (unlisted ids are refused by the facade). */
    static String preview(Player p, String[] args) {
        Native950BZamorakFight z = Native950BZamorak.of(p);
        if (z == null || z.fight == null || z.boss == null || z.fight.npc() != z.boss)
            return "Enter a Zamorak encounter and kill the six channellers first (;;nxt boss zamorak tp). " + USAGE;
        if (args == null || args.length == 0) return USAGE;
        Native950BossFight f = z.fight;
        String role = args[0].trim().toLowerCase(Locale.ROOT);
        int arg = -1;
        if (args.length > 1) try { arg = Integer.parseInt(args[1].trim()); } catch (NumberFormatException e) { return USAGE; }
        switch (role) {
            case "magic": case "ranged": {
                boolean magic = role.equals("magic");
                int cadence = arg > 0 ? arg : z.c("autoSpeed");
                autoCast(f, magic, cadence);
                autoProjectile(f, p, magic, cadence, z.table.telegraphTicks(magic ? "Magic auto-attack" : "Ranged auto-attack"));
                int v = variant(cadence);
                return role + " auto (cadence " + cadence + "): seq " + (magic ? SEQ_MAGIC[v] : SEQ_RANGED[v]) + ", hand spot "
                    + (magic ? SPOT_MAGIC_HAND[v] : SPOT_RANGED_HAND[v]) + ", projectile " + (magic ? PROJ_FIREBALL : PROJ_SPIKES) + ".";
            }
            case "flames": flames(f); return "Flames of Zamorak: seq 34910, spots 7720 + 7686.";
            case "tomb": tomb(f); return "Infernal Tomb: seq 34904, spot 7709.";
            case "cage": cage(f); return "Adrenaline Cage: seq 34905, spot 7721 (barrage at ticks 5/6/8).";
            case "decimate": charge(f); return "Decimate charge: seq 34911 (loops), spots 7729 + 7728. Use 'release' to break it.";
            case "release": release(f); return "Decimate release: seq 34912, spot 7696.";
            case "destruction": destruction(f); return "Rune of Destruction: seq 34903, spot 7719.";
            case "siphon": siphon(f, Math.max(1, Math.min(6, arg < 0 ? 1 : arg)) - 1); return "Pad siphon: seq 34895 + the pad's symbol one-shot.";
            case "stumble": stumble(f); return "Phase-7 stumble: seq 34914 (loops), spot 7746. Use 'recover'.";
            case "recover": recover(f); return "Phase-7 recover: seq 34915, spot 7747.";
            case "blast": blast(f); return "Blast of energy: seq 34906, spot 7722.";
            case "smallblast": smallBlast(f); return "Small blast: seq 34907, spot 7723.";
            case "blastend": blastEnd(f); return "Blasts end: seq 34909, spot 7725.";
            case "defeat": defeat(f); return "Defeat (visual only): seq 34913, spot 7745.";
            case "demon": {
                Native950BossFight d = null;
                for (NPC n : z.mech.demons) { Native950BossFight x = z.battle.fight(n); if (x != null && !n.isDead()) { d = x; break; } }
                if (d == null) return "No live Chaos Demon in this encounter (Infernal Tomb or phase 7 spawns one).";
                String what = args.length > 1 ? args[1].trim().toLowerCase(Locale.ROOT) : "attack";
                if (what.equals("block")) demonBlock(d); else if (what.equals("death")) { d.animate(DEMON_DEATH); d.graphic(DEMON_DEATH_SPOT); } else demonAttack(d);
                return "Chaos Demon " + what + " queued.";
            }
            case "seq": if (arg < 0) return USAGE; f.animate(arg); return "Queued sequence " + arg + " on Zamorak (refused unless listed).";
            case "spot": if (arg < 0) return USAGE; f.graphic(arg); return "Queued spot " + arg + " on Zamorak (refused unless listed).";
            case "proj": if (arg < 0) return USAGE; f.projectile(p, arg, geometry(f.npc(), p, 30, 3)); return "Projectile " + arg + " to you (refused unless listed).";
            default: return USAGE;
        }
    }
}

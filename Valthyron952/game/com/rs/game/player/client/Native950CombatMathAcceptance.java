package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * r6 combatmath: the live report's early-game fight, end to end through encrypted client input.
 *
 * <p>The user's character (Attack 10, Strength 1, Defence 1) fought Lumbridge Men with a Bronze 2h:
 * the swing hit 160-190 LP every 3.6 s (Legacy auto-attack window), bare hands never hit at all, a Man
 * landed 0 or 100 LP 68% of the time (RS2 roll, 100-LP steps) and an unarmed ability press said
 * "Attack a nearby creature". This program re-creates that fight with the real router
 * ({@link Native950Interactions}), a real encrypted transport and the production combat loop with live-like
 * seeded rolls, and asserts the RS3 wiki's numbers. It uses ONLY APIs that already existed at the r6
 * baseline 029136b, so the same source compiles and runs there - and fails there, section by section:</p>
 * <ol>
 *   <li>D4 - an encrypted "Attack" click on Man 7873 with a Bronze 2h at Strength 1 in the default Full
 *       manual mode: one swing every 3 ticks ("fixed 1.8 second global cooldown", Basic attacks) of at most
 *       30 LP (AD_2h 18 x 130% x 80% hit chance x 1.10 critical = 20.6 LP, Attack (ability), Ability damage,
 *       Critical strike), each paying 9% adrenaline. Baseline: 6-tick swings of 70-210 LP.</li>
 *   <li>D4 - Revolution (encrypted op 8 on 1430:256) with an empty bar: the same basic attack and payment.</li>
 *   <li>D4 - Classic (encrypted op 9): the same basic attack every 3 ticks, and NO adrenaline ("While an
 *       ability (the basic attack) is used, you do not gain adrenaline from it", Classic Modes).
 *       Baseline: 6-tick Legacy swings still paying 9%.</li>
 *   <li>D8 - bare hands at Strength 1 (AD 3): about one punch in ten shows 10 LP, never more. Baseline:
 *       every punch 0.</li>
 *   <li>D12/D3 - every Man swing on the Defence-1, unarmoured player: RS3 hit chance 60 x 120 / 44 capped
 *       at 100% (Hit chance, Affinity), and landings spread over 0-100 LP instead of 0-or-100. Baseline:
 *       about 68% accurate, half of the landings 100 LP.</li>
 *   <li>D9 - fighting unarmed, an encrypted action-bar press of Adaptive Strike names the missing weapon.
 *       Baseline: "Attack a nearby creature before using Adaptive Strike."</li>
 *   <li>Gear gate - a Bronze 2h with a leather body (not one of the 141 roster rows) may queue Adaptive
 *       Strike. Baseline: "currently supports plain metal weapons and armour".</li>
 * </ol>
 * <p>No listener, authentication or account file. What it cannot show: no client renders here - the
 * hitsplats are proven as engine hits and the meter as varp 679 frames, not as pixels.</p>
 */
public final class Native950CombatMathAcceptance {
    private static int checks, inputs, frames;
    private static final int MAN = 7873, BRONZE_2H = 1307, LEATHER_BODY = 1129;
    /** -Dcombatmath.reportAll=true lists every failed check instead of stopping at the first (used for the baseline run). */
    private static final boolean REPORT_ALL = Boolean.getBoolean("combatmath.reportAll");
    private static int failures;
    private static void check(boolean ok, String why) {
        checks++; if (ok) return;
        if (!REPORT_ALL) throw new AssertionError(why);
        failures++; System.out.println("FAIL: " + why);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950CombatMathAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Abilities.verify();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        if (failures > 0) throw new AssertionError(failures + " of " + checks + " combat-math checks failed");
        System.out.println("PASS combat math: " + checks + " checks, " + inputs + " encrypted inputs, " + frames
                + " decoded encrypted frames; the 3-tick basic attack at 110-130% of ability damage in Full manual,"
                + " Revolution and Classic (no adrenaline in Classic), unarmed punches that land, the RS3 NPC hit"
                + " chance with life-point landings, the unarmed ability refusal and the widened melee gear gate");
        System.out.println("LIMIT: no client rendering; the Man's maximum in this tree is " + manMaxLp + " LP (wiki 8 LP once the"
                + " npccombat row is merged and Native950CombatUnits.npcMaxHitLifePoints prefers it).");
    }

    /** verify-fix: the Man's maximum as this tree's loop reads it - Native950CombatUnits.npcMaxHitLifePoints when the
     * class exists (r6 and merged trees), otherwise the 029136b rule (exact rows maxHit engine HP, legacy rows the
     * classic (maxHit/10) x 100 LP), so the same source still compiles and runs on the baseline. */
    private static int manMaxLp = -1;
    private static int manMaxHitLifePoints(Native950NpcCombatProfile profile) {
        try {
            return ((Integer) Class.forName("com.rs.game.player.client.Native950CombatUnits")
                    .getMethod("npcMaxHitLifePoints", Native950NpcCombatProfile.class).invoke(null, profile)).intValue();
        } catch (ReflectiveOperationException baseline) {
            return profile.exactMaxHit ? profile.maxHit * 10
                    : com.rs.game.player.combat.rs2.Rs2CombatFormula.scaleDamageForValthyron(profile.maxHit / 10) * 10;
        }
    }

    /** Live-like rolls with a fixed seed; the r6 methods are plain methods at the baseline, overrides here. */
    static final class SeededRolls implements Native950MeleeCombat.Rolls {
        final Random random = new Random(950L);
        int decisions, landed;
        public boolean accurate(long attack, long defence) {
            boolean ok = random.nextDouble() < com.rs.game.player.combat.rs2.Rs2CombatFormula.hitChance(attack, defence);
            decisions++; if (ok) landed++; return ok;
        }
        public int damage(int maximum) { return maximum <= 0 ? 0 : random.nextInt(maximum + 1); }
        public double unit() { return random.nextDouble(); }
        public double round() { return random.nextDouble(); }
        public boolean hits(double chance) { boolean ok = random.nextDouble() < chance; decisions++; if (ok) landed++; return ok; }
    }

    private static void run() throws Exception {
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        SeededRolls rolls = new SeededRolls();
        try (Fixture f = new Fixture()) {
            Player p = f.player;
            Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), rolls);
            NPC man = null;
            try {
                Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(MAN);
                check(profile != null, "Man 7873 has a native combat profile: " + Native950NpcCombatCatalog.inspectRunningCache(MAN).reason);
                WorldTile home = new WorldTile(3258, 3235, 0);
                man = NPC.createNative950(MAN, home, profile.size);
                World.addNative950Npc(man); World.updateEntityRegion(man);
                boolean reached = false;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    WorldTile t = new WorldTile(home.getX() + d[0], home.getY() + d[1], 0);
                    if (!World.isFloorFree(0, t.getX(), t.getY(), 1)) continue;
                    p.setLocation(t); World.updateEntityRegion(p);
                    if (Native950MeleeReach.canReachAdjacent(p, man)) { reached = true; break; }
                }
                check(reached, "a clear tile beside the Man");
                p.setNextWorldTile(null); p.resetMasks(); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
                // The live character: Attack 10, Strength 1, Defence 1. Constitution 99 only so the Man never ends
                // a measurement early; life points are topped up every tick for the same reason.
                level(p, Skills.ATTACK, 10); level(p, Skills.STRENGTH, 1); level(p, Skills.DEFENCE, 1);
                level(p, Skills.HITPOINTS, 99); p.setHitpoints(p.getMaxHitpoints());
                for (int slot = 0; slot < p.getEquipment().getItems().getSize(); slot++) p.getEquipment().getItems().set(slot, null);
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(BRONZE_2H));
                p.getPrayer().closeAllPrayers();
                if (p.getCombatDefinitions().isAutoRetaliate()) p.getCombatDefinitions().switchAutoRelatie();
                combat.attach(p); combat.register(man);
                check(combat.supports(man), "the Man is admitted to the native loop");
                p.getInterfaceManager().registerNativeOpen(Native950ActionBar.FACE, 1477, 71);
                f.initFrames(); f.output.clear(); Native950Abilities.bootstrap(p); f.drain();
                f.view.synchronize(p, f.channel, 15, true); f.drain();
                check(Native950ActionBar.mode(p) == Native950ActionBar.MODE_FULL_MANUAL, "a fresh character is in Full manual");

                // ---- 1. D4, Full manual: the encrypted Attack click and the swings it starts --------
                int attack = attackOption(MAN);
                f.output.clear(); f.npcClick(man, attack);
                check(combat.engagedTarget(p) == man, "the encrypted Attack click on the Man started the fight " + f.messages());
                Swings full = swings(f, combat, man, 30);
                cadence(full, "Full manual");
                check(full.maxDamage <= 3, "Full manual: a Strength-1 Bronze 2h swing is at most 30 LP (basic attack"
                        + " 110-130% of AD 18), saw " + full.damage + " engine HP");
                check(full.minDamage >= 1, "Full manual: at 80% hit chance the swing never drops under 10 LP, saw " + full.damage);
                check(full.adrenalineEach == 90, "Full manual: every swing paid exactly 9% adrenaline, saw " + full.adrenaline);

                // ---- 2. D4, Revolution with an empty bar: basic attacks only -------------------------
                f.output.clear(); f.click(Native950ActionBar.FACE, Native950ActionBar.SETTINGS, -1, -1, Native950ActionBar.OP_REVOLUTION);
                check(Native950ActionBar.mode(p) == Native950ActionBar.MODE_REVOLUTION && f.message("Combat mode: Revolution"),
                        "encrypted op 8 on 1430:256 selects Revolution " + f.messages());
                Swings revolution = swings(f, combat, man, 30);
                cadence(revolution, "Revolution");
                check(revolution.maxDamage <= 3 && revolution.adrenalineEach == 90,
                        "Revolution: the same basic attack and the same 9%: " + revolution.damage + " " + revolution.adrenaline);

                // ---- 3. D4, Classic: the basic attack every 3 ticks and no adrenaline ------------------
                f.output.clear(); f.click(Native950ActionBar.FACE, Native950ActionBar.SETTINGS, -1, -1, Native950ActionBar.OP_CLASSIC);
                check(Native950ActionBar.classic(p) && f.message("Combat mode: Classic")
                        && Integer.valueOf(1).equals(f.varbit(Native950ActionBar.CLASSIC_VARBIT)),
                        "encrypted op 9 selects Classic and publishes varbit 27168 " + f.messages());
                Swings classic = swings(f, combat, man, 30);
                cadence(classic, "Classic");
                check(classic.maxDamage <= 3, "Classic: the basic attack at regular ability damage, never the Legacy"
                        + " 230% window, saw " + classic.damage);
                check(classic.adrenalineEach == 0, "Classic: the basic attack pays NO adrenaline, saw " + classic.adrenaline);
                f.output.clear(); f.click(Native950ActionBar.FACE, Native950ActionBar.SETTINGS, -1, -1, Native950ActionBar.OP_FULL_MANUAL);
                check(Native950ActionBar.mode(p) == Native950ActionBar.MODE_FULL_MANUAL, "encrypted op 7 returns to Full manual");

                // ---- 4. D8: bare hands land ------------------------------------------------------------
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
                Swings fists = swings(f, combat, man, 300);
                check(fists.count >= 90, "bare hands swing every 3 ticks too: " + fists.count + " in 300 ticks");
                check(fists.maxDamage <= 1, "a Strength-1 punch is never over 10 LP, saw " + fists.damage);
                check(fists.nonZero >= 3 && fists.nonZero <= fists.count / 4, "about one Strength-1 punch in ten shows 10 LP"
                        + " (AD 3 x 120% x 28% hit chance = 1.0 LP), saw " + fists.nonZero + " of " + fists.count);

                // ---- 5. D12 + D3: every Man swing on the player so far -----------------------------------
                int npcSwings = full.npcSwings + revolution.npcSwings + classic.npcSwings + fists.npcSwings;
                check(rolls.decisions >= 60 && rolls.decisions == npcSwings, "every Man swing took exactly one hit decision: "
                        + rolls.decisions + " decisions, " + npcSwings + " swings");
                double accuracy = rolls.landed / (double) rolls.decisions;
                check(accuracy >= 0.97, "the Man's RS3 hit chance on Defence 1 with no armour is 60 x 120 / 44 -> 100%,"
                        + " saw " + rolls.landed + " of " + rolls.decisions + " (the RS2 roll gave 68%)");
                List<Integer> landings = new ArrayList<Integer>();
                for (Swings s : new Swings[] {full, revolution, classic, fists}) landings.addAll(s.npcDamage);
                // verify-fix: the Man's maximum is read from the profile (through the one accessor, or the
                // baseline's own rule), not pinned at 100 LP - after the planned npccombat merge the Man is an
                // exact wiki row (10 LP, then 8 LP once the accessor prefers maxHitLifePoints()) and a fixed
                // "at least five distinct landings" check failed there although the roll was right.
                manMaxLp = manMaxHitLifePoints(profile);
                int ceiling = (manMaxLp + 9) / 10, hundreds = 0, maxLanding = 0; long sum = 0;
                TreeSet<Integer> distinct = new TreeSet<Integer>();
                for (int d : landings) { if (d >= ceiling) hundreds++; distinct.add(d); sum += d; maxLanding = Math.max(maxLanding, d); }
                check(maxLanding <= ceiling, "no Man landing exceeds its " + manMaxLp + "-LP maximum, saw " + distinct);
                if (manMaxLp >= 50) {
                    check(distinct.size() >= 5, "Man landings are rolled in life points (0-" + manMaxLp + " LP), not 0-or-" + manMaxLp + ": " + distinct);
                    check(hundreds <= landings.size() / 5, "at most one Man landing in five shows the " + manMaxLp + "-LP maximum, saw "
                            + hundreds + " of " + landings.size());
                } else {
                    // A small maximum rounds to 0 or 1 engine unit; the mean must still be exactly maxLP/2 in LP.
                    double mean = sum / (double) Math.max(1, landings.size()), expected = manMaxLp / 20.0D;
                    check(distinct.size() >= 2 && Math.abs(mean - expected) <= Math.max(0.15D, 0.1D * ceiling),
                            "Man landings of at most " + manMaxLp + " LP average " + expected + " engine HP, saw " + mean + " " + distinct);
                }

                System.out.println("STATS Full manual swings " + full.damage + " on ticks " + full.ticks + ", adrenaline " + full.adrenaline);
                System.out.println("STATS Revolution swings " + revolution.damage + "; Classic swings " + classic.damage + ", adrenaline " + classic.adrenaline);
                System.out.println("STATS unarmed: " + fists.nonZero + " of " + fists.count + " punches showed 10 LP");
                System.out.println("STATS Man: " + rolls.landed + " of " + rolls.decisions + " swings accurate; landings (engine HP) " + distinct
                        + ", " + hundreds + " of " + landings.size() + " at the " + manMaxLp + "-LP maximum");
                // ---- 6. D9: an unarmed ability press names the missing weapon ------------------------------
                f.output.clear(); f.click(Native950ActionBar.FACE, Native950ActionBar.SETTINGS, -1, -1, Native950ActionBar.OP_AUTO_SETUP);
                int adaptive = slotOf(p, "adaptive strike");
                check(adaptive >= 0, "encrypted Auto-setup put Adaptive Strike on the bar " + f.messages());
                check(combat.engagedTarget(p) == man && p.getEquipment().getWeaponId() < 0, "still fighting the Man, unarmed");
                idle(f, combat, man, 4);
                f.output.clear(); f.click(Native950ActionBar.FACE, use(adaptive), -1, -1, 1);
                check(!Native950OffensiveAbilities.pending(p), "an unarmed Adaptive Strike never queues");
                check(f.message("Adaptive Strike needs a melee weapon") && !f.message("Attack a nearby creature"),
                        "an unarmed press names the missing weapon, not the target " + f.messages());

                // ---- 7. the widened melee gate: a Bronze 2h with a leather body ---------------------------
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(BRONZE_2H));
                p.getEquipment().getItems().set(Equipment.SLOT_CHEST, new Item(LEATHER_BODY));
                idle(f, combat, man, 4);
                f.output.clear(); f.click(Native950ActionBar.FACE, use(adaptive), -1, -1, 1);
                check(Native950OffensiveAbilities.pending(p) && Native950OffensiveAbilities.pendingAbility(p).name.equals("Adaptive Strike"),
                        "a Bronze 2h with a leather body (no roster row) queues Adaptive Strike " + f.messages());

                // ---- 8. the other place a player picks the mode: Settings > Gameplay ----------------------
                // 1477:9 opens Settings, 1477:715 slot 3 selects the Gameplay page (19001 = 1), and the cache's
                // own combat-mode rows 365:19 slots 10240/10241/10242 (structs 41598 "Full Manual", 41599
                // "Revolution Combat Mode", 6371 "Classic Combat Mode") arrive as IF_BUTTON1. Baseline: "This
                // combat mode is not available yet on the local server." and the mode never changes.
                combat.stop(p); idle(f, combat, man, 2);
                f.click(1477, 9, -1, -1, 1); f.click(1477, 715, 3, -1, 1);
                f.output.clear(); f.click(365, 19, 10242, -1, 1);
                check(Native950ActionBar.classic(p) && f.message("Combat mode: Classic") && !f.message("not available yet"),
                        "the Settings row 'Classic Combat Mode' selects Classic " + f.messages());
                f.output.clear(); f.click(365, 19, 10241, -1, 1);
                check(Native950ActionBar.revolution(p) && f.message("Combat mode: Revolution"),
                        "the Settings row 'Revolution Combat Mode' selects Revolution " + f.messages());
                f.output.clear(); f.click(365, 19, 10240, -1, 1);
                check(Native950ActionBar.mode(p) == Native950ActionBar.MODE_FULL_MANUAL && f.message("Combat mode: Full manual"),
                        "the Settings row 'Full Manual' selects Full manual " + f.messages());

                // ---- 9. D9, the same root: a targetless self buff out of combat -----------------------------
                // Berserk needs no creature, but its equipment check used to read the loadout of the CURRENT fight,
                // so an armed player out of combat was told "Berserk needs a supported melee weapon."
                // Baseline: exactly that; branch: Berserk runs.
                check(combat.engagedTarget(p) == null, "out of combat for the self-buff check");
                p.getEquipment().getItems().set(Equipment.SLOT_CHEST, null);
                level(p, Skills.ATTACK, 99);
                Native950ActionBar.command(p, new String[] {"14", "berserk"});
                idle(f, combat, man, 4); Native950Abilities.setAdrenaline(p, 1000);
                f.output.clear(); f.click(Native950ActionBar.FACE, use(13), -1, -1, 1);
                check(Native950OffensiveAbilities.berserk(p) > 0 && !f.message("needs a supported melee weapon"),
                        "an armed player out of combat can cast Berserk " + f.messages());
                f.drain();
            } finally {
                combat.detach(p); combat.clear(); if (man != null) World.removeNPC(man);
            }
        }
    }

    /** What a run of ticks showed: the player's swings on the creature and the creature's on the player. */
    static final class Swings {
        final List<Integer> ticks = new ArrayList<Integer>(), damage = new ArrayList<Integer>(), adrenaline = new ArrayList<Integer>(),
                npcDamage = new ArrayList<Integer>();
        int count, nonZero, maxDamage, minDamage = Integer.MAX_VALUE, npcSwings, adrenalineEach = -1;
    }

    private static Swings swings(Fixture f, Native950MeleeCombat combat, NPC npc, int ticks) {
        Swings out = new Swings();
        Native950Abilities.reset(f.player);
        for (int tick = 1; tick <= ticks; tick++) {
            big(npc); f.player.setHitpoints(f.player.getMaxHitpoints());
            int before = Native950Abilities.adrenaline(f.player);
            step(f, combat, npc);
            for (Hit hit : npc.getNextHits()) if (hit.getSource() == f.player) {
                out.ticks.add(tick); out.damage.add(hit.getDamage()); out.count++;
                if (hit.getDamage() > 0) out.nonZero++;
                out.maxDamage = Math.max(out.maxDamage, hit.getDamage()); out.minDamage = Math.min(out.minDamage, hit.getDamage());
                int paid = Native950Abilities.adrenaline(f.player) - before;
                out.adrenaline.add(paid);
                if (Native950Abilities.adrenaline(f.player) < 1000) out.adrenalineEach = out.adrenalineEach < 0 || out.adrenalineEach == paid ? paid : -2;
            }
            for (Hit hit : f.player.getNextHits()) if (hit.getSource() == npc) { out.npcSwings++; out.npcDamage.add(hit.getDamage()); }
        }
        check(out.count >= 2, "the fight produced swings: " + out.ticks);
        return out;
    }

    /** Every swing exactly three ticks after the last: "a fixed 1.8 second global cooldown" (Basic attacks). */
    private static void cadence(Swings s, String mode) {
        for (int i = 1; i < s.ticks.size(); i++)
            check(s.ticks.get(i) - s.ticks.get(i - 1) == 3, mode + ": the basic attack fires every 3 ticks, swings on ticks " + s.ticks);
        check(s.count >= 9, mode + ": ten swings in thirty ticks, saw " + s.ticks);
    }

    private static int attackOption(int npcId) {
        String[] options = NPCDefinitions.getNPCDefinitions(npcId).menuOptions;
        for (int i = 0; options != null && i < options.length; i++)
            if ("Attack".equalsIgnoreCase(options[i])) return i + 1;
        throw new AssertionError("Man " + npcId + " has no Attack option in the cache");
    }
    private static void big(NPC npc) { npc.setHitpoints(50000); }
    private static int use(int slot) { return Native950ActionBar.FIRST_USE + Native950ActionBar.STRIDE * slot; }
    private static int slotOf(Player p, String name) {
        for (int slot = 0; slot < Native950ActionBar.SLOTS; slot++) {
            Ability a = Native950ActionBar.ability(p, slot);
            if (a != null && a.name.equalsIgnoreCase(name)) return slot;
        }
        return -1;
    }
    private static void level(Player p, int skill, int level) {
        p.getSkills().setXp(skill, Skills.getXPForLevel(skill, level));
        p.getSkills().set(skill, level);
    }
    private static void idle(Fixture f, Native950MeleeCombat combat, NPC npc, int count) {
        for (int i = 0; i < count; i++) { big(npc); f.player.setHitpoints(f.player.getMaxHitpoints()); step(f, combat, npc); }
    }
    /** One real world tick in the production order: the ability clock, both combat phases, then the frames. */
    private static void step(Fixture f, Native950MeleeCombat combat, NPC npc) {
        f.player.resetMasks(); npc.resetMasks();
        Native950Abilities.tick(f.player);
        combat.beforeMovement(); f.player.processMovement(); npc.processNative950Movement(); combat.afterMovement();
        f.drain();
    }

    private static final class Frame {
        final ServerPacket type; final byte[] body;
        Frame(ServerPacket t, byte[] b) { type = t; body = b; }
    }

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {13, 7, 3, 1}, outgoing = {63, 57, 53, 51};
        final Native950Isaac client = new Native950Isaac(incoming), server = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<Frame> output = new ArrayList<Frame>();
        final Native950EntityFrames encoder = new Native950EntityFrames();
        final Native950NpcView view = new Native950NpcView(null, null);
        final Player player;
        final Native950Interactions input;
        Fixture() throws Exception {
            player = Player.createNative950("cmathprobe", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(false); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            // The router resolves an NPC click only against the list this viewer's client was actually SENT.
            Field npcView = Native950Interactions.class.getDeclaredField("npcView"); npcView.setAccessible(true); npcView.set(input, view);
            Native950Abilities.attach(player); drain(); output.clear();
        }
        void initFrames() {
            for (Native950Packets.Packet packet : encoder.admit(player,
                    new Native950World.SceneConfig(player.getX(), player.getY(), player.getPlane(), player.getIndex(), 5, 0, 0, 0),
                    Collections.singletonList(player))) channel.write(packet);
            drain();
        }
        /** IF_BUTTON 1..10: the opcode table of Native950Actions.INTERFACE_OPCODES. */
        void click(int face, int component, int slot, int item, int option) {
            int hash = (face << 16) | component;
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
            ByteBuf b = Unpooled.buffer(10); b.writeByte((opcodes[option - 1] + client.getAsInt()) & 255);
            b.writeMedium(item); b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(slot); send(b);
        }
        /** NPC option n: client opcodes 60/92/27/107/13/36 (Native950Actions.NPC_OPCODES); modifier, index>>>8, index+128. */
        void npcClick(NPC npc, int option) {
            int[] opcodes = {60, 92, 27, 107, 13, 36};
            ByteBuf b = Unpooled.buffer(4); b.writeByte((opcodes[option - 1] + client.getAsInt()) & 255);
            b.writeByte(0); b.writeByte(npc.getIndex() >>> 8); b.writeByte(npc.getIndex() + 128); send(b);
        }
        void send(ByteBuf b) {
            channel.writeInbound(b); channel.runPendingTasks();
            check(transport.drainActions(action -> { inputs++; input.handle(action); }) == 1, "one action crosses the encrypted transport");
            drain();
        }
        boolean message(String part) {
            for (Frame f : output)
                if (f.type == ServerPacket.MESSAGE_GAME && new String(f.body, StandardCharsets.ISO_8859_1).contains(part)) return true;
            return false;
        }
        String messages() {
            StringBuilder out = new StringBuilder("[messages:");
            for (Frame f : output)
                if (f.type == ServerPacket.MESSAGE_GAME)
                    out.append(' ').append(new String(f.body, StandardCharsets.ISO_8859_1).replaceAll("[^ -~]", " ").trim());
            return out.append(']').toString();
        }
        /** The last VARBIT_SMALL value this batch of frames carried for {@code id}, or null. */
        Integer varbit(int id) {
            Integer value = null;
            // VARBIT_SMALL body: value+128, then the id little-endian (as Native950AbilityBarAcceptance decodes it).
            for (Frame f : output) if (f.type == ServerPacket.VARBIT_SMALL && f.body.length >= 3) {
                byte[] b = f.body;
                if (((b[1] & 255) | ((b[2] & 255) << 8)) == id) value = Integer.valueOf(((b[0] & 255) - 128) & 255);
            }
            return value;
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "transport encoded bytes"); ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - server.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - server.getAsInt()) & 255);
                    ServerPacket type = null;
                    for (ServerPacket t : ServerPacket.values()) if (t.opcode() == opcode) { type = t; break; }
                    check(type != null, "known encrypted opcode " + opcode);
                    int size = type.size();
                    if (size == -1) size = b.readUnsignedByte(); else if (size == -2) size = b.readUnsignedShort();
                    check(size >= 0 && size <= b.readableBytes(), "native frame boundary");
                    byte[] body = new byte[size]; b.readBytes(body); output.add(new Frame(type, body)); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            check(transport.terminalFailure() == null, "transport has no terminal failure");
        }
        public void close() {
            encoder.release(player); view.close(); Native950Abilities.close(player); input.close();
            World.removeNative950Player(player); channel.finishAndReleaseAll();
        }
    }
}

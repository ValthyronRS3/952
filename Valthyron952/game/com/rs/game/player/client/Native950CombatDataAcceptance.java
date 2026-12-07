package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * TOP50 stream combatdata (#11 max-hit units, #10 ranged/magic attackers and aggression).
 *
 * <p>Part A drives real encounters against the paired read-only cache with the roll pinned to its
 * maximum: a temporary native player with known Defence (level 1, no armour) is hit by each
 * declared life-point row, the PLAYER_INFO and NPC_INFO frames are taken off the encrypted
 * channel and the hit-mark and hit-bar bytes are decoded by a reader transcribed from the
 * client-derived layout ({@code Native950PlayerMasks}/{@code Native950NpcMasks} javadoc), never by
 * calling {@code Native950Hits} or the encoders. The displayed life points are compared with the
 * RS3 wiki max hit and the NPC's hit bar with the wiki life points.
 *
 * <p>Part B proves authored aggression on the live loop through a real session: an aggressive
 * ranged creature attacks an idle native player unprovoked, a passive one never does, the wiki's
 * combat-level rule (docile above twice the creature's level) and the residence tolerance apply,
 * an encrypted ground-click walk keeps a ranged attacker hitting at range through the
 * projectile-collision reach check, and the creature disengages when the player leaves the leash.
 *
 * <p>No listeners, no authentication, no account files (the session's save store is a temporary
 * directory). Run with {@code -Dvalthyron.native.verifyCache=true}; the second argument (optional)
 * is a staged data root.
 */
public final class Native950CombatDataAcceptance {
    private static int checks, inputs, frames;
    private static final StringBuilder decoded = new StringBuilder();
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    /** The rows Part A lands on the wire: the five melee dinosaurs and the three Anachronia ranged/magic creatures. */
    private static final int[] UNIT_IDS = {26559, 26560, 26561, 26562, 26565, 26563, 26566, 26567};
    private static final int TOWER_ARCHER = 688, WIZARD = 13;
    /**
     * A melee row combat2 deliberately left on the authored engine figure (verify-fix). It was Man
     * 7873 until round 6: npccombat authored the Lumbridge Man's wiki row (max 8 life points), so the
     * control moved to Cave goblin 1824 - same situation (wiki max below the 10-LP unit, combat2 row
     * with no max), not authored this round.
     */
    private static final int LEGACY_MELEE_ROW = 1824;
    /** npccombat (round 6): Man 7873, now a native wiki row - exact engine max 1, 8 life points. */
    private static final int NATIVE_MAN = 7873;

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950CombatDataAcceptance <950-flat-cache-directory> [data-root]");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        if (args.length > 1) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        Native950CombatDataRows.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.print(decoded);
        System.out.println("PASS combat data: " + checks + " checks, " + inputs + " encrypted inputs, " + frames
                + " independently decoded frames; declared life-point rows land as the wiki max hit on the wire,"
                + " legacy rows and the warlock adapter unchanged, authored aggression with level rule, tolerance,"
                + " ranged reach and leash release on the live loop through a real session.");
        System.out.println("LIMIT: hit marks carry engine HP x10, so a 1,224 wiki max hit lands as 1,220; no projectile"
                + " or spot animation is drawn - combat2 derived MAP_PROJANIM (950 opcode 114, 20 bytes, see"
                + " reports/r2-combat2-projanim-evidence.md) but no creature's projectile graphic id can be"
                + " verified on this revision, so nothing is emitted; the tolerance range is the 64x64 map region;"
                + " the one-tile acquisition radius is the legacy engine's; no client rendering is claimed.");
    }

    static void run() throws Exception {
        declaredRows();
        for (int id : UNIT_IDS) units(id);
        Path directory = Files.createTempDirectory("950-combatdata-acceptance-");
        aggressiveRangedAttacksUnprovokedAndReleasesAtLeash(directory);
        passiveCreatureNeverEngages(directory);
        combatLevelRule(directory);
        tolerance(directory);
    }

    // ------------------------------------------------------------------ declared rows

    static void declaredRows() {
        int agree = 0, disagree = 0;
        for (Native950CombatDataRows.Row row : Native950CombatDataRows.rows().values()) {
            Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(row.npcId);
            check(r.profile != null, "Declared row " + row.npcId + " refused: " + r.reason);
            Native950NpcCombatProfile p = r.profile;
            check(p.exactMaxHit && p.maxHit == row.engineMaxHit(),
                    "Declared row " + row.npcId + " not normalised: " + p.maxHit + " vs " + row.engineMaxHit());
            check(p.attackStyle == row.style && p.attackSpeed == row.attackTicks14 && p.cacheAttackSpeed,
                    "Style or speed drifted for " + row.npcId);
            check(p.combatLevel == row.wikiLevel, "Level drifted for " + row.npcId);
            check(p.hp == row.wikiLifePoints / 10, "Life points for " + row.npcId + ": " + p.hp + " vs wiki " + row.wikiLifePoints);
            int shown = p.maxHit * 10;
            if (!row.fromCache() || row.paramValue / 10 == row.wikiMaxHit) {
                check(shown <= row.wikiMaxHit && shown > row.wikiMaxHit - 10,
                        "Displayed max hit for " + row.npcId + " is " + shown + ", wiki " + row.wikiMaxHit);
                agree++;
            } else {
                check(shown == (row.paramValue / 100) * 10, "Cache max hit for " + row.npcId + " not honoured");
                disagree++;
            }
        }
        // Controls: the Restless Ghost warlock keeps its quest adapter and an undeclared
        // ranged/magic row takes its style param (Tower Archer 688: 643=400 -> 4 engine HP;
        // Wizard 13: 965=1040 -> 10).
        // combat2 changed the goblin control. Goblin 12353 is "Goblin (Lumbridge)#6" on the wiki:
        // melee max hit 40 life points, and the cache's own melee store (param 641) says 400, i.e.
        // the same 40. Two independent sources agree, so the row is corrected to 4 engine HP and
        // rolled exactly, instead of running its authored 16 through the classic old-HP chain.
        // Its authored 550 life points already matched the wiki and are untouched.
        Native950NpcCombatProfile goblin = Native950NpcCombatCatalog.fromRunningCache(12353);
        int authored = NPCCombatDefinitionsDataParser.getDefinitions().get(12353).getMaxHit();
        Native950CombatRowCorrections.Row goblinFix = Native950CombatRowCorrections.row(12353);
        check(goblin != null && goblin.exactMaxHit && goblinFix != null && goblinFix.param641 == 400
                        && goblinFix.meleeMaxHit == 40 && goblin.maxHit == 4 && authored == 16,
                "Corrected goblin row changed: " + (goblin == null ? null : goblin.maxHit) + " vs authored " + authored);
        // verify-fix: the goblin used to be THE control proving that a legacy melee row keeps its
        // authored engine figure and the classic old-HP roll. It is a corrected row now, so the
        // control moved to a melee row that still has no usable source: Man 7873's wiki melee max
        // hit is 8 life points and its cache param 641 is 80 - the two agree, but 80/100 floors to
        // nothing, so the row is refused and the authored 10 engine units stand. Without this the
        // branch has no witness that undeclared melee rows are still left alone.
        Native950NpcCombatProfile man = Native950NpcCombatCatalog.fromRunningCache(LEGACY_MELEE_ROW);
        int manAuthored = NPCCombatDefinitionsDataParser.getDefinitions().get(LEGACY_MELEE_ROW).getMaxHit();
        Native950CombatRowCorrections.Row manFix = Native950CombatRowCorrections.row(LEGACY_MELEE_ROW);
        check(man != null && !man.exactMaxHit && man.maxHit == manAuthored && manAuthored == 30
                        && man.attackStyle == Native950CombatStyles.MELEE && man.maxHitLifePoints() == -1
                        && manFix != null && manFix.param641 == 0 && manFix.meleeMaxHit == 0,
                "Legacy melee row " + LEGACY_MELEE_ROW + " must keep its authored engine max hit: "
                        + (man == null ? null : man.maxHit) + " vs authored " + manAuthored);
        // npccombat (round 6): the former control is a native wiki row now - the exact engine max is
        // max(1, 8/10) = 1 (10 LP, not the old 0-or-100) and the profile publishes the wiki 8 LP.
        Native950NpcCombatProfile nativeMan = Native950NpcCombatCatalog.fromRunningCache(NATIVE_MAN);
        check(nativeMan != null && nativeMan.exactMaxHit && nativeMan.maxHit == 1 && nativeMan.maxHitLifePoints() == 8
                        && nativeMan.hp == 10 && nativeMan.attackLevel == 2 && nativeMan.defenceLevel == 2,
                "Man 7873 must resolve from its native wiki row: " + (nativeMan == null ? null
                        : nativeMan.maxHit + "/" + nativeMan.maxHitLifePoints() + "/" + nativeMan.hp));
        Native950NpcCombatProfile warlock = Native950RestlessGhost.warlockProfile();
        check(!warlock.exactMaxHit && warlock.maxHit == 2 && Native950RestlessGhost.npcDamage(warlock, 1.0) == 2
                && Native950RestlessGhost.npcDamage(warlock, 0) == 0, "Warlock adapter changed");
        Native950NpcCombatProfile archer = Native950NpcCombatCatalog.fromRunningCache(TOWER_ARCHER);
        check(archer != null && archer.exactMaxHit && archer.maxHit == 4 && archer.attackStyle == Native950CombatStyles.RANGED
                && archer.aggressive && archer.combatLevel == 14, "Tower Archer 688 should take param 643 (400) as 4 engine HP");
        Native950NpcCombatProfile wizard = Native950NpcCombatCatalog.fromRunningCache(WIZARD);
        check(wizard != null && wizard.exactMaxHit && wizard.maxHit == 10 && wizard.attackStyle == Native950CombatStyles.MAGIC
                && !wizard.aggressive, "Wizard 13 should take param 965 (1040) as 10 engine HP");
        System.out.println("PASS declared rows: " + Native950CombatDataRows.rows().size() + " life-point rows resolve to exact"
                + " engine max hits (" + agree + " agree with the wiki within the 10-LP unit, " + disagree
                + " follow the cache where it disagrees); goblin, warlock and undeclared ranged/magic controls hold.");
    }

    // ------------------------------------------------------------------ Part A: units on the wire

    static void units(int id) throws Exception {
        Native950CombatDataRows.Row row = Native950CombatDataRows.row(id);
        try (Fixture f = new Fixture("units-" + id, id, null, true)) {
            Player p = f.player;
            NPC npc = f.npc;
            int playerMax = p.getMaxHitpoints();
            check(playerMax >= 990, "Constitution 99 player needs 990 engine HP to absorb a 1,368-LP hit, has " + playerMax);
            // r6 combatmath: the swing is now the 2026 basic attack (110-130% of ability damage, Attack
            // (ability)); at Attack/Strength 1 a Bronze 2h against these armoured dinosaurs is under one
            // engine unit, which the client draws as the 458 block splat instead of the type-0 damage splat
            // this transcription checks. The player trains Attack and Strength to 99 for this part only.
            // Every unit row is Slayer-gated per the wiki (Feral dinosaur 90 .. Ripper dinosaur 114), so
            // the player also trains Slayer to its 120 cap.
            f.level(Skills.ATTACK, 99); f.level(Skills.STRENGTH, 99); f.level(Skills.SLAYER, 120);
            check(f.combat.attack(p, npc) == null, "Encounter admitted for " + id);
            Hit landed = null; int npcDamage = -1;
            for (int tick = 0; tick < 12 && landed == null; tick++) {
                f.tick();
                for (Hit hit : p.getNextHits()) if (hit.getSource() == npc && hit.getDamage() > 0) landed = hit;
                for (Hit hit : npc.getNextHits()) if (hit.getSource() == p) npcDamage = hit.getDamage();
                if (landed != null) break;
            }
            check(landed != null, "No NPC hit landed on the player for " + id);
            check(npcDamage >= 0, "The player's own swing did not land on " + id);
            check(landed.getLook() == (row.style == Native950CombatStyles.RANGED ? Hit.HitLook.RANGE_DAMAGE
                    : row.style == Native950CombatStyles.MAGIC ? Hit.HitLook.MAGIC_DAMAGE : Hit.HitLook.MELEE_DAMAGE),
                    "Hit look does not follow the row's style for " + id);
            int playerPercent = (int) ((long) p.getHitpoints() * 255 / playerMax);
            int npcPercent = (int) ((long) npc.getHitpoints() * 255 / npc.getMaxHitpoints());
            check(p.getNextHitBars().size() == 1 && npc.getNextHitBars().size() == 1, "One queued hit bar each for " + id);
            int playerBar = p.getNextHitBars().get(0).getType(), npcBar = npc.getNextHitBars().get(0).getType();
            f.publish();
            Frame pi = f.last(ServerPacket.PLAYER_INFO), ni = f.last(ServerPacket.NPC_INFO);
            check(pi != null && ni != null, "PLAYER_INFO and NPC_INFO frames were not emitted for " + id);
            // Transcribed victim-view tails (hits are the last block a victim carries this tick).
            byte[] playerTail = playerHitsTail(0, landed.getDamage() * 10, playerBar, playerPercent);
            check(endsWith(pi.body, playerTail), "PLAYER_INFO tail is not the transcribed hit/bar layout for " + id
                    + ": " + hex(pi.body) + " expected tail " + hex(playerTail));
            byte[] npcTail = npcHitsTail(0, npcDamage * 10, npcBar, npcPercent);
            check(endsWith(ni.body, npcTail), "NPC_INFO tail is not the transcribed hit/bar layout for " + id
                    + ": " + hex(ni.body) + " expected tail " + hex(npcTail));
            // Independent decode of the displayed numbers from the frame bytes.
            int[] decodedPlayer = decodeVictimTail(pi.body, playerTail.length);
            int[] decodedNpc = decodeNpcTail(ni.body, npcTail.length);
            check(decodedPlayer[0] == 0 && decodedNpc[0] == 0 && decodedPlayer[3] == playerBar && decodedNpc[3] == npcBar,
                    "Involved hit type 0 and the queued bar ids must read back for " + id);
            int shownLp = decodedPlayer[1];
            long wikiLp = row.wikiLifePoints;
            long expectedNpcPercent = (wikiLp - (long) decodedNpc[1]) * 255 / wikiLp;
            check(decodedNpc[2] == expectedNpcPercent,
                    "NPC hit bar " + decodedNpc[2] + "/255 disagrees with wiki life points " + wikiLp + " for " + id);
            int retail = row.fromCache() ? row.paramValue / 10 : row.authoredLifePoints;
            check(shownLp <= retail && shownLp > retail - 10 && shownLp == row.displayedMaxHit(),
                    "Decoded max hit " + shownLp + " LP is not the retail max hit " + retail + " for " + id);
            if (retail == row.wikiMaxHit) check(shownLp <= row.wikiMaxHit && shownLp > row.wikiMaxHit - 10,
                    "Decoded max hit " + shownLp + " is not the wiki max hit " + row.wikiMaxHit + " for " + id);
            int before = com.rs.game.player.combat.rs2.Rs2CombatFormula.scaleDamageForValthyron(row.authoredLifePoints / 10) * 10;
            decoded.append("DECODED ").append(id).append(' ').append(row.name).append(": hit ").append(shownLp)
                    .append(" LP on the wire (wiki max hit ").append(row.wikiMaxHit).append(row.fromCache() && row.paramValue / 10 != row.wikiMaxHit
                            ? ", cache " + row.paramValue / 10 : "").append("; the old chain requested ").append(before)
                    .append("); NPC bar ").append(decodedNpc[2]).append("/255 after a ").append(decodedNpc[1])
                    .append("-LP hit = wiki (").append(wikiLp).append(" - ").append(decodedNpc[1]).append(") x 255 / ").append(wikiLp).append('\n');
        }
    }

    // ------------------------------------------------------------------ Part B: aggression

    static void aggressiveRangedAttacksUnprovokedAndReleasesAtLeash(Path directory) throws Exception {
        try (Fixture f = new Fixture("aggro-ranged", TOWER_ARCHER, directory, true)) {
            Player p = f.player; NPC npc = f.npc;
            int max = p.getMaxHitpoints();
            Hit landed = null;
            for (int tick = 0; tick < 4 && landed == null; tick++) {
                f.tick();
                for (Hit hit : p.getNextHits()) if (hit.getSource() == npc && hit.getDamage() > 0) landed = hit;
            }
            check(landed != null && npc.isNative950CombatEngaged() && p.getAttackedBy() == npc && f.combat.engagedTarget(p) == null,
                    "An aggressive ranged creature must attack an idle native player unprovoked");
            check(landed.getLook() == Hit.HitLook.RANGE_DAMAGE && landed.getDamage() == 4, "Ranged hit at the pinned maximum (40 LP)");
            int bar = p.getNextHitBars().get(0).getType();
            f.publish();
            Frame pi = f.last(ServerPacket.PLAYER_INFO);
            byte[] tail = playerHitsTail(0, 40, bar, (int) ((long) p.getHitpoints() * 255 / max));
            check(pi != null && endsWith(pi.body, tail) && decodeVictimTail(pi.body, tail.length)[1] == 40,
                    "The unprovoked ranged hit must reach the wire as 40 life points");
            // An encrypted ground-click walk to five tiles away: the creature keeps hitting at range
            // through the projectile-collision reach check without standing next to the player.
            WorldTile away = f.walkable(5);
            f.walk(away);
            int before = p.getHitpoints();
            for (int tick = 0; tick < 6; tick++) f.tick();
            check(p.getX() == away.getX() && p.getY() == away.getY(),
                    "Encrypted walk should have moved the player to " + away.getX() + "," + away.getY() + ", is at " + p.getX() + "," + p.getY());
            check(Native950MeleeCombat.distanceToFootprint(p, npc, npc.getSize()) >= 3, "Player is at range from the archer");
            check(p.getHitpoints() < before && p.getAttackedBy() == npc, "The ranged creature keeps attacking at range");
            // Leaving the leash (more than 16 tiles from the creature's home) releases both owners.
            f.relocate(new WorldTile(f.home.getX() + 20, f.home.getY(), 0));
            for (int tick = 0; tick < 3; tick++) f.tick();
            int released = p.getHitpoints();
            for (int tick = 0; tick < 5; tick++) f.tick();
            check(p.getAttackedBy() == null && p.getHitpoints() == released && !npc.isNative950CombatEngaged()
                    && npc.getX() == f.home.getX() && npc.getY() == f.home.getY(),
                    "Leaving the leash must release the player and return the creature home");
            System.out.println("PASS aggression: Tower Archer 688 (level 14, ranged, wiki aggressive) attacked an idle level-3"
                    + " player unprovoked for 40 LP on the wire, kept hitting after an encrypted walk to range " + away.getX()
                    + "," + away.getY() + ", and released at the leash.");
        }
    }

    static void passiveCreatureNeverEngages(Path directory) throws Exception {
        try (Fixture f = new Fixture("aggro-pass", WIZARD, directory, true)) {
            Player p = f.player; NPC npc = f.npc;
            int max = p.getHitpoints();
            for (int tick = 0; tick < 12; tick++) f.tick();
            check(!npc.isNative950CombatEngaged() && p.getAttackedBy() == null && p.getHitpoints() == max,
                    "A passive creature (Wizard 13, wiki aggressive=No) must never engage an idle player");
            System.out.println("PASS aggression: passive Wizard 13 stayed inert beside an idle player for 12 ticks.");
        }
    }

    static void combatLevelRule(Path directory) throws Exception {
        try (Fixture f = new Fixture("aggro-level", TOWER_ARCHER, directory, true)) {
            Player p = f.player; NPC npc = f.npc;
            // Cache script 1432: combat = ((max(att+str, 2rng, 2mag, 2nec)*13/10) + def + con + pray/2 + summ/2) / 4.
            f.level(Skills.DEFENCE, 57); f.level(Skills.HITPOINTS, 57);
            check(p.getSkills().getCombatLevelWithSummoning() == 29, "Level fixture: 2x14+1 = 29, got " + p.getSkills().getCombatLevelWithSummoning());
            int hp = p.getHitpoints();
            for (int tick = 0; tick < 10; tick++) f.tick();
            check(!npc.isNative950CombatEngaged() && p.getHitpoints() == hp, "A level-14 creature must be docile toward combat level 29 (double plus one)");
            f.level(Skills.DEFENCE, 55); f.level(Skills.HITPOINTS, 55);
            check(p.getSkills().getCombatLevelWithSummoning() == 28, "Level fixture: exactly 2x14 = 28");
            hp = p.getHitpoints();
            for (int tick = 0; tick < 4; tick++) f.tick();
            check(npc.isNative950CombatEngaged() && p.getHitpoints() < hp, "A level-14 creature must still attack combat level 28 (exactly double)");
            System.out.println("PASS aggression: wiki combat-level rule - docile at 29 (2x14+1), aggressive at 28.");
        }
    }

    static void tolerance(Path directory) throws Exception {
        try (Fixture f = new Fixture("aggro-tol", TOWER_ARCHER, directory, false)) {
            Player p = f.player; NPC npc = f.npc;
            // Ten minutes (1000 ticks) in the region, out of the one-tile acquisition radius.
            for (int tick = 0; tick < 1000; tick++) f.tick();
            check(!npc.isNative950CombatEngaged() && p.getAttackedBy() == null, "Out of radius, nothing engaged during the stay");
            f.relocate(f.contact);
            int hp = p.getHitpoints();
            for (int tick = 0; tick < 10; tick++) f.tick();
            check(!npc.isNative950CombatEngaged() && p.getHitpoints() == hp, "After a ten-minute stay the creature must tolerate the player");
            // Leaving the region and coming back restarts the stay: threatening again.
            f.relocate(new WorldTile(f.home.getX() + 64, f.home.getY(), 0));
            f.tick();
            f.relocate(f.contact);
            for (int tick = 0; tick < 4; tick++) f.tick();
            check(npc.isNative950CombatEngaged() && p.getHitpoints() < hp, "A fresh arrival in the region is attacked again");
            System.out.println("PASS aggression: tolerance after 1000 ticks in the region, reset by leaving it.");
        }
    }

    // ------------------------------------------------------------------ transcribed wire layout

    /**
     * PLAYER_INFO hits block (mask 0x40, 0x14012D140..0x14012D844) as the client reads it:
     * u8(hits+128); per hit smart(type), smart(damage), smart(delay); u8(-bars); per bar
     * smart(id), smart(cycle), smart(delay), u8(-percent1), then u8(size+1) for size -1.
     * A hit smart is one byte below 0x80, else a big-endian u16 with bit 15 set.
     */
    static byte[] playerHitsTail(int type, int damageLp, int barId, int barPercent) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(1 + 128);
        smart(out, type); smart(out, damageLp); smart(out, 0);
        out.write((-1) & 255);
        smart(out, barId); smart(out, 0); smart(out, 0); out.write((-barPercent) & 255); out.write(0);
        return out.toByteArray();
    }
    /**
     * NPC_INFO hits block (mask bit 5, 0x140123836): u8(-hits); per hit smart(type), smart(damage),
     * smart(delay); u8(bars); per bar smart(id), smart(cycle), smart(delay), u8(percent1+128),
     * then u8(size+1) for size -1.
     */
    static byte[] npcHitsTail(int type, int damageLp, int barId, int barPercent) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write((-1) & 255);
        smart(out, type); smart(out, damageLp); smart(out, 0);
        out.write(1);
        smart(out, barId); smart(out, 0); smart(out, 0); out.write((barPercent + 128) & 255); out.write(0);
        return out.toByteArray();
    }
    static void smart(ByteArrayOutputStream out, int value) {
        if (value < 0x80) out.write(value); else { out.write(((value | 0x8000) >>> 8) & 255); out.write(value & 255); }
    }
    static int[] readSmart(byte[] body, int pos) {
        int first = body[pos] & 255;
        return first < 0x80 ? new int[] {first, pos + 1} : new int[] {((first & 0x7F) << 8) | (body[pos + 1] & 255), pos + 2};
    }
    /** {type, damageLp, barPercent, barId} read back from the victim's PLAYER_INFO tail. */
    static int[] decodeVictimTail(byte[] body, int tailLength) {
        int pos = body.length - tailLength;
        check((body[pos++] & 255) == 129, "PLAYER_INFO tail must open with one hit (+128)");
        int[] type = readSmart(body, pos); int[] damage = readSmart(body, type[1]); int[] delay = readSmart(body, damage[1]);
        pos = delay[1];
        check((body[pos++] & 255) == 255, "PLAYER_INFO tail must carry one hit bar (-1)");
        int[] bar = readSmart(body, pos); int[] cycle = readSmart(body, bar[1]); int[] barDelay = readSmart(body, cycle[1]);
        int percent = (-body[barDelay[1]]) & 255;
        frames++;
        return new int[] {type[0], damage[0], percent, bar[0]};
    }
    /** {type, damageLp, barPercent, barId} read back from the NPC_INFO tail. */
    static int[] decodeNpcTail(byte[] body, int tailLength) {
        int pos = body.length - tailLength;
        check((body[pos++] & 255) == 255, "NPC_INFO tail must open with one hit (-1)");
        int[] type = readSmart(body, pos); int[] damage = readSmart(body, type[1]); int[] delay = readSmart(body, damage[1]);
        pos = delay[1];
        check((body[pos++] & 255) == 1, "NPC_INFO tail must carry one hit bar");
        int[] bar = readSmart(body, pos); int[] cycle = readSmart(body, bar[1]); int[] barDelay = readSmart(body, cycle[1]);
        int percent = (body[barDelay[1]] - 128) & 255;
        frames++;
        return new int[] {type[0], damage[0], percent, bar[0]};
    }

    // ------------------------------------------------------------------ fixture

    private static final class Frame { final ServerPacket kind; final byte[] body; Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; } }

    /**
     * One temporary native player beside one live creature. With a save directory the player runs
     * on a real {@link Native950Session} (encrypted input routing, the production tick phases and
     * a disposable save store); without one it is a bare frame fixture for the wire checks.
     */
    private static final class Fixture implements AutoCloseable {
        final int[] seed = {41, 29, 17, 3};
        final Native950Isaac clientCipher = new Native950Isaac(seed), cipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames frames = new Native950EntityFrames();
        final Native950NpcViewport view = new Native950NpcViewport();
        final List<Frame> output = new ArrayList<Frame>();
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
            public double unit() { return 1.0; }
        }, new Native950MeleeCombat.Rewards() { public void hit(Player p, NPC n, int d) { } public void death(NPC n, Player p) { } });
        final NPC npc; final Player player; final Native950Session session; final WorldTile home, contact;
        int preX, preY, prePlane;

        Fixture(String name, int npcId, Path directory, boolean adjacent) throws Exception {
            World.getRegion(12850, true);
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(npcId);
            check(profile != null, "Missing profile for fixture " + npcId + ": " + Native950NpcCombatCatalog.inspectRunningCache(npcId).reason);
            home = clearHome(profile.size);
            npc = NPC.createNative950Diagnostic(npcId, home);
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc);
            check(combat.supports(npc), "Live loop did not admit " + npcId);
            List<WorldTile> tiles = Native950MeleeReach.contactTiles(home, profile.size);
            check(!tiles.isEmpty(), "No contact tile around " + npcId);
            contact = tiles.get(0);
            WorldTile start = adjacent ? contact : new WorldTile(home.getX() + profile.size + 2, home.getY(), 0);
            check(World.isFloorFree(0, start.getX(), start.getY(), 1), "Player start is blocked");
            player = Player.createNative950(name, start, channel);
            player.setActive(true); player.setRunning(true);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950World.installVarpSink(player);
            Native950World.SceneConfig scene = new Native950World.SceneConfig(start.getX(), start.getY(), start.getPlane(), 1, 7, 0, 0, 0);
            if (directory != null) {
                Native950SaveStore store = new Native950SaveStore(directory);
                Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
                Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
                session = new Native950Session(player, channel, transport, scene, new Native950Content(catalog, bank), store, store.load(name), null);
                session.initialAppearance(null);
                for (Native950Packets.Packet packet : frames.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
                List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                        Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
                Native950World.mirrorBootstrapInterfaces(player, bootstrap);
                for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
                session.ready(frames); drain();
                for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            } else {
                session = null;
                for (Native950Packets.Packet packet : frames.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            }
            player.getCombatDefinitions().setAutoRetaliate(false);
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1307, 1));
            level(Skills.HITPOINTS, 99);
            player.getAppearence().generateAppearenceData();
            combat.attach(player);
            player.setHitpoints(player.getMaxHitpoints());
            // One warm-up frame carries the equipped/levelled appearance, so the frames the checks
            // decode carry only that tick's hit and hit-bar blocks.
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
            publish();
            boolean visible = false;
            for (int index : view.snapshot().indices) if (index == npc.getIndex()) visible = true;
            check(visible, "NPC " + npcId + " did not enter the native viewport");
            player.resetMasks(); npc.resetMasks(); output.clear();
        }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
            if (skill == Skills.HITPOINTS) { Native950MeleeGear.refreshLifeBonus(player); player.setHitpoints(player.getMaxHitpoints()); }
        }
        /** One world tick in the production order: input, combat pre-move, movement, combat post-move. */
        void tick() {
            player.resetMasks(); npc.resetMasks();
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
            if (session != null) session.tickInput();
            combat.beforeMovement();
            if (session != null) session.tickMove(); else player.processMovement();
            npc.processNative950Movement();
            combat.afterMovement();
        }
        /** Builds this tick's PLAYER_INFO/NPC_INFO frames from the post-movement world and decrypts them. */
        void publish() {
            output.clear();
            List<Player> players = Collections.singletonList(player);
            frames.beginFrames(players);
            if (session != null) session.tickFrame(frames, Collections.singletonList(npc), players);
            else frames.encode(new Native950Frames.Frame(player, channel, players, Collections.singletonList(npc), null, false, 7, preX, preY, prePlane));
            view.synchronize(player, channel, 7, false, Collections.singletonList(npc));
            if (session != null) session.tickEnd(); else channel.write(Native950Packets.tickEnd());
            drain();
        }
        /** Encrypted ground-click walk (opcode 88, 5 bytes: y BE, modifier+128, (x&255)+128, x>>>8), routed by the session. */
        void walk(WorldTile target) {
            ByteBuf b = Unpooled.buffer(6);
            b.writeByte((88 + clientCipher.getAsInt()) & 255);
            b.writeShort(target.getY()); b.writeByte(128); b.writeByte(((target.getX() & 255) + 128) & 255); b.writeByte(target.getX() >>> 8);
            channel.writeInbound(b); channel.runPendingTasks();
            long before = session.snapshot().actionsDrained;
            tick();
            check(session.snapshot().actionsDrained == before + 1, "One encrypted walk decoded by the session");
            check(player.hasWalkSteps() || (player.getX() != preX || player.getY() != preY), "The session routed the walk into steps");
            inputs++;
        }
        /** A clear tile the given distance east of the player's contact tile with a walkable route. */
        WorldTile walkable(int distance) {
            for (int dx = distance; dx <= distance + 3; dx++) for (int dy = -2; dy <= 2; dy++) {
                WorldTile tile = new WorldTile(contact.getX() + dx, contact.getY() + dy, 0);
                if (!World.isFloorFree(0, tile.getX(), tile.getY(), 1)) continue;
                if (Native950MeleeCombat.distanceToFootprint(tile, home, npc.getSize()) > 6) continue;
                int route = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), 0, 1,
                        new com.rs.game.route.strategy.FixedTileStrategy(tile.getX(), tile.getY()), false);
                if (route > 0 && !com.rs.game.route.RouteFinder.lastIsAlternative()) return tile;
            }
            throw new AssertionError("No walkable tile at range " + distance);
        }
        /** An engine relocation (what a teleport or a plane change does), not a walk. */
        void relocate(WorldTile tile) {
            player.resetWalkSteps(); player.setNextWorldTile(null); player.setLocation(tile);
            World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion(); player.resetMasks();
        }
        Frame last(ServerPacket kind) { for (int i = output.size() - 1; i >= 0; i--) if (output.get(i).kind == kind) return output.get(i); return null; }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "950 transport did not produce bytes"); ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    check(kind != null, "Unknown 950 opcode or cipher mismatch " + opcode);
                    int length = kind.size(); if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                    check(length >= 0 && length <= bytes.readableBytes(), "Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length]; bytes.readBytes(body); output.add(new Frame(kind, body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException(); check(channel.isActive() && transport.terminalFailure() == null, "950 transport disconnected or failed");
        }
        public void close() {
            combat.detach(player); combat.clear(); view.close();
            if (session != null) session.close();
            frames.release(player);
            if (World.getPlayers().get(player.getIndex()) == player) World.removeNative950Player(player);
            World.removeNative950Npc(npc); channel.finishAndReleaseAll();
        }
    }

    private static WorldTile clearHome(int size) {
        for (int x = 3252; x <= 3262; x++) for (int y = 3230; y <= 3244; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            if (Native950MeleeReach.clearFootprint(tile, size) && !Native950MeleeReach.contactTiles(tile, size).isEmpty()
                    && World.isFloorFree(0, x + size + 2, y, 1)) return tile;
        }
        throw new AssertionError("No clear 950 test footprint for size " + size);
    }
    private static boolean endsWith(byte[] bytes, byte[] suffix) {
        if (bytes.length < suffix.length) return false;
        for (int i = 0; i < suffix.length; i++) if (bytes[bytes.length - suffix.length + i] != suffix[i]) return false;
        return true;
    }
    private static String hex(byte[] bytes) { StringBuilder s = new StringBuilder(); for (byte b : bytes) s.append(String.format("%02x ", b & 255)); return s.toString().trim(); }
}

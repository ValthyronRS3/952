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
import com.rs.game.player.controllers.Wilderness;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.buffer.ByteBuf;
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
 * TOP50 stream combat2: the per-row RS3 wiki corrections ({@link Native950CombatRowCorrections})
 * and the wiki's never-become-tolerant set.
 *
 * <p>Part A is a table-wide audit against the running cache: every corrected row still resolves,
 * its corrected life points, style, aggression flag and melee maximum hit are the ones the profile
 * carries, and every melee maximum hit is backed by the definition's own param 641 as well as the
 * wiki figure. Part B lands two corrected creatures on the encrypted wire and decodes the hit and
 * hit-bar bytes with a reader transcribed from the client-derived mask layout, never by calling
 * {@code Native950Hits} or the encoders. Part B2 proves the round 2 damage-type/reach split: a
 * creature the wiki and the cache's own combat class both type ranged or magic lands a
 * ranged/magic-typed hit <i>from one tile</i>, for the maximum in the cache's store for that damage
 * type rather than the melee store the two disagree on. Part C proves the tolerance exceptions on the live loop
 * through a real session: a never-tolerant creature keeps attacking after a ten-minute stay, the
 * same ordinary creature does not, and the Wilderness rule holds for a creature that <i>is</i>
 * tolerable elsewhere. Part D is the sibling {@code npcworld} stream's safety contract: an
 * unauthored creature, and a creature whose definition has drifted away from its correction, must
 * both degrade to a counted refusal or the authored row instead of throwing.
 *
 * <p>No listeners, no authentication, no account files (the session's save store is a temporary
 * directory). Run with {@code -Dvalthyron.native.verifyCache=true}; the second argument (optional)
 * is a staged data root.
 */
public final class Native950CombatRowsAcceptance {
    private static int checks, inputs, frames;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    /** Edimmu 10704: wiki "That never become tolerant". Tower Archer 688: ordinary, tolerable. */
    private static final int EDIMMU = 10704, TOWER_ARCHER = 688;
    /** Two corrected creatures Part B lands on the wire: the Lumbridge Farmer and Goblin. */
    private static final int FARMER = 7, GOBLIN = 12353;
    /**
     * Two creatures Part B2 lands on the wire for the damage-type/reach split: the Ice spider,
     * whose damage the wiki and cache param 26 both call Ranged, and the Ghost, whose damage both
     * call Magic. Both still stand one tile away, and both take the max-hit store of their own
     * damage type rather than the melee one.
     */
    private static final int ICE_SPIDER = 64, GHOST = 103;

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950CombatRowsAcceptance <950-flat-cache-directory> [data-root]");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        if (args.length > 1) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        Native950CombatRowCorrections.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS combat rows: " + checks + " checks, " + inputs + " encrypted inputs, " + frames
                + " independently decoded frames; " + Native950CombatRowCorrections.rows().size()
                + " corrected rows resolve with their wiki values, four land on the encrypted wire (two"
                + " corrected melee maxima and two creatures whose damage the wiki and cache param 26 retype"
                + " ranged or magic while they keep biting from one tile), the wiki's never-tolerant creatures"
                + " and the Wilderness keep their aggression past the tolerance threshold, and unauthored or"
                + " drifted creatures degrade without throwing.");
        System.out.println("LIMIT: the tolerance range is still the 64x64 map region (retail's radius is"
                + " unpublished) and the one-tile acquisition radius is the legacy engine's; the item exemptions"
                + " (greegree, Forinthry brace, Darkmeyer outfit, magic golem outfit) are not modelled, so those"
                + " creatures are never tolerant here; bosses and their minions, Daemonheim, the God Wars"
                + " factions, The Heart, the Black Knights' Catacombs and the Customs Officers are not modelled"
                + " at all. Hit marks carry engine HP x10, so a max hit that is not a multiple of ten floors.");
    }

    static void run() throws Exception {
        table();
        // clearHome reads collision, so the Lumbridge region has to be resident before it is asked.
        World.getRegion(12850, true);
        Path directory = Files.createTempDirectory("950-combat2-acceptance-");
        wire(FARMER, directory);
        wire(GOBLIN, directory);
        retypedWire(ICE_SPIDER, directory);
        retypedWire(GHOST, directory);
        neverTolerantCreatureKeepsAttacking(directory);
        ordinaryCreatureStillBecomesTolerant(directory);
        wildernessKeepsAnOtherwiseTolerableCreatureAggressive(directory);
        unauthoredAndDriftedCreaturesDegradeSafely();
    }

    // ------------------------------------------------------------------ Part A: the table

    static void table() {
        int life = 0, style = 0, aggression = 0, melee = 0, tolerance = 0, guildOwned = 0;
        int damage = 0, meleeReachDamage = 0, typedStore = 0, meleeStoreKept = 0;
        for (Native950CombatRowCorrections.Row row : Native950CombatRowCorrections.rows().values()) {
            if (row.neverTolerant()) {
                tolerance++;
                check(Native950CombatRowCorrections.neverTolerant(row.npcId),
                        "Never-tolerant flag not readable for " + row.npcId);
            }
            if (row.armour < 0) { // a never-tolerant-only row: no combat fields, nothing to guard
                check(row.lifePoints == 0 && row.style < 0 && row.aggressive == null && row.param641 == 0,
                        "An unguarded row must carry no combat correction: " + row.npcId);
                continue;
            }
            Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(row.npcId);
            check(r.profile != null, "Corrected row " + row.npcId + " refused: " + r.reason);
            Native950NpcCombatProfile p = r.profile;
            // The Warriors' Guild rebuilds its cyclopes from its own pinned wiki table after the
            // catalogue resolves them; that minigame owns those ids and this stream does not.
            if (Native950WarriorsGuild.combatProfile(p) != p) { guildOwned++; continue; }
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(row.npcId);
            check(definition != null && definition.combatLevel == row.combatLevel && p.combatLevel == row.combatLevel,
                    "Corrected row " + row.npcId + " no longer carries its pinned combat level");
            if (row.lifePoints > 0) {
                life++;
                check(p.hp == row.engineHitpoints() || Native950MeleeTrainingNpcs.match(row.npcId, row.armour) != null,
                        "Wiki life points not applied to " + row.npcId + ": " + p.hp + " vs " + row.engineHitpoints());
            }
            if (row.style >= 0) {
                style++;
                check(row.style == Native950CombatStyles.MELEE, "Only melee demotions are applied: " + row.npcId);
                check(p.attackStyle == Native950CombatStyles.MELEE && p.attackRange == 1,
                        "Melee demotion did not shorten the reach of " + row.npcId);
            }
            // The round 2 split: the wiki's damage type reaches the profile while the REACH stays
            // exactly what the authored row shipped. Both sources must still be present.
            if (row.damageType >= 0) {
                damage++;
                check(row.damageType != Native950CombatStyles.MELEE,
                        "A melee damage type is a style demotion, not a retype: " + row.npcId);
                Object combatClass = definition.clientScriptData == null ? null
                        : definition.clientScriptData.get(26);
                check(combatClass instanceof Integer && ((Integer) combatClass).intValue() == row.combatClass,
                        "Cache param 26 drifted for " + row.npcId);
                check(row.combatClass == Native950CombatRowCorrections.cacheCombatClass(row.damageType),
                        "The cache combat class no longer corroborates the wiki damage type for " + row.npcId);
                check(p.damageType == row.damageType,
                        "Wiki damage type not applied to " + row.npcId + ": " + p.damageType);
                check(p.attackStyle == row.authoredStyle && p.attackRange == row.reach(),
                        "A damage type correction moved the reach of " + row.npcId + ": style " + p.attackStyle
                                + " range " + p.attackRange);
                if (row.authoredStyle == Native950CombatStyles.MELEE) {
                    meleeReachDamage++;
                    check(p.attackRange == 1, "A retyped melee-reach creature must still bite from one tile: "
                            + row.npcId);
                }
                int store = row.damageType == Native950CombatStyles.RANGED ? 643 : 965;
                check(p.maxHitParam == store || p.maxHitParam == 641 || p.maxHitParam == 0,
                        "Retyped creature " + row.npcId + " took an unrelated max-hit store " + p.maxHitParam);
                if (p.maxHitParam == store) typedStore++;
            }
            if (row.aggressive != null) {
                aggression++;
                check(p.aggressive == row.aggressive.booleanValue(),
                        "Wiki aggression flag not applied to " + row.npcId);
            }
            if (row.param641 > 0) {
                // Two sources: the definition's own melee max-hit store and the wiki figure.
                Object param = definition.clientScriptData == null ? null : definition.clientScriptData.get(641);
                check(param instanceof Integer && ((Integer) param).intValue() == row.param641,
                        "Cache param 641 drifted for " + row.npcId);
                check(row.meleeMaxHit == row.param641 / 10 || row.meleeMaxHit == (row.param641 + 5) / 10,
                        "Wiki melee max hit no longer corroborates param 641 for " + row.npcId);
                if (p.maxHitParam == 641) {
                    melee++;
                    check(p.exactMaxHit && p.maxHit == row.engineMaxHit() && p.maxHit * 10 <= row.meleeMaxHit,
                            "Corrected melee max hit not applied to " + row.npcId + ": " + p.maxHit);
                    // Kept by a retyped creature only when the cache has no store for its own type.
                    if (row.damageType >= 0) meleeStoreKept++;
                } else {
                    // Superseded: the creature's damage type has its own store in the cache, and a
                    // maximum must come from the store that matches the damage, never the other one.
                    check(row.damageType >= 0 && p.damageType == row.damageType && p.exactMaxHit
                                    && p.maxHitParam == (row.damageType == Native950CombatStyles.RANGED ? 643 : 965),
                            "The melee max hit of " + row.npcId + " was dropped without a typed store");
                }
            }
        }
        check(life > 1300 && melee > 1000 && aggression > 380 && style > 30 && tolerance > 40
                        && damage > 200 && meleeReachDamage > 200 && typedStore > 200,
                "Correction table shrank unexpectedly: life=" + life + " melee=" + melee
                        + " aggression=" + aggression + " style=" + style + " tolerance=" + tolerance
                        + " damage=" + damage + " meleeReachDamage=" + meleeReachDamage
                        + " typedStore=" + typedStore);
        System.out.println("PASS table: " + Native950CombatRowCorrections.rows().size() + " corrected rows resolve - "
                + life + " life points, " + melee + " melee max hits backed by both param 641 and the wiki figure, "
                + aggression + " aggression flags, " + style + " demotions to melee (reach 1), "
                + damage + " wiki damage types corroborated by cache param 26 (" + meleeReachDamage
                + " of them still biting from one tile, " + typedStore + " taking their own max-hit store, "
                + meleeStoreKept + " keeping the melee store the cache gives them instead), "
                + tolerance + " never-tolerant creatures, " + guildOwned + " left to the Warriors' Guild.");
    }

    // ------------------------------------------------------------------ Part B: the wire

    /** Lands the creature's corrected maximum hit on a level-99 player and decodes the frames. */
    static void wire(int npcId, Path directory) throws Exception {
        Native950CombatRowCorrections.Row row = Native950CombatRowCorrections.row(npcId);
        check(row != null && row.param641 > 0, "No corrected melee max hit for " + npcId);
        try (Fixture f = new Fixture("wire-" + npcId, npcId, clearHome(1), directory, true)) {
            Player p = f.player; NPC npc = f.npc;
            int max = p.getMaxHitpoints();
            check(f.profile.exactMaxHit && f.profile.maxHit == row.engineMaxHit(),
                    "Fixture creature did not take its corrected max hit");
            check(row.lifePoints == 0 || f.profile.hp == row.engineHitpoints(),
                    "Fixture creature did not take its wiki life points");
            check(f.combat.attack(p, npc) == null, "The corrected creature was rejected as a target");
            Hit landed = null;
            for (int tick = 0; tick < 12 && landed == null; tick++) {
                f.tick();
                for (Hit hit : p.getNextHits()) if (hit.getSource() == npc && hit.getDamage() > 0) landed = hit;
            }
            check(landed != null, "The corrected creature never hit back");
            int shown = landed.getDamage() * 10;
            check(landed.getLook() == Hit.HitLook.MELEE_DAMAGE && shown == row.engineMaxHit() * 10,
                    "Pinned maximum must land as the corrected max hit, got " + shown);
            check(shown <= row.meleeMaxHit && shown > row.meleeMaxHit - 10,
                    "Displayed max hit " + shown + " is not the largest representable hit under the wiki's "
                            + row.meleeMaxHit);
            int bar = p.getNextHitBars().get(0).getType();
            f.publish();
            Frame info = f.last(ServerPacket.PLAYER_INFO);
            byte[] tail = playerHitsTail(0, shown, bar, (int) ((long) p.getHitpoints() * 255 / max));
            check(info != null && endsWith(info.body, tail), "Corrected hit did not reach the wire");
            int[] read = decodeVictimTail(info.body, tail.length);
            check(read[1] == shown, "Decoded wire damage " + read[1] + " is not " + shown);
            // The player fought back, so the creature is below full: it started at its wiki total.
            check(npc.getHitpoints() <= f.profile.hp && npc.getHitpoints() > 0,
                    "Creature life points left their wiki range during the encounter");
            System.out.println("DECODED " + npcId + " " + row.name + ": corrected max hit " + shown
                    + " LP on the wire (wiki " + row.meleeMaxHit + ", cache param 641 " + row.param641
                    + "); life points " + (f.profile.hp * 10) + " (wiki "
                    + (row.lifePoints > 0 ? String.valueOf(row.lifePoints) : "already authored correctly")
                    + "); page " + row.wikiPage);
        }
    }

    // ------------------------------------------------------- Part B2: the damage type / reach split

    /**
     * A creature the wiki and the cache's own combat class both type ranged or magic, but that the
     * authored row leaves at melee reach. It must land a ranged/magic-typed hit <i>from one tile</i>
     * and its maximum must come from the max-hit store of its damage type, not the melee store.
     * The damage is read back off the encrypted wire; the cache itself supplies both figures, so
     * the two stores disagreeing is what makes the decoded number evidence of the split.
     */
    static void retypedWire(int npcId, Path directory) throws Exception {
        Native950CombatRowCorrections.Row row = Native950CombatRowCorrections.row(npcId);
        check(row != null && row.damageType >= 0, "No corrected damage type for " + npcId);
        NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
        int store = row.damageType == Native950CombatStyles.RANGED ? 643 : 965;
        Object typed = definition.clientScriptData == null ? null : definition.clientScriptData.get(store);
        Object melee = definition.clientScriptData == null ? null : definition.clientScriptData.get(641);
        check(typed instanceof Integer && ((Integer) typed).intValue() >= 100,
                "Fixture creature " + npcId + " needs a usable param " + store);
        int typedParam = ((Integer) typed).intValue();
        try (Fixture f = new Fixture("retype-" + npcId, npcId, clearHome(1), directory, true)) {
            Player p = f.player; NPC npc = f.npc;
            int max = p.getMaxHitpoints();
            check(f.profile.damageType == row.damageType && f.profile.attackStyle == row.authoredStyle,
                    "Fixture creature did not take its corrected damage type");
            check(f.profile.attackStyle == Native950CombatStyles.MELEE && f.profile.attackRange == 1,
                    "The split must leave " + npcId + " at melee reach");
            check(f.profile.maxHitParam == store && f.profile.exactMaxHit
                            && f.profile.maxHit == typedParam / 100,
                    "Maximum did not come from the damage type's own store for " + npcId);
            check(!(melee instanceof Integer) || ((Integer) melee).intValue() / 100 != f.profile.maxHit,
                    "Param 641 and param " + store + " agree for " + npcId + ", so this proves nothing");
            // One tile: the contact tile the fixture starts the player on touches the creature's box.
            check(Math.max(Math.abs(p.getX() - npc.getX()), Math.abs(p.getY() - npc.getY())) <= f.profile.size,
                    "The retyped creature must be fought from contact range");
            check(f.combat.attack(p, npc) == null, "The retyped creature was rejected as a target");
            Hit landed = null;
            for (int tick = 0; tick < 12 && landed == null; tick++) {
                f.tick();
                for (Hit hit : p.getNextHits()) if (hit.getSource() == npc && hit.getDamage() > 0) landed = hit;
            }
            check(landed != null, "The retyped creature never hit back");
            Hit.HitLook expected = row.damageType == Native950CombatStyles.RANGED
                    ? Hit.HitLook.RANGE_DAMAGE : Hit.HitLook.MAGIC_DAMAGE;
            check(landed.getLook() == expected, "A retyped creature must land " + expected + ", got " + landed.getLook());
            int shown = landed.getDamage() * 10;
            check(shown == typedParam / 100 * 10, "Retyped maximum " + shown + " is not the typed store's figure");
            int bar = p.getNextHitBars().get(0).getType();
            f.publish();
            Frame info = f.last(ServerPacket.PLAYER_INFO);
            byte[] tail = playerHitsTail(0, shown, bar, (int) ((long) p.getHitpoints() * 255 / max));
            check(info != null && endsWith(info.body, tail), "Retyped hit did not reach the wire");
            int[] read = decodeVictimTail(info.body, tail.length);
            check(read[1] == shown, "Decoded wire damage " + read[1] + " is not " + shown);
            System.out.println("DECODED " + npcId + " " + row.name + ": damage typed "
                    + (row.damageType == Native950CombatStyles.RANGED ? "Ranged" : "Magic")
                    + " by the wiki and by cache param 26 = " + row.combatClass + ", landed from "
                    + f.profile.attackRange + " tile for " + shown + " LP off cache param " + store + " = "
                    + typedParam + " (the melee store says " + melee + "); page " + row.wikiPage);
        }
    }

    // ------------------------------------------------------------------ Part C: tolerance exceptions

    static void neverTolerantCreatureKeepsAttacking(Path directory) throws Exception {
        check(Native950CombatRowCorrections.neverTolerant(EDIMMU), "Edimmu 10704 must be in the never-tolerant set");
        try (Fixture f = new Fixture("tol-never", EDIMMU, clearHome(1), directory, false)) {
            Player p = f.player; NPC npc = f.npc;
            f.level(Skills.HITPOINTS, 99);
            for (int tick = 0; tick < 1000; tick++) f.tick();
            check(!npc.isNative950CombatEngaged() && p.getAttackedBy() == null,
                    "Out of the acquisition radius nothing should have engaged during the stay");
            int hp = p.getHitpoints();
            f.walk(f.contact, 6);
            check(p.getX() == f.contact.getX() && p.getY() == f.contact.getY(),
                    "The encrypted walk should have moved the player onto the contact tile");
            check(npc.isNative950CombatEngaged() && p.getHitpoints() < hp,
                    "A never-tolerant creature must still attack after a ten-minute stay in the region");
            System.out.println("PASS tolerance: Edimmu 10704 (\"Aggressiveness\": never becomes tolerant) attacked a"
                    + " player who had stood in its region for 1000 ticks.");
        }
    }

    static void ordinaryCreatureStillBecomesTolerant(Path directory) throws Exception {
        check(!Native950CombatRowCorrections.neverTolerant(TOWER_ARCHER), "Tower Archer 688 is an ordinary creature");
        try (Fixture f = new Fixture("tol-ordinary", TOWER_ARCHER, clearHome(1), directory, false)) {
            Player p = f.player; NPC npc = f.npc;
            for (int tick = 0; tick < 1000; tick++) f.tick();
            int hp = p.getHitpoints();
            f.walk(f.contact, 10);
            check(p.getX() == f.contact.getX() && p.getY() == f.contact.getY(),
                    "The encrypted walk should have moved the player onto the contact tile");
            check(!npc.isNative950CombatEngaged() && p.getHitpoints() == hp,
                    "The control creature must still become tolerant after the same stay");
            System.out.println("PASS tolerance: the ordinary Tower Archer 688 control still went docile after the"
                    + " same 1000-tick stay, so the exception is per creature and not a disabled timer.");
        }
    }

    static void wildernessKeepsAnOtherwiseTolerableCreatureAggressive(Path directory) throws Exception {
        WorldTile home = wildernessHome();
        check(Wilderness.isAtWild(home), "Fixture home must be inside the engine's Wilderness box");
        try (Fixture f = new Fixture("tol-wild", TOWER_ARCHER, home, directory, false)) {
            Player p = f.player; NPC npc = f.npc;
            check(Wilderness.isAtWild(p), "The player must be in the Wilderness too");
            for (int tick = 0; tick < 1000; tick++) f.tick();
            int hp = p.getHitpoints();
            f.walk(f.contact, 6);
            check(p.getX() == f.contact.getX() && p.getY() == f.contact.getY(),
                    "The encrypted walk should have moved the player onto the contact tile");
            check(npc.isNative950CombatEngaged() && p.getHitpoints() < hp,
                    "In the Wilderness the same creature must not become tolerant");
            System.out.println("PASS tolerance: Tower Archer 688 at " + home.getX() + "," + home.getY()
                    + " kept attacking past the threshold - \"most monsters in the Wilderness, including those"
                    + " that would be tolerant elsewhere\".");
        }
    }

    // ------------------------------------------------------------------ Part D: degrade safely

    /**
     * The sibling {@code npcworld} stream places far more creatures than the authored tables cover.
     * A creature with no authored row, and one whose definition no longer matches its correction,
     * must both be counted and logged rather than throwing out of the region drain.
     */
    static void unauthoredAndDriftedCreaturesDegradeSafely() {
        int unauthored = -1;
        // The refusal npcworld will actually meet: a creature the client lets you attack that has
        // no authored combat row at all.
        for (int id = 1; id < 30000 && unauthored < 0; id++) {
            if (NPCCombatDefinitionsDataParser.getDefinitions().get(id) != null) continue;
            NPCDefinitions definition;
            try { definition = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (definition == null || definition.menuOptions == null) continue;
            for (String option : definition.menuOptions) if ("Attack".equalsIgnoreCase(option)) unauthored = id;
        }
        check(unauthored > 0, "Expected at least one placed-but-unauthored creature id");
        Native950NpcCombatCatalog.Resolution refusal = Native950NpcCombatCatalog.inspectRunningCache(unauthored);
        check(refusal.profile == null && refusal.reason != null,
                "An unauthored creature must produce a counted refusal, not a profile");
        Native950MeleeCombat loop = new Native950MeleeCombat(Thread.currentThread());
        NPC npc = NPC.createNative950Diagnostic(unauthored, clearHome(1));
        try {
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            loop.register(npc);
            check(!loop.supports(npc), "An unauthored creature must not be armed");
            check(loop.status().contains("fighters=0"), "An unauthored creature must arm nothing: " + loop.status());
        } finally { World.removeNative950Npc(npc); loop.clear(); }

        // Drift: match(...) refuses a correction whose armour rating no longer agrees, and the
        // authored row stands. Counted on staleMatches, never thrown.
        Native950CombatRowCorrections.Row row = Native950CombatRowCorrections.row(GOBLIN);
        check(row != null && row.armour > 0, "Goblin 12353 should carry a guarded correction");
        int before = Native950CombatRowCorrections.staleMatches();
        check(Native950CombatRowCorrections.match(GOBLIN, Integer.valueOf(row.armour + 1), row.combatLevel) == null,
                "A drifted armour rating must refuse the correction");
        check(Native950CombatRowCorrections.match(GOBLIN, null, row.combatLevel) == null,
                "A definition with no armour rating must refuse the correction");
        check(Native950CombatRowCorrections.match(GOBLIN, Integer.valueOf(row.armour), row.combatLevel + 1) == null,
                "A drifted combat level must refuse the correction");
        check(Native950CombatRowCorrections.staleMatches() == before + 3, "Drift must be counted, not thrown");
        check(Native950CombatRowCorrections.match(GOBLIN, Integer.valueOf(row.armour), row.combatLevel) == row,
                "The live definition still matches, so the correction applies");
        System.out.println("PASS degradation: unauthored creature " + unauthored + " refused with \""
                + refusal.reason + "\" and armed nothing; three drifted lookups fell back to the authored row"
                + " and were counted on staleMatches.");
    }

    // ------------------------------------------------------------------ transcribed wire layout

    /** See Native950CombatDataAcceptance for the derivation; this is the same client-derived tail. */
    static byte[] playerHitsTail(int type, int damageLp, int barId, int barPercent) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(1 + 128);
        smart(out, type); smart(out, damageLp); smart(out, 0);
        out.write((-1) & 255);
        smart(out, barId); smart(out, 0); smart(out, 0); out.write((-barPercent) & 255); out.write(0);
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

    // ------------------------------------------------------------------ fixture

    private static final class Frame { final ServerPacket kind; final byte[] body; Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; } }

    /** One temporary native player on a real session beside one live creature at a chosen home. */
    private static final class Fixture implements AutoCloseable {
        final int[] seed = {41, 29, 17, 3};
        final Native950Isaac cipher = new Native950Isaac(seed), clientCipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames frames950 = new Native950EntityFrames();
        final Native950NpcViewport view = new Native950NpcViewport();
        final List<Frame> output = new ArrayList<Frame>();
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
            public double unit() { return 1.0; }
        }, new Native950MeleeCombat.Rewards() { public void hit(Player p, NPC n, int d) { } public void death(NPC n, Player p) { } });
        final NPC npc; final Player player; final Native950Session session; final WorldTile home, contact;
        final Native950NpcCombatProfile profile;
        int preX, preY, prePlane;

        Fixture(String name, int npcId, WorldTile where, Path directory, boolean adjacent) throws Exception {
            World.getRegion(where.getRegionId(), true);
            profile = Native950NpcCombatCatalog.fromRunningCache(npcId);
            check(profile != null, "Missing profile for fixture " + npcId + ": "
                    + Native950NpcCombatCatalog.inspectRunningCache(npcId).reason);
            home = where;
            npc = NPC.createNative950Diagnostic(npcId, home);
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc);
            check(combat.supports(npc), "Live loop did not admit " + npcId);
            List<WorldTile> tiles = Native950MeleeReach.contactTiles(home, profile.size);
            check(!tiles.isEmpty(), "No contact tile around " + npcId);
            contact = tiles.get(0);
            WorldTile start = adjacent ? contact : new WorldTile(home.getX() + profile.size + 2, home.getY(), home.getPlane());
            check(World.isFloorFree(home.getPlane(), start.getX(), start.getY(), 1), "Player start is blocked");
            player = Player.createNative950(name, start, channel);
            player.setActive(true); player.setRunning(true);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950World.installVarpSink(player);
            Native950World.SceneConfig scene = new Native950World.SceneConfig(start.getX(), start.getY(), start.getPlane(), 1, 7, 0, 0, 0);
            Native950SaveStore store = new Native950SaveStore(directory);
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            session = new Native950Session(player, channel, transport, scene, new Native950Content(catalog, bank), store, store.load(name), null);
            session.initialAppearance(null);
            for (Native950Packets.Packet packet : frames950.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap);
            for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(frames950); drain();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            player.getCombatDefinitions().setAutoRetaliate(false);
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1307, 1));
            level(Skills.HITPOINTS, 99);
            player.getAppearence().generateAppearenceData();
            combat.attach(player);
            player.setHitpoints(player.getMaxHitpoints());
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
            publish();
            player.resetMasks(); npc.resetMasks(); output.clear();
        }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
            if (skill == Skills.HITPOINTS) { Native950MeleeGear.refreshLifeBonus(player); player.setHitpoints(player.getMaxHitpoints()); }
        }
        void tick() {
            player.resetMasks(); npc.resetMasks();
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
            session.tickInput();
            combat.beforeMovement();
            session.tickMove();
            npc.processNative950Movement();
            combat.afterMovement();
        }
        void publish() {
            output.clear();
            List<Player> players = Collections.singletonList(player);
            frames950.beginFrames(players);
            session.tickFrame(frames950, Collections.singletonList(npc), players);
            view.synchronize(player, channel, 7, false, Collections.singletonList(npc));
            session.tickEnd();
            drain();
        }
        /**
         * Encrypted ground-click walk (client opcode 88, 5 bytes: y BE, modifier+128,
         * (x&255)+128, x>>>8) routed by the real session, then walked out over real ticks.
         */
        void walk(WorldTile target, int ticks) {
            ByteBuf b = io.netty.buffer.Unpooled.buffer(6);
            b.writeByte((88 + clientCipher.getAsInt()) & 255);
            b.writeShort(target.getY()); b.writeByte(128);
            b.writeByte(((target.getX() & 255) + 128) & 255); b.writeByte(target.getX() >>> 8);
            channel.writeInbound(b); channel.runPendingTasks();
            long before = session.snapshot().actionsDrained;
            tick();
            check(session.snapshot().actionsDrained == before + 1, "One encrypted walk decoded by the session");
            inputs++;
            for (int i = 0; i < ticks; i++) tick();
        }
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
                    ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.isDerived() && row.opcode() == opcode) { kind = row; break; }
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
            session.close();
            frames950.release(player);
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
    /** A clear one-tile footprint inside the engine's own Wilderness box (Wilderness.isAtWild). */
    private static WorldTile wildernessHome() {
        for (int x = 3080; x <= 3140; x++) for (int y = 3530; y <= 3560; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            if (!Wilderness.isAtWild(tile)) continue;
            World.getRegion(tile.getRegionId(), true);
            if (Native950MeleeReach.clearFootprint(tile, 1) && !Native950MeleeReach.contactTiles(tile, 1).isEmpty()
                    && World.isFloorFree(0, x + 3, y, 1)) return tile;
        }
        throw new AssertionError("No clear Wilderness test footprint");
    }
    private static boolean endsWith(byte[] bytes, byte[] suffix) {
        if (bytes.length < suffix.length) return false;
        for (int i = 0; i < suffix.length; i++) if (bytes[bytes.length - suffix.length + i] != suffix[i]) return false;
        return true;
    }
}

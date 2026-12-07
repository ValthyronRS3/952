package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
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
 * TOP50 stream {@code npcanim} (round 4): a creature actually plays its attack animation, and the
 * placed creatures that had no combat row at all stop standing inert.
 *
 * <p>Part A audits the shipped animation table against the running cache: every creature still
 * hashes to its pin and still names its weapon struct in parameter 2816, every struct still
 * publishes 2914/2917, the wiki's named carrier item still resolves to a struct publishing the same
 * pair, and both sequences still decode. Part B lands a creature on the encrypted wire and finds
 * the animation mask block inside NPC_INFO, decoded with an encoder transcribed here rather than by
 * calling {@code Native950NpcMasks}, on the same tick as the swing that damaged the player - and
 * then the block sequence when the creature itself is hit. Part C is the negative control: DARK
 * WIZARD 8872, the exact id the live capture shows the user fighting, fights for twelve ticks and
 * emits no animation block at all, because nothing on this revision publishes one for it or for
 * any of the other nine attackable dark wizards. Part D proves the supplied combat
 * rows: a Desert wolf, refused as "missing authored combat row" before, resolves to the wiki's
 * statistics, is checked against the cache and lands a real hit. Part E is the regression the fix
 * exists for: the profile's attack animation is negative without the table.</p>
 *
 * <p>No listeners, no authentication, no account files (the session's save store is a temporary
 * directory). Run with {@code -Dvalthyron.native.verifyCache=true}; the second argument (optional)
 * is a staged data root.</p>
 */
public final class Native950NpcAttackAnimationsAcceptance {
    private static int checks, animationFrames, admittedRows, refusedRows, admittedDistanceRows;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    /** The wire fixture: Falador guard 9, whose wiki version label for this very id is "Sword". */
    private static final int GUARD = 9;
    /**
     * The creature the user actually reported. The live capture
     * {@code temp/top50/live-session-2026-09-21.log} shows {@code Melee target player=1 npc=604
     * id=8872} at 3220,3376 - the Varrock stone circle - followed by eleven
     * {@code Melee hit 604 -> 32769} lines, so the dark wizard that damaged the player while
     * standing still is <b>8872</b>, not the 172/174/3242-3244 group. Nothing on this revision
     * publishes an attack animation for any of them.
     */
    private static final int DARK_WIZARD = 8872;
    /**
     * Every ATTACKABLE creature this cache names "Dark wizard". None carries parameter 2816, so
     * none of them can be given a sequence by the route this stream found. Asserting the whole set
     * stops the refusal from being narrower than the name the user used.
     */
    private static final int[] DARK_WIZARDS = {172, 174, 3242, 3243, 3244, 3245, 8871, 8872, 8873, 8874};
    /**
     * Round 5 split: 172, 174 and 3242-3245 carry no weapon model either - none of their models is
     * any item's worn model - and none of the six is placed anywhere in this world, so they stay
     * silent. 8871-8874, the Varrock stone-circle four and the only dark wizards a player can meet,
     * ARE drawn holding a staff (8874 a Death guard), and {@code Native950NpcDrawnWeapons} sources
     * their sequence from it.
     */
    private static final int[] DARK_WIZARDS_WITHOUT_A_DRAWN_WEAPON = {172, 174, 3242, 3243, 3244, 3245};
    private static final int[] DARK_WIZARDS_WITH_A_DRAWN_WEAPON = {8871, 8872, 8873, 8874};
    /**
     * The wire negative control, round 5: a RAT. It is the most placed creature in this world (240
     * placements), it fights, and no source on this revision publishes its swing - an animal has no
     * weapon, so neither parameter 2816 nor a drawn weapon model can reach it. Round 4 used dark
     * wizard 8872 here; that creature now animates, so the control moved to one that genuinely does
     * not.
     */
    private static final int SILENT_CREATURE = 47;
    /**
     * The three creatures named "Dark wizard" that DO publish a weapon struct: 29292 (level 114),
     * 29293 "Dark wizard elder" and 29294 "Dark wizard master", all naming struct 14938. None of
     * them is placed and none is shipped, but they are asserted here so the report's refusal stays
     * a statement about the dark wizards a player can meet rather than about the name.
     */
    private static final int[] DARK_WIZARDS_WITH_A_STRUCT = {29292, 29293, 29294};
    /** The inert creature from the live log: "NPC combat unavailable id=6050: missing authored combat row". */
    private static final int DESERT_WOLF = 6050;

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950NpcAttackAnimationsAcceptance <950-flat-cache-directory> [data-root]");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        if (args.length > 1) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        Native950NpcAttackAnimations.verifyCacheBindings();
        Native950PlacedCombatRows.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS npcanim: " + checks + " checks, " + animationFrames
                + " independently decoded NPC_INFO animation blocks; all "
                + Native950NpcAttackAnimations.rows().size() + " shipped animation rows re-verify against the"
                + " cache pins, the creature's own parameter 2816 and the struct's 2914/2917, a guard swings"
                + " its published sword sequence on the encrypted wire on the same tick it damages the player"
                + " and plays its block sequence when hit, a Rat - the most placed creature in this world and"
                + " an animal with no weapon - still emits nothing because nothing publishes one for it,"
                + " and a Desert wolf that was refused as \"missing authored combat row\""
                + " now fights with the wiki's own statistics checked against the cache.");
        System.out.println("LIMIT: a verified sequence id and a correct NPC_INFO block do not prove the"
                + " client renders that sequence on that creature's model - only a live client does."
                + " Every creature in THIS table fights from one tile; the distance attackers that animate"
                + " are the round-5 drawn-weapon rows (Native950NpcDrawnWeaponsAcceptance). Most placed"
                + " creatures still swing silently, and the largest family among them - animals - has no"
                + " weapon and so no source on this revision at all.");
    }

    private static void run() {
        try {
            Path directory = Files.createTempDirectory("native950-npcanim");
            tableMatchesTheCache();
            animationLeavesOnTheWire(directory);
            darkWizardStillEmitsNothing(directory);
            desertWolfFightsWithWikiStatistics(directory);
            regressionTheFixExistsFor();
        } catch (Exception failure) {
            throw failure instanceof RuntimeException ? (RuntimeException) failure : new RuntimeException(failure);
        }
    }

    // --------------------------------------------------------------------- Part A

    static void tableMatchesTheCache() {
        check(!Native950NpcAttackAnimations.rows().isEmpty(), "The attack animation table must not be empty");
        for (Native950NpcAttackAnimations.Row row : Native950NpcAttackAnimations.rows().values()) {
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(row.npcId);
            check(npc != null && npc.name != null && npc.name.trim().equals(row.npcName),
                    "Creature " + row.npcId + " is not named " + row.npcName);
            Object pointer = npc.clientScriptData == null ? null
                    : npc.clientScriptData.get(Integer.valueOf(Native950NpcAttackAnimations.PARAM_WEAPON_STRUCT));
            check(pointer instanceof Integer && ((Integer) pointer).intValue() == row.struct,
                    "Creature " + row.npcId + " no longer names weapon struct " + row.struct
                            + " in parameter 2816; got " + pointer);
            RS3GeneralRequirementMap struct = RS3GeneralRequirementMap.getMap(row.struct);
            check(struct != null && struct.getValues() != null, "Struct " + row.struct + " is absent");
            check(Integer.valueOf(row.attackSequence).equals(struct.getValues().get(Long.valueOf(2914))),
                    "Struct " + row.struct + " parameter 2914 is not " + row.attackSequence);
            check(Integer.valueOf(row.blockSequence).equals(struct.getValues().get(Long.valueOf(2917))),
                    "Struct " + row.struct + " parameter 2917 is not " + row.blockSequence);
            // The second source: the wiki's named weapon, resolved in the cache by that exact name,
            // reaches a struct publishing the same two sequences.
            ItemDefinitions item = ItemDefinitions.getItemDefinitions(row.itemId);
            check(item != null && item.getName() != null && item.getName().trim().equals(row.itemName),
                    "Item " + row.itemId + " is not named " + row.itemName);
            Object itemStruct = item.clientScriptData == null ? null
                    : item.clientScriptData.get(Integer.valueOf(Native950NpcAttackAnimations.PARAM_ITEM_STRUCT));
            check(itemStruct instanceof Integer, "Item " + row.itemId + " publishes no weapon struct");
            RS3GeneralRequirementMap carrier = RS3GeneralRequirementMap.getMap(((Integer) itemStruct).intValue());
            check(carrier != null && carrier.getValues() != null
                            && Integer.valueOf(row.attackSequence).equals(carrier.getValues().get(Long.valueOf(2914)))
                            && Integer.valueOf(row.blockSequence).equals(carrier.getValues().get(Long.valueOf(2917))),
                    "The wiki's named weapon " + row.itemName + " does not publish " + row.attackSequence
                            + "/" + row.blockSequence);
            for (int sequence : new int[] {row.attackSequence, row.blockSequence}) {
                byte[] raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127);
                check(Native950NpcAttackAnimations.durationCycles(sequence, raw) > 0,
                        "Sequence " + sequence + " does not decode to a positive duration");
            }
            Native950NpcCombatCatalog.Resolution resolution = Native950NpcCombatCatalog.inspectRunningCache(row.npcId);
            if (resolution.profile == null) {
                refusedRows++;
                System.out.println("ROW " + row.npcId + " " + row.npcName + ": attack " + row.attackSequence
                        + " block " + row.blockSequence + " verified, but the combat catalogue refuses the"
                        + " creature (" + resolution.reason + "), so it never gets to play them today.");
                continue;
            }
            admittedRows++;
            if (resolution.profile.attackStyle != Native950CombatStyles.MELEE) admittedDistanceRows++;
            check(resolution.profile.attackAnimation() == row.attackSequence,
                    "The profile did not carry the row's attack animation for " + row.npcId);
            check(resolution.profile.blockAnimation() == row.blockSequence,
                    "The profile did not carry the row's block animation for " + row.npcId);
            System.out.println("ROW " + row.npcId + " " + row.npcName + ": weapon struct " + row.struct
                    + " publishes attack " + row.attackSequence + " and block " + row.blockSequence
                    + " (parameters 2914/2917, which the cache types ANIMATION); the wiki page " + row.wikiPage
                    + " says \"" + row.wikiEvidence + "\" and its named " + row.itemName + " (#" + row.itemId
                    + ") publishes the same pair.");
        }
        check(admittedRows > 0, "No shipped animation row reaches a live creature");
        // Honesty about what the user will see: every creature this table reaches is a MELEE-REACH
        // creature (attackStyle MELEE, attackRange 1). Four of the guards deal RANGED-typed damage,
        // but they still walk into contact to do it, because nothing on this revision publishes a
        // per-creature reach (Native950MeleeCombat.npcReach). The creature the user described -
        // one that hits from seven tiles - is a dark wizard, and it gained nothing this round.
        check(admittedDistanceRows == 0, "A shipped row now reaches a creature that attacks from a"
                + " distance; the report and the live test steps must be updated to say so");
        System.out.println("SCOPE: all " + admittedRows + " live rows are melee-reach creatures"
                + " (attackStyle MELEE, attackRange 1); this round gives no animation to any creature"
                + " that attacks the player from a distance.");
        // Round 5 (stream npcanim2) supersedes this file's dark-wizard refusal, and says so here
        // rather than leaving a stale assertion: none of the ten carries parameter 2816, so THIS
        // table still lists none of them, but the four a player can actually meet - 8871-8874 at the
        // Varrock stone circle, the only placed ones - are drawn holding a staff (8874 a Death
        // guard), and npcanim2 sources their sequence from that model. The six unplaced ones carry
        // no weapon model either and stay silent.
        for (int wizard : DARK_WIZARDS) {
            check(Native950NpcAttackAnimations.row(wizard) == null,
                    "Dark wizard " + wizard + " must not be in THIS table: it publishes no parameter 2816");
        }
        for (int wizard : DARK_WIZARDS_WITHOUT_A_DRAWN_WEAPON) {
            check(Native950NpcAttackAnimations.attackFor(wizard) == -1,
                    "Dark wizard " + wizard + " must have no published attack animation");
            check(Native950NpcAttackAnimations.blockFor(wizard) == -1,
                    "Dark wizard " + wizard + " must have no published block animation");
        }
        for (int wizard : DARK_WIZARDS_WITH_A_DRAWN_WEAPON) {
            check(Native950NpcDrawnWeapons.row(wizard) != null,
                    "Dark wizard " + wizard + " should now take its sequence from the staff it is drawn with");
            check(Native950NpcAttackAnimations.attackFor(wizard)
                            == Native950NpcDrawnWeapons.attackFor(wizard),
                    "The round-5 drawn-weapon row for dark wizard " + wizard + " is not reached");
        }
    }

    // --------------------------------------------------------------------- Part B

    static void animationLeavesOnTheWire(Path directory) throws Exception {
        Native950NpcAttackAnimations.Row row = Native950NpcAttackAnimations.row(GUARD);
        check(row != null, "The wire fixture creature must be a shipped row");
        try (Fixture f = new Fixture("npcanimguard", GUARD, directory)) {
            Player p = f.player; NPC npc = f.npc;
            check(f.profile.attackAnim == -1,
                    "The inherited row for " + GUARD + " must still be -1, or this proves nothing");
            check(f.profile.attackAnimation() == row.attackSequence, "The profile lost its published attack");
            byte[] attackBlock = animationBlock(row.attackSequence);
            byte[] blockBlock = animationBlock(row.blockSequence);
            check(f.combat.attack(p, npc) == null, "The creature was rejected as a target");

            boolean sawAttackWithHit = false, sawBlock = false;
            for (int tick = 0; tick < 24 && !(sawAttackWithHit && sawBlock); tick++) {
                f.tick();
                boolean damagedThePlayer = false;
                for (Hit hit : p.getNextHits()) if (hit.getSource() == npc) damagedThePlayer = true;
                int queued = npc.getNextAnimation() == null ? -1 : npc.getNextAnimation().getIds()[0];
                f.publish();
                byte[] info = null;
                for (Frame frame : f.output) if (frame.kind == ServerPacket.NPC_INFO) info = frame.body;
                if (info == null) continue;
                if (queued == row.attackSequence) {
                    check(contains(info, attackBlock),
                            "NPC_INFO did not carry the independently encoded attack block for "
                                    + row.attackSequence);
                    animationFrames++;
                    // The user's complaint in one assertion: the creature that damages you is the
                    // creature that animates, on the same tick.
                    if (damagedThePlayer) sawAttackWithHit = true;
                } else if (queued == row.blockSequence) {
                    check(contains(info, blockBlock),
                            "NPC_INFO did not carry the independently encoded block for " + row.blockSequence);
                    animationFrames++;
                    sawBlock = true;
                }
            }
            check(sawAttackWithHit, "The creature never emitted its attack animation on a tick it damaged the player");
            check(sawBlock, "The creature never emitted its block animation when it was hit");
            System.out.println("DECODED " + GUARD + " " + row.npcName + ": NPC_INFO carried mask bit 3 with"
                    + " sequence " + row.attackSequence + " on the swing that damaged the player, and "
                    + row.blockSequence + " when the guard was hit; both encoded here from the smart2or4null"
                    + " walk rather than by calling the mask builder.");
        }
    }

    // --------------------------------------------------------------------- Part C

    static void darkWizardStillEmitsNothing(Path directory) throws Exception {
        // The refusal covers every attackable creature this cache calls a dark wizard, not one id.
        for (int id : DARK_WIZARDS) {
            check(Native950NpcAttackAnimations.row(id) == null,
                    "Dark wizard " + id + " must not be in the animation table");
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
            check(definition != null && definition.name != null
                            && "Dark wizard".equals(definition.name.trim()),
                    "NPC " + id + " is not the Dark wizard");
            check(definition.clientScriptData != null
                            && !definition.clientScriptData.containsKey(Integer.valueOf(2816)),
                    "Dark wizard " + id + " now carries a weapon struct; the refusal must be revisited");
        }
        // ...and it is a statement about the creatures a player meets, not about the name: three
        // unplaced definitions called "Dark wizard" DO name struct 14938, and none is shipped.
        for (int id : DARK_WIZARDS_WITH_A_STRUCT) {
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
            check(definition != null && definition.clientScriptData != null
                            && Integer.valueOf(14938).equals(definition.clientScriptData.get(Integer.valueOf(2816))),
                    "NPC " + id + " was recorded as a dark wizard that does publish struct 14938");
            check(Native950NpcAttackAnimations.row(id) == null,
                    "Nothing is shipped for the unplaced dark wizard " + id);
        }
        NPCDefinitions wizard = NPCDefinitions.getNPCDefinitions(DARK_WIZARD);
        // 8872's render is BAS 2698, not the 2699 of the 172/3242 group; both publish only
        // loop/walk/run slots, which is why the BAS route is a dead end for either of them.
        check(wizard.renderEmote == 2698, "Dark wizard " + DARK_WIZARD + " no longer renders through BAS 2698");
        // Round 5: the wire negative control is no longer a dark wizard, because the dark wizards a
        // player can meet now animate. It is a RAT - the most placed creature in this world, an
        // animal with no weapon at all, which no route on this revision can reach.
        NPCDefinitions rat = NPCDefinitions.getNPCDefinitions(SILENT_CREATURE);
        check(rat != null && "Rat".equals(rat.name.trim()), "NPC " + SILENT_CREATURE + " is not the Rat");
        check(Native950NpcAttackAnimations.row(SILENT_CREATURE) == null
                        && Native950NpcDrawnWeapons.row(SILENT_CREATURE) == null,
                "The negative control must not be in either animation table");
        check(rat.clientScriptData == null || !rat.clientScriptData.containsKey(Integer.valueOf(2816)),
                "The Rat now declares a weapon family; the refusal must be revisited");
        try (Fixture f = new Fixture("npcanimrat", SILENT_CREATURE, directory)) {
            Player p = f.player;
            check(f.profile.attackAnimation() == -1, "The Rat must have no attack animation");
            // PROVOKE rather than attack: a Rat dies in one of this fixture's maximum-damage hits,
            // and a corpse proves nothing. Provoked, it fights untouched for the whole window.
            check(f.combat.provoke(p, f.npc) == null, "The Rat refused to be provoked");
            boolean hit = false;
            for (int tick = 0; tick < 12; tick++) {
                f.tick();
                for (Hit h : p.getNextHits()) if (h.getSource() == f.npc) hit = true;
                check(f.npc.getNextAnimation() == null, "A creature with no source must not queue an invented"
                        + " sequence");
                f.publish();
            }
            check(hit, "The Rat never swung, so the negative proves nothing");
            check(f.profile.attackAnim == -1 && f.profile.attackAnimation() == -1,
                    "The Rat must have no attack animation from any source");
            System.out.println("PASS refusal: Rat " + SILENT_CREATURE + " - the most placed creature in this"
                    + " world - fought for twelve ticks, damaged the player and queued no sequence at all."
                    + " An animal carries no weapon, so neither parameter 2816 nor a drawn weapon model can"
                    + " reach it, and nothing was guessed to fill the gap. The dark wizards this file used to"
                    + " use as the control (8871-8874, the only placed ones) now animate through the staff"
                    + " they are drawn holding, which is why the control moved.");
        }
    }

    // --------------------------------------------------------------------- Part D

    static void desertWolfFightsWithWikiStatistics(Path directory) throws Exception {
        Native950PlacedCombatRows.Row row = Native950PlacedCombatRows.row(DESERT_WOLF);
        check(row != null, "The Desert wolf must have a supplied row");
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(DESERT_WOLF);
        check(profile != null, "The Desert wolf is still refused: "
                + Native950NpcCombatCatalog.inspectRunningCache(DESERT_WOLF).reason);
        check(profile.name.equals("Desert wolf"), "Resolved the wrong creature");
        // Level, life points and attack are the wiki's. The DEFENCE is 11, not the wiki's 7: this
        // creature already had an inherited npcstats.json row and the supplied table never
        // overrides one - only its combat row was missing. The disagreement is recorded in the TSV.
        check(profile.combatLevel == 12 && profile.hp == 165 && profile.attackLevel == 11
                        && profile.defenceLevel == 11,
                "The Desert wolf's profile is not level 12 / 1650 LP / 11 attack / the inherited 11 defence;"
                        + " got level " + profile.combatLevel + " / " + (profile.hp * 10) + " LP / "
                        + profile.attackLevel + " attack / " + profile.defenceLevel + " defence");
        check(NPCStatsDataParser.getDefinitions().get(Integer.valueOf(DESERT_WOLF)) != null
                        && Native950PlacedCombatRows.stats(DESERT_WOLF,
                                NPCStatsDataParser.getDefinitions().get(Integer.valueOf(DESERT_WOLF)))
                        == NPCStatsDataParser.getDefinitions().get(Integer.valueOf(DESERT_WOLF)),
                "The supplied stat row must not replace the inherited one");
        check(profile.exactMaxHit && profile.maxHit == 22 && profile.maxHitParam == 641,
                "The Desert wolf's max hit must be the cache's own store 641/100 = 22 engine HP; got "
                        + profile.maxHit + " exact=" + profile.exactMaxHit + " param=" + profile.maxHitParam);
        check(profile.attackSpeed == 4, "The Desert wolf's attack speed must be the cache's parameter 14");
        check(profile.attackStyle == Native950CombatStyles.MELEE && profile.attackRange == 1,
                "The Desert wolf must be a melee-reach creature");
        check(profile.attackAnimation() == -1,
                "The Desert wolf publishes no weapon struct, so it must still have no attack animation");
        // A supplied row never overrides an inherited one.
        check(Native950PlacedCombatRows.combat(GUARD,
                NPCCombatDefinitionsDataParser.getDefinitions().get(GUARD))
                        == NPCCombatDefinitionsDataParser.getDefinitions().get(GUARD),
                "A supplied row must never replace an inherited row");
        try (Fixture f = new Fixture("npcanimwolf", DESERT_WOLF, directory)) {
            Player p = f.player;
            check(f.combat.attack(p, f.npc) == null, "The Desert wolf was rejected as a target");
            int biggest = 0;
            boolean hit = false;
            for (int tick = 0; tick < 16; tick++) {
                f.tick();
                for (Hit h : p.getNextHits()) if (h.getSource() == f.npc) { hit = true; biggest = Math.max(biggest, h.getDamage()); }
                f.publish();
            }
            check(hit, "The Desert wolf still never attacks");
            check(biggest > 0 && biggest <= 22,
                    "The Desert wolf hit " + biggest + " engine HP, above the wiki's 220 life points");
            System.out.println("PASS rows: Desert wolf " + DESERT_WOLF + " was \"missing authored combat row\""
                    + " and now fights: level 12, 1650 life points and attack 11 from the wiki, speed 4 from"
                    + " cache parameter 14, a maximum of " + (22 * 10) + " life points from cache parameter 641,"
                    + " and the INHERITED defence " + profile.defenceLevel + " (the wiki says 7; the supplied"
                    + " table never overrides an existing stat row, and the disagreement is recorded in the"
                    + " TSV). Its hardest hit in sixteen ticks was " + (biggest * 10) + " life points.");
        }
    }

    // --------------------------------------------------------------------- Part E

    static void regressionTheFixExistsFor() {
        // Before this stream the whole of a creature's attack animation was the inherited 910 row.
        // Every creature in the shipped table carried -1 there, so every one of them swung silently.
        int silentBefore = 0;
        for (Native950NpcAttackAnimations.Row row : Native950NpcAttackAnimations.rows().values()) {
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.inspectRunningCache(row.npcId).profile;
            if (profile == null) continue;
            check(profile.attackAnim == -1, "Row " + row.npcId + " already had an inherited attack animation;"
                    + " the table must not silently disagree with one");
            check(profile.attackAnimation() == row.attackSequence, "Row " + row.npcId + " is not applied");
            silentBefore++;
        }
        check(silentBefore > 0, "No shipped row reaches a live creature, so nothing was fixed");
        System.out.println("PASS regression: all " + silentBefore + " live creatures in the table carried the"
                + " inherited -1 attack animation and were silent before this change; every one of them now"
                + " reports its published sequence, and no inherited animation was overridden.");
    }

    // --------------------------------------------------------------------- independent encoder

    /**
     * The 950 NPC animation mask block for one sequence in slot 0, transcribed from the parser walk
     * recorded on {@code Native950NpcMasks.MASK_ANIMATION} (bit 3: four inline {@code smart2or4null}
     * ids then a plain delay byte) rather than produced by calling the mask builder.
     */
    static byte[] animationBlock(int sequence) {
        // new Animation(id) fills all five id slots (game/com/rs/game/Animation.java:12-14) and the
        // encoder publishes the first four with delay 0, so that is what the wire must carry. This
        // four-slot shape is the one the user already confirmed rendering in the live client for
        // the creatures that do have an inherited animation (HANDOFF-950.md, basic melee milestone).
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) smart2or4null(out, sequence);
        out.write(0);
        return out.toByteArray();
    }

    private static void smart2or4null(ByteArrayOutputStream out, int value) {
        if (value == -1 || value < 0x7FFF) {
            int encoded = value == -1 ? 0x7FFF : value;
            out.write((encoded >>> 8) & 0xFF);
            out.write(encoded & 0xFF);
            return;
        }
        int encoded = value | 0x80000000;
        out.write((encoded >>> 24) & 0xFF);
        out.write((encoded >>> 16) & 0xFF);
        out.write((encoded >>> 8) & 0xFF);
        out.write(encoded & 0xFF);
    }

    static boolean contains(byte[] haystack, byte[] needle) {
        if (haystack == null || needle.length > haystack.length) return false;
        outer:
        for (int i = 0; i + needle.length <= haystack.length; i++) {
            for (int j = 0; j < needle.length; j++) if (haystack[i + j] != needle[j]) continue outer;
            return true;
        }
        return false;
    }

    // --------------------------------------------------------------------- fixture

    private static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    /** One temporary native player on a real session beside one live creature, at contact range. */
    private static final class Fixture implements AutoCloseable {
        final int[] seed = {41, 29, 17, 3};
        final Native950Isaac cipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed),
                new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames frames950 = new Native950EntityFrames();
        final Native950NpcViewport view = new Native950NpcViewport();
        final List<Frame> output = new ArrayList<Frame>();
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(),
                new Native950MeleeCombat.Rolls() {
                    public boolean accurate(long attack, long defence) { return true; }
                    public int damage(int maximum) { return maximum; }
                    public double unit() { return 1.0; }
                }, new Native950MeleeCombat.Rewards() {
                    public void hit(Player p, NPC n, int d) { }
                    public void death(NPC n, Player p) { }
                });
        final NPC npc; final Player player; final Native950Session session; final WorldTile home, contact;
        final Native950NpcCombatProfile profile;

        Fixture(String name, int npcId, Path directory) throws Exception {
            profile = Native950NpcCombatCatalog.fromRunningCache(npcId);
            check(profile != null, "Missing profile for fixture " + npcId + ": "
                    + Native950NpcCombatCatalog.inspectRunningCache(npcId).reason);
            home = clearHome(profile.size);
            World.getRegion(home.getRegionId(), true);
            npc = NPC.createNative950Diagnostic(npcId, home);
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc);
            check(combat.supports(npc), "Live loop did not admit " + npcId);
            List<WorldTile> tiles = Native950MeleeReach.contactTiles(home, profile.size);
            check(!tiles.isEmpty(), "No contact tile around " + npcId);
            contact = tiles.get(0);
            check(World.isFloorFree(home.getPlane(), contact.getX(), contact.getY(), 1), "Player start is blocked");
            player = Player.createNative950(name, contact, channel);
            player.setActive(true); player.setRunning(true);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950World.installVarpSink(player);
            Native950World.SceneConfig scene = new Native950World.SceneConfig(contact.getX(), contact.getY(),
                    contact.getPlane(), 1, 7, 0, 0, 0);
            Native950SaveStore store = new Native950SaveStore(directory);
            Native950ItemCatalog catalog = new Native950ItemCatalog(
                    Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11],
                    new int[11], Collections.emptyList(), Collections.emptyList());
            session = new Native950Session(player, channel, transport, scene,
                    new Native950Content(catalog, bank), store, store.load(name), null);
            session.initialAppearance(null);
            for (Native950Packets.Packet packet : frames950.admit(player, scene, Collections.singletonList(player)))
                channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap);
            for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(frames950); drain();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            player.getCombatDefinitions().setAutoRetaliate(false);
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1307, 1));
            level(Skills.HITPOINTS, 99);
            // r6 combatmath: the swing is now the 2026 basic attack (110-130% of ability damage, Attack (ability)).
            // At Attack/Strength 1 a Bronze 2h lands under one engine unit on a guard (18 AD x 130% x 34% = 8 LP)
            // and a 0 hit plays no block animation; Attack/Strength 10 (the live character's Attack) lands 5.
            level(Skills.ATTACK, 10); level(Skills.STRENGTH, 10);
            player.getAppearence().generateAppearenceData();
            combat.attach(player);
            player.setHitpoints(player.getMaxHitpoints());
            publish();
            player.resetMasks(); npc.resetMasks(); output.clear();
        }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
            if (skill == Skills.HITPOINTS) {
                Native950MeleeGear.refreshLifeBonus(player); player.setHitpoints(player.getMaxHitpoints());
            }
        }
        void tick() {
            player.resetMasks(); npc.resetMasks();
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
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "950 transport did not produce bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128)
                        opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket candidate : ServerPacket.values())
                        if (candidate.isDerived() && candidate.opcode() == opcode) { kind = candidate; break; }
                    check(kind != null, "Unknown 950 opcode or cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    check(length >= 0 && length <= bytes.readableBytes(), "Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length]; bytes.readBytes(body); output.add(new Frame(kind, body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            check(channel.isActive() && transport.terminalFailure() == null, "950 transport disconnected or failed");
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
            World.getRegion(tile.getRegionId(), true);
            if (Native950MeleeReach.clearFootprint(tile, size) && !Native950MeleeReach.contactTiles(tile, size).isEmpty()
                    && World.isFloorFree(0, x + size + 2, y, 1)) return tile;
        }
        throw new AssertionError("No clear 950 test footprint for size " + size);
    }
}

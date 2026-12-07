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
 * TOP50 stream {@code npcanim2} (round 5): the creatures the user reported still standing rigid -
 * the VARROCK GUARDS and the ELEMENTAL WIZARDS - swing the attack of the weapon the client draws in
 * their hand, and the round-4 table stops bypassing the render gate.
 *
 * <p>Part A re-derives every shipped row from the running cache independently of
 * {@code verifyCacheBindings}: the creature is still drawn with the model, the carrier item still
 * wears it and still names the struct, the struct still publishes 2914/2917, both sequences still
 * decode, the evidence class still matches the creature's parameter 2816 (present for class B,
 * absent for A and C), and - for a melee carrier - the number is the same one
 * {@code Native950MeleeWeapons} gives a PLAYER holding that very item. Part B lands Varrock guard
 * 5919 on the encrypted wire and finds sequence 37378 inside NPC_INFO, decoded with an encoder
 * transcribed here rather than by calling the mask builder, on the same tick the guard damaged the
 * player, then 18292 when the guard is hit. Part C does the same for FIRE WIZARD 2709, a creature
 * that attacks from seven tiles - the first distance attacker in this project to animate. Part D is
 * the regression: every one of these creatures carried the inherited -1 and was silent before this
 * change. Part E proves the render gate has teeth: Seren mage 22472 and Necromancer 22478 are
 * refused outright because their only candidate sequence is legacy and their stand is animaya, five
 * more rows have their BLOCK withheld for the same reason, and all sixteen round-4 rows still
 * pass.</p>
 *
 * <p>No listeners, no authentication, no account files (the session's save store is a temporary
 * directory). Run with {@code -Dvalthyron.native.verifyCache=true}; the second argument (optional)
 * is a staged data root.</p>
 */
public final class Native950NpcDrawnWeaponsAcceptance {
    private static int checks, animationFrames, liveRows, dataOnlyRows, playerCrossChecks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    /** The creature the user named first: the Varrock guard, drawn holding a Bronze sword. */
    private static final int VARROCK_GUARD = 5919;
    /** The other creature the user named: an elemental wizard, drawn holding a Magic staff. */
    private static final int FIRE_WIZARD = 2709;
    /** All four elemental wizards; the user said "the elemental wizards", not one of them. */
    private static final int[] ELEMENTAL_WIZARDS = {2709, 2710, 2711, 2712};
    /** All three Varrock guard ids from the wiki infobox: male, captain, female. */
    private static final int[] VARROCK_GUARDS = {5919, 5920, 9234};
    /** Refused by the render gate: legacy staff sequence 18321 on an animaya stand. */
    private static final int[] RENDER_REFUSED = {22472, 22478};
    /** Shipped rows whose BLOCK sequence the same gate withholds. */
    private static final int[] BLOCK_WITHHELD = {22470, 22471, 22488, 22489, 22498};

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950NpcDrawnWeaponsAcceptance <950-flat-cache-directory> [data-root]");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        if (args.length > 1) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        Native950NpcAttackAnimations.verifyCacheBindings();
        Native950NpcDrawnWeapons.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS npcanim2: " + checks + " checks, " + animationFrames
                + " independently decoded NPC_INFO animation blocks. All "
                + Native950NpcDrawnWeapons.rows().size() + " drawn-weapon rows re-derive from the cache"
                + " (creature model -> carrier item -> parameter 686 -> struct 2914/2917), "
                + playerCrossChecks + " of them match the sequence Native950MeleeWeapons gives a PLAYER"
                + " holding the same item, " + liveRows + " of them reach a creature that fights today ("
                + dataOnlyRows + " are data only), Varrock guard " + VARROCK_GUARD + " swings 37378 on the"
                + " encrypted wire on the tick it damages the player and flinches with 18292 when hit, and"
                + " Fire wizard " + FIRE_WIZARD + " - a seven-tile attacker - casts 18321 on the tick its"
                + " spell lands.");
        System.out.println("LIMIT: a verified sequence id and a correct NPC_INFO block do not prove the"
                + " CLIENT renders that sequence on that creature's model - only a live client does. The"
                + " drawn-model route is calibrated, not certain: on the 211 unambiguous definitions that"
                + " carry both routes the drawn weapon agrees with the declared family 183 times (86.7%),"
                + " and the 28 disagreements are all a neighbouring melee family. 575 placed creatures that"
                + " fight are still silent AFTER this change (613 before it), and the largest family among"
                + " them - animals - has no weapon, so no source on this revision publishes their swing at"
                + " all. For the four elemental wizards the drawn staff is NOT the only cache candidate:"
                + " the spell structs the shipped projectiles table already binds to them publish their own"
                + " ANIMATION-typed 2914 (Weaken 14745 = 18254, Fire Strike 14746 = 37281). The staff was"
                + " chosen because the spell route gives two candidates and no rule to pick between them,"
                + " and because 18321 shares frame archive 11509 with 18306, the cache's own two-handed"
                + " variant of that same cast - reasoning, not proof.");
    }

    private static void run() {
        try {
            Path directory = Files.createTempDirectory("native950-npcanim2");
            tableRederivesFromTheCache();
            userNamedCreaturesAreCovered();
            varrockGuardSwingsOnTheWire(directory);
            elementalWizardCastsOnTheWire(directory);
            regressionTheFixExistsFor();
            renderGateHasTeeth();
        } catch (Exception failure) {
            throw failure instanceof RuntimeException ? (RuntimeException) failure : new RuntimeException(failure);
        }
    }

    // --------------------------------------------------------------------- Part A

    static void tableRederivesFromTheCache() {
        check(!Native950NpcDrawnWeapons.rows().isEmpty(), "The drawn-weapon table must not be empty");
        for (Native950NpcDrawnWeapons.Row row : Native950NpcDrawnWeapons.rows().values()) {
            check(Native950NpcAttackAnimations.row(row.npcId) == null,
                    "Creature " + row.npcId + " is in both animation tables");

            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(row.npcId);
            check(npc != null && npc.name != null && npc.name.trim().equals(row.npcName),
                    "Creature " + row.npcId + " is not named " + row.npcName);
            check(has(npc.models, row.model),
                    "Creature " + row.npcId + " is not drawn with model " + row.model);

            Object declared = npc.clientScriptData == null ? null
                    : npc.clientScriptData.get(Integer.valueOf(Native950NpcDrawnWeapons.PARAM_WEAPON_STRUCT));
            if (row.declaresStruct())
                check(Integer.valueOf(row.struct).equals(declared),
                        "Class B row " + row.npcId + " must declare struct " + row.struct + "; got " + declared);
            else
                check(declared == null, "Creature " + row.npcId + " now declares a weapon family (" + declared
                        + "), so the drawn-model row is no longer the only source");

            ItemDefinitions item = ItemDefinitions.getItemDefinitions(row.itemId);
            check(item != null && item.getName() != null && item.getName().trim().equals(row.itemName),
                    "Carrier item " + row.itemId + " is not named " + row.itemName);
            check(has(new int[] {item.maleEquip1, item.femaleEquip1, item.maleEquip2, item.femaleEquip2}, row.model),
                    "Carrier item " + row.itemId + " does not wear model " + row.model);
            Object itemStruct = item.clientScriptData == null ? null
                    : item.clientScriptData.get(Integer.valueOf(Native950NpcDrawnWeapons.PARAM_ITEM_STRUCT));
            check(Integer.valueOf(row.struct).equals(itemStruct),
                    "Carrier item " + row.itemId + " parameter 686 is not struct " + row.struct + "; got " + itemStruct);

            RS3GeneralRequirementMap struct = RS3GeneralRequirementMap.getMap(row.struct);
            check(struct != null && struct.getValues() != null, "Struct " + row.struct + " is absent");
            check(Integer.valueOf(row.attackSequence).equals(
                            struct.getValues().get(Long.valueOf(Native950NpcDrawnWeapons.PARAM_ATTACK_SEQUENCE))),
                    "Struct " + row.struct + " parameter 2914 is not " + row.attackSequence);
            check(Integer.valueOf(row.blockSequence).equals(
                            struct.getValues().get(Long.valueOf(Native950NpcDrawnWeapons.PARAM_BLOCK_SEQUENCE))),
                    "Struct " + row.struct + " parameter 2917 is not " + row.blockSequence);
            for (int sequence : new int[] {row.attackSequence, row.blockSequence})
                check(Native950NpcDrawnWeapons.durationCycles(sequence,
                                Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127)) > 0,
                        "Sequence " + sequence + " does not decode to a positive duration");

            // The attack must clear the very gate the catalogue applies to the inherited animation.
            check(Native950NpcCombatAnimations.compatibleWithRender(npc.renderEmote, row.attackSequence),
                    "Creature " + row.npcId + " render " + npc.renderEmote + " cannot take " + row.attackSequence);

            // Where the carrier is a melee weapon this server already resolves for players, the
            // creature's number and the player's number must be the same number.
            Native950MeleeWeapons.Profile player = Native950MeleeWeapons.resolve(row.itemId);
            if (player != null) {
                check(player.attackAnimation == row.attackSequence && player.blockAnimation == row.blockSequence,
                        "A player holding " + row.itemName + " swings " + player.attackAnimation + "/"
                                + player.blockAnimation + " but the creature row says " + row.attackSequence
                                + "/" + row.blockSequence);
                playerCrossChecks++;
            }

            check(Native950NpcDrawnWeapons.attackFor(row.npcId) == row.attackSequence, "Row " + row.npcId
                    + " is not exposed through the lookup");
            check(Native950NpcAttackAnimations.attackFor(row.npcId) == row.attackSequence,
                    "Row " + row.npcId + " is not reached through the round-4 lookup's fallback");
        }
        System.out.println("PASS table: all " + Native950NpcDrawnWeapons.rows().size() + " rows re-derived from"
                + " the running cache by creature model, carrier item, parameter 686, struct 2914/2917 and a"
                + " strict sequence decode; " + playerCrossChecks + " of the carriers are melee weapons this"
                + " server already resolves for players, and every one gives the player the same two"
                + " sequences the creature now plays.");
    }

    // --------------------------------------------------------------------- the user's own creatures

    static void userNamedCreaturesAreCovered() {
        for (int guard : VARROCK_GUARDS) {
            Native950NpcDrawnWeapons.Row row = Native950NpcDrawnWeapons.row(guard);
            check(row != null, "Varrock guard " + guard + " has no row");
            check(row.struct == 14922 && row.attackSequence == 37378 && row.blockSequence == 18292,
                    "Varrock guard " + guard + " must swing the Bronze sword family 14922 (37378/18292)");
            check(row.itemId == 1277 && "Bronze sword".equals(row.itemName),
                    "Varrock guard " + guard + " must take its weapon from the Bronze sword");
        }
        for (int wizard : ELEMENTAL_WIZARDS) {
            Native950NpcDrawnWeapons.Row row = Native950NpcDrawnWeapons.row(wizard);
            check(row != null, "Elemental wizard " + wizard + " has no row");
            check(row.struct == 14937 && row.attackSequence == 18321,
                    "Elemental wizard " + wizard + " must cast with the staff family 14937 (18321)");
            check(row.itemId == 1389 && "Magic staff".equals(row.itemName),
                    "Elemental wizard " + wizard + " must take its weapon from the Magic staff");
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(wizard);
            check(profile != null, "Elemental wizard " + wizard + " is refused a profile");
            check(profile.attackStyle == Native950CombatStyles.MAGIC && profile.attackRange == 7,
                    "Elemental wizard " + wizard + " must be a seven-tile magic attacker");
            check(profile.attackAnimation() == 18321, "Elemental wizard " + wizard + " lost its cast sequence");
        }
        // VERIFY (round 5): the drawn staff is NOT the elemental wizards' only cache candidate. The
        // shipped projectiles table already binds 2709-2712 to a named SPELL struct, and a spell
        // struct publishes its own ANIMATION-typed 2914 - the very field this stream reads on a
        // weapon struct. Both candidates are asserted here so the competing route cannot be
        // forgotten or silently drift: Weaken 14745 = 18254 (one-handed, frame archive 11484) and
        // Fire Strike 14746 = 37281. The staff's 18321 was chosen because the spell route offers
        // two numbers and no rule to choose, and because 18321 shares frame archive 11509 with
        // 18306, the same Weaken cast's two-handed variant. That is reasoning, not proof; if a live
        // client shows the wizards bashing rather than casting, 18254/18306 is where to look next.
        check(spellStructAnimation(14745) == 18254 && spellStructAnimation(14746) == 37281,
                "The elemental wizards' competing spell-struct candidates moved; the choice of 18321"
                        + " must be re-argued (Weaken 14745 and Fire Strike 14746 parameter 2914)");
        // 9234 is the third Varrock guard id. Until round 6 the catalogue refused it ("unverified legacy
        // NPC identity") and its row was data only. npccombat admits it on the Varrock wiki table's pin
        // and gives it the Guard (Varrock)#Female wiki row, so all three guards now swing this sequence.
        Native950NpcCombatProfile femaleGuard = Native950NpcCombatCatalog.fromRunningCache(9234);
        check(femaleGuard != null && femaleGuard.attackAnimation() == 37378,
                "Varrock guard 9234 must now fight and swing its drawn-weapon sequence: "
                        + Native950NpcCombatCatalog.inspectRunningCache(9234).reason);
        System.out.println("PASS user rows: Varrock guards 5919/5920/9234 all take 37378/18292 from the Bronze"
                + " sword model 74312 they are drawn with (9234 fights since round 6 npccombat), and all four"
                + " elemental wizards 2709-2712 take the staff cast 18321 from the Magic staff model 534 -"
                + " and they are SEVEN-TILE magic attackers, the first distance attackers in this project to"
                + " animate at all.");
    }

    // --------------------------------------------------------------------- Part B

    static void varrockGuardSwingsOnTheWire(Path directory) throws Exception {
        wireFixture("n2guard", VARROCK_GUARD, directory, 24, 0, false);
    }

    // --------------------------------------------------------------------- Part C

    static void elementalWizardCastsOnTheWire(Path directory) throws Exception {
        // Five tiles east of contact: the wizard's reach is seven, so it casts while the player is
        // still walking in, and the animation block has to leave with the player NOT adjacent.
        wireFixture("n2wizard", FIRE_WIZARD, directory, 28, 5, true);
    }

    static void wireFixture(String name, int npcId, Path directory, int ticks, int startOffset,
            boolean requireDistance) throws Exception {
        Native950NpcDrawnWeapons.Row row = Native950NpcDrawnWeapons.row(npcId);
        check(row != null, "The wire fixture creature must be a shipped row");
        try (Fixture f = new Fixture(name, npcId, directory, startOffset)) {
            Player p = f.player; NPC npc = f.npc;
            check(f.profile.attackAnim == -1,
                    "The inherited row for " + npcId + " must still be -1, or this proves nothing");
            check(f.profile.attackAnimation() == row.attackSequence, "The profile lost its published attack");
            byte[] attackBlock = animationBlock(row.attackSequence);
            byte[] blockBlock = animationBlock(row.blockSequence);
            boolean blockShipped = Native950NpcDrawnWeapons.blockFor(npcId) == row.blockSequence;
            // A distance fixture PROVOKES rather than attacks, so the player stands still at the
            // offset and the creature has to open the fight from where it is; the player only walks
            // in afterwards, to get the creature hit and prove the block.
            if (requireDistance) check(f.combat.provoke(p, npc) == null, "The creature refused to be provoked");
            else check(f.combat.attack(p, npc) == null, "The creature was rejected as a target");

            boolean sawAttackWithHit = false, sawBlock = false, sawAttackAtDistance = false, closedIn = false;
            int farthestAnimated = 0;
            for (int tick = 0; tick < ticks && !(sawAttackWithHit && sawBlock); tick++) {
                f.tick();
                boolean damagedThePlayer = false;
                for (Hit hit : p.getNextHits()) if (hit.getSource() == npc) damagedThePlayer = true;
                int queued = npc.getNextAnimation() == null ? -1 : npc.getNextAnimation().getIds()[0];
                int gap = Math.max(Math.abs(p.getX() - npc.getX()), Math.abs(p.getY() - npc.getY()));
                f.publish();
                byte[] info = null;
                for (Frame frame : f.output) if (frame.kind == ServerPacket.NPC_INFO) info = frame.body;
                if (info == null) continue;
                if (queued == row.attackSequence) {
                    check(contains(info, attackBlock),
                            "NPC_INFO did not carry the independently encoded attack block for "
                                    + row.attackSequence);
                    animationFrames++;
                    if (damagedThePlayer) sawAttackWithHit = true;
                    if (gap > 1) { sawAttackAtDistance = true; farthestAnimated = Math.max(farthestAnimated, gap); }
                    if (sawAttackAtDistance && requireDistance && !closedIn) {
                        closedIn = true;
                        check(f.combat.attack(p, npc) == null, "The creature was rejected as a target");
                    }
                } else if (queued == row.blockSequence) {
                    check(blockShipped, "Creature " + npcId + " queued a block sequence the render gate withheld");
                    check(contains(info, blockBlock),
                            "NPC_INFO did not carry the independently encoded block for " + row.blockSequence);
                    animationFrames++;
                    sawBlock = true;
                }
            }
            check(sawAttackWithHit,
                    "Creature " + npcId + " never emitted its attack animation on a tick it damaged the player");
            check(!blockShipped || sawBlock, "Creature " + npcId + " never emitted its block animation when hit");
            check(!requireDistance || sawAttackAtDistance, "Creature " + npcId + " only ever animated from an"
                    + " adjacent tile, so this does not prove a distance attacker animates");
            System.out.println("DECODED " + npcId + " " + row.npcName + ": NPC_INFO carried mask bit 3 with"
                    + " sequence " + row.attackSequence + " on the swing that damaged the player"
                    + (blockShipped ? ", and " + row.blockSequence + " when it was hit" : " (block withheld)")
                    + "; both encoded here from the smart2or4null walk rather than by calling the mask builder."
                    + " Reach " + f.profile.attackRange + " tile(s), style "
                    + (f.profile.attackStyle == Native950CombatStyles.MAGIC ? "MAGIC"
                        : f.profile.attackStyle == Native950CombatStyles.RANGED ? "RANGED" : "MELEE")
                    + (sawAttackAtDistance ? "; it animated from as far as " + farthestAnimated + " tiles away."
                        : "; every animated tick was at contact range."));
        }
    }

    // --------------------------------------------------------------------- Part D

    static void regressionTheFixExistsFor() {
        for (Native950NpcDrawnWeapons.Row row : Native950NpcDrawnWeapons.rows().values()) {
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.inspectRunningCache(row.npcId).profile;
            if (profile == null) { dataOnlyRows++; continue; }
            check(profile.attackAnim == -1, "Row " + row.npcId + " already had an inherited attack animation;"
                    + " the table must not silently disagree with one");
            check(profile.attackAnimation() == row.attackSequence, "Row " + row.npcId + " is not applied");
            liveRows++;
        }
        check(liveRows > 0, "No shipped row reaches a live creature, so nothing was fixed");
        System.out.println("PASS regression: all " + liveRows + " live creatures in this table carried the"
                + " inherited -1 attack animation and swung silently before this change - which is exactly"
                + " what the user reported - and every one of them now reports its published sequence."
                + " " + dataOnlyRows + " further rows are data only, because the catalogue refuses those"
                + " creatures a combat profile for unrelated reasons.");
    }

    // --------------------------------------------------------------------- Part E

    static void renderGateHasTeeth() {
        for (int refused : RENDER_REFUSED) {
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(refused);
            check(npc != null, "Creature " + refused + " is absent");
            check(Native950NpcDrawnWeapons.row(refused) == null && Native950NpcAttackAnimations.row(refused) == null,
                    "Creature " + refused + " must not be shipped: the render gate refuses its only candidate");
            check(!Native950NpcCombatAnimations.compatibleWithRender(npc.renderEmote, 18321),
                    "Creature " + refused + " render " + npc.renderEmote + " now accepts legacy 18321;"
                            + " the refusal must be revisited");
            check(Native950NpcAttackAnimations.attackFor(refused) == -1,
                    "Creature " + refused + " must have no published attack animation");
        }
        for (int withheld : BLOCK_WITHHELD) {
            Native950NpcDrawnWeapons.Row row = Native950NpcDrawnWeapons.row(withheld);
            check(row != null, "Creature " + withheld + " should be shipped with its block withheld");
            check(Native950NpcDrawnWeapons.attackFor(withheld) == row.attackSequence,
                    "Creature " + withheld + " lost its attack sequence as well as its block");
            check(Native950NpcDrawnWeapons.blockFor(withheld) == -1,
                    "Creature " + withheld + " must not play a block sequence its BAS cannot take");
            check(Native950NpcAttackAnimations.blockFor(withheld) == -1,
                    "The round-4 lookup must also withhold the block for " + withheld);
        }
        check(Native950NpcDrawnWeapons.acceptedBlockCount()
                        == Native950NpcDrawnWeapons.rows().size() - BLOCK_WITHHELD.length,
                "Exactly " + BLOCK_WITHHELD.length + " rows should have their block withheld; got "
                        + (Native950NpcDrawnWeapons.rows().size()
                            - Native950NpcDrawnWeapons.acceptedBlockCount()));
        // The gate must not be breaking anything round 4 already shipped.
        int roundFour = 0;
        for (Native950NpcAttackAnimations.Row row : Native950NpcAttackAnimations.rows().values()) {
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(row.npcId);
            check(Native950NpcCombatAnimations.compatibleWithRender(npc.renderEmote, row.attackSequence)
                            && Native950NpcCombatAnimations.compatibleWithRender(npc.renderEmote, row.blockSequence),
                    "Round-4 row " + row.npcId + " fails the render gate; it needs the same treatment");
            roundFour++;
        }
        System.out.println("PASS render gate: " + RENDER_REFUSED.length + " creatures with a clean weapon chain"
                + " are refused outright (Seren mage 22472 and Necromancer 22478: legacy staff 18321 on an"
                + " animaya stand), " + BLOCK_WITHHELD.length + " shipped rows keep their swing and lose only"
                + " their flinch, and all " + roundFour + " round-4 rows pass both sequences, so nothing that"
                + " already worked is disturbed.");
    }

    // --------------------------------------------------------------------- independent encoder

    /**
     * The 950 NPC animation mask block for one sequence in slot 0, transcribed from the parser walk
     * recorded on {@code Native950NpcMasks.MASK_ANIMATION} (bit 3: four inline {@code smart2or4null}
     * ids then a plain delay byte) rather than produced by calling the mask builder.
     */
    static byte[] animationBlock(int sequence) {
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

    /**
     * A named SPELL struct's own ANIMATION-typed parameter 2914 - the caster's sequence, the same
     * field a WEAPON struct uses for its wielder's swing. Used only to assert the competing
     * candidate for the elemental wizards, never to ship a row.
     */
    static int spellStructAnimation(int struct) {
        RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
        if (map == null || map.getValues() == null) return -1;
        Object value = map.getValues().get(Long.valueOf(Native950NpcDrawnWeapons.PARAM_ATTACK_SEQUENCE));
        return value instanceof Integer ? ((Integer) value).intValue() : -1;
    }

    static boolean has(int[] values, int wanted) {
        if (values == null) return false;
        for (int value : values) if (value == wanted) return true;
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

        Fixture(String name, int npcId, Path directory, int startOffset) throws Exception {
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
            // startOffset > 0 stands the player that many tiles further east, so a creature with a
            // reach of seven starts casting before the player has walked into contact. Round 4
            // could not answer "ranged npcs have no animation" because every row it shipped was a
            // melee-reach creature; this one is not, so the distance is part of the proof.
            WorldTile adjacent = tiles.get(0);
            contact = startOffset == 0 ? adjacent
                    : new WorldTile(adjacent.getX() + startOffset, adjacent.getY(), adjacent.getPlane());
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

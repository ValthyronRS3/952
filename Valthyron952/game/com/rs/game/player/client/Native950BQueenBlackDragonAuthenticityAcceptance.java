package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH zamorak: the wiki-authenticity checks added on branch b/zamorak for the Queen Black Dragon. Real session, encrypted
 * inputs, production ticks; texts are decoded from the frames the client received. Uses only APIs that also exist on master
 * (negative control: run against master's classes it fails by name).
 *
 * <p>Wiki: Transcript:Summoning portal (Investigate, Summoning refusal, rewards-chamber "Pass through"); Queen Black
 * Dragon/Strategies rev 37107887 (chat colours, extreme breath centre); Transcript:Tortured soul (Queen Black Dragon) (six
 * lines); Transcript:Royal crossbow (unforged) (Brandish); Awoken (track 1082).
 */
public final class Native950BQueenBlackDragonAuthenticityAcceptance {
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static void check(boolean v, String why) { if (!v) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void healed(Player p, int n) { for (int i = 0; i < n; i++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); } }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        System.out.println("== " + name);
        try { body.run(); } catch (Throwable t) { t.printStackTrace(System.out); failed.add(name + ": " + t); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-qbd-auth-"));
            world.execute(() -> { run(world, store); return null; }).get(900, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BQueenBlackDragonAuthenticityAcceptance: " + failed.size() + " scenario(s): " + failed); System.exit(1); }
            System.out.println("PASS Native950BQueenBlackDragonAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static boolean shown(Native950BossSeamAcceptance.Client a, int from, String text) { return Native950BZamorakAuthenticityAcceptance.shown(a, from, text); }
    static boolean npcSaid(Native950BossSeamAcceptance.Client a, int from, String text) {
        for (byte[] b : Native950BZamorakAuthenticityAcceptance.bodies(a, from, ServerPacket.NPC_INFO)) if (Native950BZamorakAuthenticityAcceptance.contains(b, text)) return true;
        return false;
    }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        final Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "qbdauth-a", 1, new int[]{17, 23, 29, 41}, Native950BQueenBlackDragon.OUTSIDE, content, store, bank);
        try {
            final Native950BQueenBlackDragon m = (Native950BQueenBlackDragon) Native950BossRegistry.module("queen-black-dragon");
            check(m != null, "module loaded " + Native950BossRegistry.failures());
            final WorldObject portal = Native950BossSeamAcceptance.objectAt(70812, new WorldTile(1200, 6498, 0));
            check(portal != null, "Summoning portal 70812");
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861, 1)); a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 1000));
            a.player.getAppearence().generateAppearenceData(); a.player.getCombatDefinitions().setAutoRetaliate(false);
            scenario("Summoning refusal (Transcript:Summoning portal)", () -> {
                Native950KingBlackDragonAcceptance.level(a.player, Skills.SUMMONING, 1);
                a.clearSaid();
                a.object(portal, 2, 70812); tick(6);
                Native950KingBlackDragonAcceptance.level(a.player, Skills.SUMMONING, 99);
                check(Native950BossInstances.of(a.player) == null && a.said("<col=87100c>Activating this portal requires a Summoning level of 60 or higher."), "below 60 Summoning: the transcript's refusal in #87100C " + a.messages());
            });
            scenario("Investigate dialogue (Transcript:Summoning portal)", () -> {
                a.move(Native950BQueenBlackDragon.OUTSIDE);
                int mark = a.frames.size();
                a.object(portal, 1, 70812); tick(5);
                check(shown(a, mark, "You will be sent to the heart of this cave complex - alone. There is no way out other than victory, teleportation, or death."),
                    "Investigate shows the transcript's description box");
                check(!Native950BossInstanceWindow.isOpen(a.player), "the instance window waits for the dialogue");
                mark = a.frames.size();
                Native950BQueenBlackDragonAcceptance.cont(a); tick(2);
                check(shown(a, mark, "Select an Option") && shown(a, mark, "Proceed.") && shown(a, mark, "Step away from the portal."), "\"Select an Option\": \"Proceed.\" / \"Step away from the portal.\"");
                Native950BAraxxorAcceptance.reply(a, 13); tick(3);
                check(!Native950BossInstanceWindow.isOpen(a.player) && Native950BossInstances.of(a.player) == null, "\"Step away from the portal.\" ends it");
                a.object(portal, 1, 70812); tick(5);
                Native950BQueenBlackDragonAcceptance.proceed(a);
                Native950BossInstanceWindowAcceptance.awaitWindow(a);
                check(Native950BossInstanceWindow.isOpen(a.player), "\"Proceed.\" opens the instance window (1591)");
            });
            final Native950BQueenBlackDragonEncounter[] fight = new Native950BQueenBlackDragonEncounter[1];
            scenario("music: Awoken in the arena", () -> {
                if (Native950BossInstanceWindow.isOpen(a.player)) Native950BossInstanceWindow.close(a.player);
                a.player.getDialogueManager().finishDialogue();
                a.move(Native950BQueenBlackDragon.OUTSIDE);
                a.object(portal, 2, 70812); healed(a.player, 14);
                Native950BQueenBlackDragonEncounter e = fight[0] = m.encounter(a.player);
                check(e != null, "fixture: quick instanced encounter");
                e.nextAttack = Long.MAX_VALUE;
                healed(a.player, 14);
                Native950RegionMusicCatalog.Track track = new Native950RegionMusicCatalog().lookup(Native950Session.musicRegionId(a.player));
                check(track != null && track.trackId == 1082 && "Awoken".equals(track.name), "the arena plays Awoken (track 1082), not silence (" + (track == null ? "none" : track.name) + ")");
            });
            scenario("chat lines: fire wall colour, the unguarded line", () -> {
                Native950BQueenBlackDragonEncounter e = fight[0];
                a.clearSaid();
                e.firewall(a.player); healed(a.player, 1);
                check(a.said("<col=ff3300>The Queen Black Dragon takes a huge breath."), "fire wall line in #f30 (Strategies) " + a.messages());
                e.walls.clear();
                a.clearSaid();
                e.queen.setHitpoints(1); world.nativeCombat().abilityHit(a.player, e.queen, 100000, false, Hit.HitLook.RANGE_DAMAGE, 1); tick(1);
                check(e.unguarded, "fixture: phase 1 pool depleted");
                check(a.said("The Queen Black Dragon's concentration wavers; the first artefact is now unguarded."), "the 910 encounter's unguarded line (no invented text) " + a.messages());
            });
            scenario("tortured souls: colour and the transcript's six lines", () -> {
                Native950BQueenBlackDragonEncounter e = fight[0];
                if (e.phase == 1 && !e.unguarded) { e.walls.clear(); e.queen.setHitpoints(1); world.nativeCombat().abilityHit(a.player, e.queen, 100000, false, Hit.HitLook.RANGE_DAMAGE, 1); tick(1); }
                if (e.unguarded) { world.nativeCombat().stop(a.player); WorldObject artefact = e.artefacts[0].object(); a.object(artefact, 1, artefact.getId()); healed(a.player, 30); }
                check(e.phase == 2, "fixture: phase 2");
                e.nextAttack = Long.MAX_VALUE;
                a.clearSaid();
                int mark = a.frames.size();
                e.souls(a.player);
                healed(a.player, 4);
                check(npcSaid(a, mark, "The memory of her song...so enticing...even after eternity...has passed..."),
                    "the soul says one of the transcript's six lines (pinned unit .9 -> the sixth), not always \"NO MORE! RELEASE ME, MY QUEEN! I BEG YOU!\"");
                check(a.said("<col=9900cc>The Queen Black Dragon summons one of her captive, tortured souls."), "souls line in #90c (Strategies) " + a.messages());
            });
            scenario("extreme dragon breath: the centre is the artefact column and two either side", () -> {
                Native950BQueenBlackDragonEncounter e = fight[0];
                a.move(e.battle.tile(new WorldTile(1438, 6366, 1)));
                check(!e.centre(a.player), "x 1438 (three columns west of the artefact) is not the centre");
                a.move(e.battle.tile(new WorldTile(1439, 6366, 1)));
                check(e.centre(a.player), "x 1439 (two columns west) is the centre");
                a.move(e.battle.tile(new WorldTile(1444, 6366, 1)));
                check(!e.centre(a.player), "x 1444 (three columns east) is not the centre");
                a.move(e.battle.tile(Native950BQueenBlackDragon.ENTRY));
            });
            scenario("form and extreme-breath colours (Strategies), time stop and platform lines (910), Brandish in the forge window", () -> {
                Native950BQueenBlackDragonEncounter e = fight[0];
                e.nextAttack = Long.MAX_VALUE;
                a.clearSaid();
                e.transform(15506); healed(a.player, 1);
                check(a.said("<col=75a3ba>The Queen Black Dragon takes on the consistency of crystal; she is more resistant to magic, but weaker to physical damage."), "crystal line in #75A3BA " + a.messages());
                a.clearSaid();
                e.transform(15507); healed(a.player, 1);
                check(a.said("<col=69a345>The Queen Black Dragon hardens her carapace; she is more resistant to physical damage, but more vulnerable to magic."), "carapace line in #69A345 " + a.messages());
                e.transform(15454); healed(a.player, 1);
                a.clearSaid();
                e.extreme(a.player); healed(a.player, 8);
                check(a.said("<col=b56d00>The Queen Black Dragon gathers her strength to breathe extremely hot flames."), "extreme breath line in #b56d00 " + a.messages());
                // Brandish inside the instance (Transcript:Royal crossbow (unforged)): outside the breath window only the brandish line
                a.clearInventory(); a.give(24337, 1); int slot = a.player.getInventory().getItems().getThisItemSlot(24337);
                a.clearSaid();
                m.useInventory(a.player, slot, 24337, "Brandish"); healed(a.player, 1);
                check(a.said("You brandish the royal crossbow in front of you.") && a.player.getInventory().containsItem(24337, 1),
                    "inside the instance, away from the flames: \"You brandish the royal crossbow in front of you.\" " + a.messages());
                int was = e.phase;
                e.phase = 4; e.extremeStart = e.fight.now() - 5;   // fixture: phase 4, inside the extreme breath's forge window
                a.move(e.battle.tile(new WorldTile(1441, 6366, 1)));
                a.clearSaid();
                m.useInventory(a.player, slot, 24337, "Brandish"); tick(1);
                e.phase = was; e.extremeStart = -100;
                check(a.said("<col=00ff00>Exposed to the Queen Black Dragon's strong flames, the royal crossbow is now complete!") && a.player.getInventory().containsItem(24338, 1),
                    "in the forge window with 70 Smithing: the transcript's completion line and the royal crossbow " + a.messages());
                a.clearInventory();
                a.move(e.battle.tile(Native950BQueenBlackDragon.ENTRY)); healed(a.player, 2);
                // time stop (the 910 encounter's line; master "Time stops around you.")
                a.clearSaid();
                e.startTimeStop(a.player);
                for (int i = 0; i < 24 && !a.said("has stopped time"); i++) healed(a.player, 1);
                check(a.said("The tortured soul has stopped time for everyone except himself and the Queen Black Dragon."), "time stop line " + a.messages());
                healed(a.player, 20);
                // a raw magical platform (phase 2 unlocks the west ones)
                a.move(e.battle.tile(new WorldTile(1433, 6360, 1)));
                a.clearSaid();
                for (int i = 0; i < 14 && !a.said("raw magical platforms"); i++) healed(a.player, 1);
                check(a.said("You are damaged for standing too long on the raw magical platforms."), "platform line " + a.messages());
                a.move(e.battle.tile(Native950BQueenBlackDragon.ENTRY)); healed(a.player, 2);
            });
            scenario("the end: slumber and stairs lines, the rewards-chamber portal", () -> {
                Native950BQueenBlackDragonEncounter e = fight[0];
                for (NPC n : e.battle.npcs()) if (n != e.queen && !n.isDead()) e.battle.kill(n, true);
                healed(a.player, 2);
                a.clearSaid();
                e.finish(a.player); healed(a.player, 4);
                check(a.said("The enchantment is restored! Queen Black Dragon falls back into her cursed slumber."), "the 910 encounter's slumber line " + a.messages());
                a.clearSaid();
                WorldObject stair = e.stairs.object(); a.object(stair, 1, 70790); healed(a.player, 5);
                check(a.said("You descend the stairs that appeared when you defeated the Queen Black Dragon."), "the 910 encounter's stairs line");
                WorldObject vaultPortal = Native950BossSeamAcceptance.objectAt(70813, e.battle.tile(new WorldTile(1319, 6108, 0)));
                check(vaultPortal != null, "fixture: the rewards-chamber portal");
                int mark = a.frames.size();
                a.move(e.battle.tile(new WorldTile(1317, 6108, 0)));
                a.object(vaultPortal, 1, 70813); healed(a.player, 8);
                check(shown(a, mark, "Teleport to:") && shown(a, mark, "Underground portal.") && shown(a, mark, "Surface."), "Pass through: \"Teleport to:\" \"Underground portal.\" / \"Surface.\" (transcript)");
                a.player.getDialogueManager().finishDialogue();
                Native950BossRewardContainers.claimAvailable(a.player, m.key(), Native950BossLoot.Destination.BANK);
                Native950BossInstances.leave(a.player); healed(a.player, 3);
            });
            scenario("Brandish outside an instance (Transcript:Royal crossbow (unforged))", () -> {
                if (Native950Instances.of(a.player) != null) { Native950BossInstances.leave(a.player); healed(a.player, 3); }
                a.move(Native950BQueenBlackDragon.OUTSIDE);
                a.clearInventory(); a.give(24337, 1); int slot = a.player.getInventory().getItems().getThisItemSlot(24337);
                a.clearSaid();
                m.useInventory(a.player, slot, 24337, "Brandish"); tick(1);
                check(a.said("You must be near a source of flames hot enough to forge the crossbow to perform this action."), "outside an instance: the transcript's line " + a.messages());
                a.clearInventory();
            });
            scenario("hygiene", () -> { check(Native950BossHooks.failures().isEmpty(), "no isolated hook failures " + Native950BossHooks.failures()); a.healthy("end"); });
        } finally { world.releaseForTest(a.session); a.released = true; }
    }
}

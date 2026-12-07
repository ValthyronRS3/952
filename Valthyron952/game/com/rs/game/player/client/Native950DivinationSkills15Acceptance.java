package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.hitbar.HitBar;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.divination.WispInfo;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 divination acceptance: every step is an encrypted client input (NPC option, object option, backpack option, worn
 * option, chat continue / option, Make-X buttons) through the real router and real ticks on the paired 950 cache and 2721 map.
 * RS3 wiki values (fetched 4 Oct 2026): Divination training "Players have a 1/25 chance of spawning a chronicle fragment";
 * Transcript:Chronicle fragment / Transcript:Energy rift lines, confirmations and boxes; Skillchompa (crystal +22.5% crit,
 * +10% XP, one consumed per action); Energy-gathering / Memory-crushing scrimshaw; Fading memory (+20% crit, +25% conversion XP,
 * 200 charges); Memory dowser (7 squares, auto-convert within 2 of a rift, +15 s spring); Divination fragments (90-110 every
 * 5 minutes, x2 at 99, currency pouch); "a blue bar above each wisp ... begin at 50% filled"; Memory shard products (Make-X
 * category 12063); Memory strand pouch balance (varbit 34807); weave sequence 21248 + spot 4249 (INFERRED); area music.
 * On base 58a416f this program does not compile: Native950DivinationSkills15 / Native950DivinationShards do not exist there.
 */
public final class Native950DivinationSkills15Acceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }
    private static final Charset CP1252 = Charset.forName("windows-1252");
    static long now = 1_790_000_000_000L;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "native scheduler failed");
        System.out.println("PASS Divination SKILLS15: " + checks + " checks");
        System.exit(0);
    }

    // ------------------------------------------------------------------ helpers
    static WorldObject rift(String key) {
        Native950Divination.Colony c = Native950Divination.colony(key);
        WorldTile t = new WorldTile(c.riftX, c.riftY, 0); World.getRegion(t.getRegionId(), true);
        WorldObject o = World.getObjectWithType(t, 10);
        check(o != null && o.getId() == c.riftObjectId, "map rift for " + key + " at " + t + ": " + o);
        return o;
    }
    static NPC wisp(int id, WorldTile at) {
        NPC n = NPC.createNative950Diagnostic(id, at); World.addNative950Npc(n); World.updateEntityRegion(n); return n;
    }
    static void reset(Native950QuestTestFixture f) {
        f.input.walking(); f.player.getActionManager().forceStop(); f.player.getDialogueManager().finishDialogue(); f.player.unlock();
        f.clearInventory(); for (int i = 0; i < 19; i++) f.player.getEquipment().getItems().set(i, null);
        f.player.getTemporaryAttributtes().remove("native950.divination.scrimshaw.active");
        f.level(Skills.DIVINATION, 99); f.level(Skills.HUNTER, 99); f.frames.clear();
        Native950DivinationSkills15.rolls = n -> n - 1; // every percentage roll fails unless a test pins it
        Native950Divination.harvestRoll = () -> 0.0; Native950Divination.chronicleRoll = n -> n - 1;
    }
    /** One tick in the fixture's order, returning the player's sequence / spot and the NPC's spot set while the action ran. */
    static int[] tickFx(Native950QuestTestFixture f, NPC npc) {
        f.input.beginTick(); f.player.processEntity();
        Animation a = f.player.getNextAnimation(); Graphics g = f.player.getNextGraphics1(); Graphics n = npc == null ? null : npc.getNextGraphics1();
        int[] r = {a == null ? -2 : a.getIds()[0], g == null ? -2 : g.getId(), n == null ? -2 : n.getId()};
        f.player.processEntityUpdate(); f.input.afterMovement(); WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick();
        f.channel.write(Native950Packets.tickEnd()); f.drain(); f.player.resetMasks(); if (npc != null) npc.resetMasks();
        return r;
    }
    /** The text in any decoded server frame (IF_SETTEXT pages, option menus sent as client-script strings). */
    static boolean anyText(Native950QuestTestFixture f, String part) {
        for (Native950QuestTestFixture.Frame fr : f.frames) if (new String(fr.body, CP1252).contains(part)) return true;
        return false;
    }
    static void harvestStart(Native950QuestTestFixture f, NPC n) { f.approachNpc(n); f.frames.clear(); f.npcClick(n, 1); f.run(1); }
    static Native950DivinationSkills15.SpringBar springBar(NPC n) {
        for (HitBar b : n.getNextHitBars()) if (b instanceof Native950DivinationSkills15.SpringBar) return (Native950DivinationSkills15.SpringBar) b;
        return null;
    }

    static void run() throws Exception {
        Native950DivinationSkills15.verify(); Native950DivinationChronicles.verify();
        Native950DivinationSkills15.clock = () -> now; Native950DivinationChronicles.clock = () -> now;
        Native950Divination.Colony pale = Native950Divination.colony("pale"), flick = Native950Divination.colony("flickering");
        WorldObject paleRift = rift("pale"), flickRift = rift("flickering");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("div-s15", flick.standing())) {
            reset(f); f.sync();
            Native950DivinationMemorial.state(f.player).tutorial = 0;

            // (1) Chronicles: the wiki's 1/25 base and Juna scaling; a spawn on a real harvest; the transcript capture line.
            check(Native950Divination.CHRONICLE_SPAWN_ODDS == 25 && Native950DivinationHall.chronicleOdds(f.player, 25) == 25, "chronicle odds 1/25");
            NPC w = wisp(WispInfo.FLICKERING.getNpcId(), new WorldTile(flick.standX + 2, flick.standY + 2, 0));
            Native950Divination.chronicleRoll = n -> { check(n == 25, "chronicle roll bound 25: " + n); return 0; };
            harvestStart(f, w); f.run(2);
            check(f.said("A chronicle escapes from the spring!") && Native950Divination.activeChronicles() >= 1, "1/25 roll spawns a chronicle on a real harvest");
            Native950Divination.chronicleRoll = n -> n - 1;
            NPC chron = null; for (NPC n : World.getNPCs()) if (n != null && n.getId() == 18204 && !n.hasFinished()) chron = n;
            check(chron != null, "chronicle NPC 18204 beside the player");
            f.player.getActionManager().forceStop(); f.approachNpc(chron); f.frames.clear(); f.npcClick(chron, 1); f.run(2);
            check(f.said("You capture the chronicle fragment and place it in your inventory.") && f.amount(51489) == 1, "transcript capture line, enhanced within 6 s");
            // 30-cap: the 30th capture shows the three boxes; a capture at 30 shows the item box.
            reset(f); Native950DivinationMemorial.state(f.player).tutorial = 0; f.give(29293, 29);
            NPC c2 = Native950Divination.spawnChronicle(f.player, false); check(c2 != null, "a chronicle can spawn at 29");
            f.approachNpc(c2); f.frames.clear(); f.npcClick(c2, 1); f.run(2);
            check(f.said("You have 30 chronicle fragments.") && f.dialogue() == 1186, "30-cap line and message box: " + f.dialogue());
            f.player.getDialogueManager().finishDialogue();
            f.clearInventory(); f.give(29293, 29); NPC c3 = Native950Divination.spawnChronicle(f.player, false); check(c3 != null, "spawn at 29 again");
            f.give(29293, 1); f.approachNpc(c3); f.frames.clear(); f.npcClick(c3, 1); f.run(2);
            check(f.dialogue() == 1189 && anyText(f, "You have already collected thirty chronicle fragments") && !c3.hasFinished(), "capture at 30 refused with the item box");
            f.player.getDialogueManager().finishDialogue(); World.removeNative950Npc(c3);
            // An uncaught chronicle leaves after 60 s (APPROX, the 910 lifetime; before it stayed forever).
            reset(f); NPC c4 = Native950Divination.spawnChronicle(f.player, false); check(c4 != null && !c4.hasFinished(), "a fresh chronicle");
            now += 59_000L; f.run(1); check(!c4.hasFinished(), "still there at 59 s"); now += 1_000L; f.run(1); check(c4.hasFinished(), "gone at 60 s");

            // (2) Spring time bar: one harvester starts at 50% (60 s of a 120 s bar).
            reset(f); NPC w2 = wisp(WispInfo.PALE.getNpcId(), new WorldTile(pale.standX + 2, pale.standY, 0));
            harvestStart(f, w2);
            Native950DivinationSkills15.SpringBar bar = springBar(w2);
            check(w2.getId() == WispInfo.PALE.getSpringNpcId() && bar != null && bar.getType() == 49 && bar.getPercentage() == 50 * 255 / 100, "spring bar 49 at 50%: " + (bar == null ? null : bar.getPercentage()));
            Native950Hitbars.Result hb = Native950Hitbars.from(w2);
            check(hb.npcBars().size() == 1 && hb.playerBars().isEmpty() && hb.refusals() == 0, "the spring bar is an NPC head bar on the wire");
            f.player.getActionManager().forceStop();

            // (3) Skillchompa: crystal +22.5% crit turns a 50% roll into an enriched memory at flickering; +10% XP; one consumed.
            reset(f); NPC w3 = wisp(WispInfo.FLICKERING.getNpcId(), new WorldTile(flick.standX + 2, flick.standY + 2, 0));
            Native950Divination.harvestRoll = () -> 0.5;
            harvestStart(f, w3); double xp = f.xp(Skills.DIVINATION); f.run(3);
            check(f.amount(WispInfo.FLICKERING.getMemoryId()) >= 1 && f.amount(WispInfo.FLICKERING.getEnrichedMemoryId()) == 0, "control: crit 35% does not enrich a 50% roll");
            f.player.getActionManager().forceStop(); reset(f); Native950Divination.harvestRoll = () -> 0.5;
            f.give(40995, 5); f.run(2); f.itemOption(f.slot(40995), 2); f.run(1);
            check(f.player.getEquipment().getItem(Equipment.SLOT_WEAPON) != null && f.player.getEquipment().getItem(Equipment.SLOT_WEAPON).getId() == 40995, "crystal skillchompa wielded");
            NPC w4 = wisp(WispInfo.FLICKERING.getNpcId(), new WorldTile(flick.standX + 2, flick.standY + 2, 0));
            f.approachNpc(w4); f.frames.clear(); xp = f.xp(Skills.DIVINATION); f.npcClick(w4, 1);
            int[] fx = null; for (int i = 0; i < 6 && f.amount(WispInfo.FLICKERING.getEnrichedMemoryId()) == 0; i++) fx = tickFx(f, w4);
            check(f.amount(WispInfo.FLICKERING.getEnrichedMemoryId()) == 1, "crystal skillchompa +22.5% crit: enriched memory");
            check(near(f.xp(Skills.DIVINATION) - xp, 2.3 * 2 * 1.1), "skillchompa +10% XP on a successful action: " + (f.xp(Skills.DIVINATION) - xp));
            check(f.player.getEquipment().getItem(Equipment.SLOT_WEAPON).getAmount() == 4, "one skillchompa consumed");
            check(fx[0] == Native950DivinationSkills15.CHOMPA_SEQ && fx[1] == 4236 && fx[2] == Native950DivinationSkills15.CHOMPA_SPOT, "chompa seq 23793 + enriched spot 4236 + spring spot 3037: " + fx[0] + "/" + fx[1] + "/" + fx[2]);
            f.player.getActionManager().forceStop();

            // (4) Fading memory: Activate (200 charges), Equip, +20% crit (50% roll enriched), a charge per memory; +25% conversion XP.
            reset(f); Native950Divination.harvestRoll = () -> 0.5; f.give(Native950DivinationSkills15.FADING, 2); f.run(2);
            f.itemOption(f.slot(Native950DivinationSkills15.FADING), 1); f.run(1); f.run(1);
            check(f.amount(Native950DivinationSkills15.FADING_ACTIVE) == 1 && Native950DivinationSkills15.fadingCharges(f.player.getInventory().getItem(f.slot(Native950DivinationSkills15.FADING_ACTIVE))) == 200, "Activate: Fading memory (a) with 200 charges");
            f.itemOption(f.slot(Native950DivinationSkills15.FADING), 1); f.run(2);
            check(f.said("You already have an active fading memory.") && f.amount(Native950DivinationSkills15.FADING) == 1, "a second activation is refused");
            f.itemOption(f.slot(Native950DivinationSkills15.FADING_ACTIVE), 2); f.run(2);
            check(f.player.getEquipment().getItem(Equipment.SLOT_POCKET) != null && f.player.getEquipment().getItem(Equipment.SLOT_POCKET).getId() == Native950DivinationSkills15.FADING_ACTIVE, "fading memory equipped in the pocket");
            NPC w5 = wisp(WispInfo.FLICKERING.getNpcId(), new WorldTile(flick.standX + 2, flick.standY + 2, 0));
            harvestStart(f, w5); f.run(3);
            check(f.amount(WispInfo.FLICKERING.getEnrichedMemoryId()) >= 1, "fading memory +20% crit enriches a 50% roll");
            check(Native950DivinationSkills15.fadingCharges(f.player.getEquipment().getItem(Equipment.SLOT_POCKET)) == 200 - f.amount(WispInfo.FLICKERING.getEnrichedMemoryId()), "one charge per memory gathered");
            f.player.getActionManager().forceStop(); f.clearInventory(); f.give(WispInfo.FLICKERING.getMemoryId(), 1);
            int charges = Native950DivinationSkills15.fadingCharges(f.player.getEquipment().getItem(Equipment.SLOT_POCKET));
            f.approach(flickRift); f.frames.clear(); xp = f.xp(Skills.DIVINATION); f.objectClick(flickRift, 1, flickRift.getId()); f.run(3);
            check(f.amount(WispInfo.FLICKERING.getMemoryId()) == 0 && near(f.xp(Skills.DIVINATION) - xp, 4.6 * 1.25), "fading memory +25% conversion XP: " + (f.xp(Skills.DIVINATION) - xp));
            check(Native950DivinationSkills15.fadingCharges(f.player.getEquipment().getItem(Equipment.SLOT_POCKET)) == charges - 1, "conversion uses one charge");
            check(f.said("You convert the memory into experience."), "per-memory conversion line");
            // At the Elder Halls rift the fading memory's escaping chronicle is an elder chronicle, never enhanced (rolls pinned to 0).
            // The Convert action keeps running while memories remain (Energy rift: "the rift would continue to convert memories"), so
            // it is stopped first: otherwise it converts the elder memory at the flickering rift before the player walks to Freneskae.
            f.player.getActionManager().forceStop(); f.run(1);
            WorldObject elderRift = rift("elder"); f.give(WispInfo.ELDER.getMemoryId(), 1); f.run(2); f.approach(elderRift); f.frames.clear();
            Native950DivinationSkills15.rolls = n -> 0; f.objectClick(elderRift, 1, elderRift.getId()); f.run(3); Native950DivinationSkills15.rolls = n -> n - 1;
            NPC ec = null; for (NPC n : World.getNPCs()) if (n != null && n.getId() == Native950DivinationChronicles.ELDER_NPC && !n.hasFinished()) ec = n;
            check(ec != null && f.said("Your fading memory causes an elder chronicle to escape from the rift!"), "fading memory elder chronicle at the Elder rift");
            f.approachNpc(ec); f.npcClick(ec, 1); f.run(2);
            check(f.amount(Native950DivinationChronicles.ELDER) == 1 && f.amount(Native950DivinationChronicles.ENHANCED_ELDER) == 0, "caught at once yet never enhanced");

            // (5) Scrimshaws: energy-gathering doubles the energy; memory-crushing converts the memory at once.
            reset(f); f.give(38828, 1); f.run(2); f.itemOption(f.slot(38828), 2); f.run(1);
            f.button(1462, 31, 2, Equipment.SLOT_POCKET, 38828); f.run(1);
            check(f.player.getEquipment().getItem(Equipment.SLOT_POCKET).getId() == 38830 && Native950DivinationSkills15.scrimshawPercent(f.player, 1) == 15, "energy-gathering scrimshaw activated (worn form 38830, 15%)");
            int left = Native950DivinationSkills15.scrimshawLeft(f.player.getEquipment().getItem(Equipment.SLOT_POCKET)); f.run(5);
            check(Native950DivinationSkills15.scrimshawLeft(f.player.getEquipment().getItem(Equipment.SLOT_POCKET)) == left - 5, "five ticks of activation time used");
            Native950DivinationSkills15.rolls = n -> 0;
            NPC w6 = wisp(WispInfo.PALE.getNpcId(), new WorldTile(pale.standX + 2, pale.standY, 0)); f.approachNpc(w6); f.npcClick(w6, 1);
            for (int i = 0; i < 6 && f.amount(WispInfo.PALE.getEnergyId()) == 0; i++) f.run(1);
            check(f.amount(WispInfo.PALE.getEnergyId()) == 6, "energy doubled (3 -> 6 at level 99): " + f.amount(WispInfo.PALE.getEnergyId()));
            f.player.getActionManager().forceStop();
            reset(f); f.give(38823, 1); f.run(2); f.itemOption(f.slot(38823), 2); f.run(1); f.button(1462, 31, 2, Equipment.SLOT_POCKET, 38823); f.run(1);
            check(Native950DivinationSkills15.scrimshawPercent(f.player, 0) == 15, "memory-crushing scrimshaw activated");
            Native950DivinationSkills15.rolls = n -> 0;
            NPC w7 = wisp(WispInfo.PALE.getNpcId(), new WorldTile(pale.standX + 2, pale.standY, 0)); f.approachNpc(w7); f.frames.clear(); xp = f.xp(Skills.DIVINATION); f.npcClick(w7, 1);
            for (int i = 0; i < 6 && f.amount(WispInfo.PALE.getEnergyId()) == 0; i++) f.run(1);
            check(f.amount(WispInfo.PALE.getMemoryId()) == 0 && f.said("Your scrimshaw allows you to crush the memory.") && near(f.xp(Skills.DIVINATION) - xp, 1.3 + 4.0), "memory crushed: harvest 1.3 + conversion 4: " + (f.xp(Skills.DIVINATION) - xp));
            f.player.getActionManager().forceStop();
            f.button(1462, 31, 2, Equipment.SLOT_POCKET, 38825); f.run(1);
            check(f.said("You deactivate your memory-crushing scrimshaw.") && Native950DivinationSkills15.scrimshawPercent(f.player, 0) == 0, "deactivate");

            // (6) Memory dowser: harvest from 4 squares beside the rift, the memory is converted at the rift, +15 s on the spring.
            reset(f); f.give(Native950DivinationSkills15.DOWSER, 1); f.run(2); f.itemOption(f.slot(Native950DivinationSkills15.DOWSER), 2); f.run(1);
            check(Native950DivinationSkills15.dowser(f.player), "memory dowser wielded in the off-hand");
            f.move(pale.standX, pale.standY, 0);
            WorldTile far = null; for (int dx = 3; dx <= 5 && far == null; dx++) for (int dy = -2; dy <= 2 && far == null; dy++) if (World.isFloorFree(0, pale.standX + dx, pale.standY + dy, 1)) far = new WorldTile(pale.standX + dx, pale.standY + dy, 0);
            check(far != null, "a free tile 3-5 squares from the pale rift");
            NPC w8 = wisp(WispInfo.PALE.getNpcId(), far); f.sync(); f.frames.clear(); xp = f.xp(Skills.DIVINATION);
            f.npcClick(w8, 1); for (int i = 0; i < 6 && !f.said("You convert the memory"); i++) f.run(1);
            check(f.player.getX() == pale.standX && f.player.getY() == pale.standY, "no walk: the dowser reaches 7 squares");
            check(w8.getId() == WispInfo.PALE.getSpringNpcId() && Native950Divination.springRemaining(w8) > 70_000, "spring with the dowser's +15 s: " + Native950Divination.springRemaining(w8));
            check(f.amount(WispInfo.PALE.getMemoryId()) == 0 && f.said("You convert the memory into experience.") && near(f.xp(Skills.DIVINATION) - xp, 1.3 + 4.0), "auto-converted at the rift: " + (f.xp(Skills.DIVINATION) - xp));
            f.player.getActionManager().forceStop();

            // (7) Rift transcript: no memories, no chronicles, Empower confirmation, Check power box, Progress.
            reset(f); f.approach(flickRift); f.frames.clear(); f.objectClick(flickRift, 1, flickRift.getId()); f.run(2);
            check(f.said(Native950DivinationSkills15.NO_MEMORIES), "Convert without memories: transcript line");
            f.frames.clear(); f.objectClick(flickRift, 3, flickRift.getId()); f.run(2);
            check(f.said(Native950DivinationSkills15.NO_CHRONICLES), "Empower without chronicles: transcript line");
            f.give(29293, 3); f.frames.clear(); f.objectClick(flickRift, 3, flickRift.getId()); f.run(2);
            check(f.dialogue() == 1188 && anyText(f, "Empower the crater with chronicles?") && f.amount(29293) == 3, "Empower asks first");
            f.choose(1); f.run(2);
            check(f.amount(29293) == 0 && Native950Divination.riftPowerPercent(flickRift) == 10, "Yes: three chronicles = 10%");
            f.frames.clear(); f.objectClick(flickRift, 4, flickRift.getId()); f.run(2);
            check(f.dialogue() == 1186 && anyText(f, "Progress to Memory Power: 10%"), "Check power box");
            f.player.getDialogueManager().finishDialogue();
            f.give(29293, 1); f.objectClick(flickRift, 3, flickRift.getId()); f.run(2); f.choose(3); f.run(2);
            check(f.amount(29293) == 0 && (Native950DivinationSkills15.flags(f.player) & Native950DivinationSkills15.SKIP_EMPOWER) != 0, "Yes, and don't ask again");
            f.give(29293, 1); f.objectClick(flickRift, 3, flickRift.getId()); f.run(2);
            check(f.amount(29293) == 0 && f.dialogue() != 1188, "no question after 'don't ask again'");
            Native950DivinationMemorial.state(f.player).tutorial = 8;
            Native950DndGuthixianCache.setCounter(f.player, 0); f.frames.clear(); f.objectClick(flickRift, 5, flickRift.getId()); f.run(2);
            check(f.said("You need to deposit more memories before you're able to enter the rift. Progress: 0 / 800."), "Progress at 99");
            f.level(Skills.DIVINATION, 20); f.player.getDialogueManager().finishDialogue(); f.frames.clear(); f.objectClick(flickRift, 5, flickRift.getId()); f.run(2);
            check(f.dialogue() == 1191, "Progress below 35: the player's own line first: " + f.dialogue());
            f.cont(); f.run(1); check(f.dialogue() == 1186 && anyText(f, "You unlock access to the Guthixian Cache at level 35 Divination."), "then the level-35 box");
            f.player.getDialogueManager().finishDialogue(); f.level(Skills.DIVINATION, 99);
            f.approach(paleRift); f.frames.clear(); f.objectClick(paleRift, 5, paleRift.getId()); f.run(2);
            check(f.said("Nothing interesting happens."), "pale rift Progress");
            // Cache progress lines while converting at a colony rift.
            f.approach(flickRift); Native950DndGuthixianCache.setCounter(f.player, 74); f.give(WispInfo.FLICKERING.getMemoryId(), 1); f.frames.clear();
            f.objectClick(flickRift, 1, flickRift.getId()); f.run(3);
            check(f.said("A sound comes from the Energy Rift. Progress to rift opening: 75/800"), "75-memory progress line");
            Native950DndGuthixianCache.setCounter(f.player, 799); f.give(WispInfo.FLICKERING.getMemoryId(), 1); f.frames.clear();
            f.objectClick(flickRift, 1, flickRift.getId()); f.run(3);
            check(f.said("The nearby Energy Rift suddenly opens."), "800: the rift opens");
            Native950DndGuthixianCache.setCounter(f.player, 0);

            // (8) Backpack Offer-1 confirmation (box, then Select an Option) and the flow box.
            reset(f); f.give(29293, 2); f.run(2); f.frames.clear(); f.itemOption(f.slot(29293), 1); f.run(1);
            check(f.dialogue() == 1186 && anyText(f, "Are you sure you want to offer up the chronicles instead of empowering the crater?") && f.amount(29293) == 2, "Offer-1 confirmation box");
            f.cont(); f.run(1); check(f.dialogue() == 1188, "Select an Option"); f.choose(1); f.run(1);
            check(f.amount(29293) == 1 && anyText(f, "As the chronicle fragments flow from you"), "Offer-1 offered one, flow box");
            f.player.getDialogueManager().finishDialogue();

            // (9) Divination fragments: announced once, then 90-110 x2 (level 99) every 5 minutes into the currency pouch.
            reset(f); Native950FeatureState.put(f.player, Native950DivinationSkills15.TAG, null); f.player.getTemporaryAttributtes().remove("native950.divination.fragments.last");
            long before = Native950CurrencyPouch.balance(f.player, Native950DivinationSkills15.FRAGMENTS_CURRENCY);
            NPC w9 = wisp(WispInfo.PALE.getNpcId(), new WorldTile(pale.standX + 2, pale.standY, 0)); harvestStart(f, w9); f.run(2);
            check(f.said("You will now start to gather divination fragments in your currency pouch"), "fragments announced at 70+");
            now += 5 * 60_000L; int e0 = f.amount(29313); for (int i = 0; i < 6 && f.amount(29313) == e0; i++) f.run(1);
            check(Native950CurrencyPouch.balance(f.player, Native950DivinationSkills15.FRAGMENTS_CURRENCY) - before == 220
                    && f.said("You have earned 220 divination fragments. They have been added to your currency pouch."), "fragments: (90+20) x2 at 99 after 5 minutes");
            f.player.getActionManager().forceStop();

            // (10) Memory shards: Open -> native Make-X category 12063; weave a sign of respite I (8, 1 shard, 2 XP) with 21248/4249.
            reset(f); f.give(39488, 30); f.run(2); f.frames.clear(); f.itemOption(f.slot(39488), 1); f.run(1);
            java.lang.reflect.Field pm = Native950Interactions.class.getDeclaredField("productionMenu"); pm.setAccessible(true);
            Native950ProductionMenu menu = (Native950ProductionMenu) pm.get(f.input);
            check(menu.isNativeOpen() && menu.currentCategoryId() == 12063, "shard products in native category 12063: " + menu.currentCategoryId());
            f.button(1371, 22, 1, 1, 39490); f.button(1371, 20, 1, 0, -1); f.response(1370, 30);
            // SKILLS15 coordinator-triage: since b/skills 6b9cf41 (Native950ProductionAction.start) the first product lands after the
            // recipe's FULL tick count (RS3 Make-X), no longer one tick after Make, so the old "within 4 ticks" loop - pinned to the 1-tick
            // start - was inauthentic. Wiki recipe Bucket, Sign of respite I from 1 Memory shard: "ticks": "4"
            // (temp/skills15/wiki/bucket_recipe_divination_20261004.json); the engine cadence is recipe.delay + 1 fixture ticks
            // (ActionManager counts the delay down, then processes), exactly as Native950ProductionProgressAcceptance pins it, so the weave
            // tick is read from the shard recipe itself: no product before it, then the product, the XP and the weave fx on that tick.
            Native950Production.Recipe respite = null;
            for (Native950Production.Recipe r : Native950DivinationShards.recipes()) if (r.produced()[0].getId() == 29269) respite = r;
            check(respite != null && respite.delay >= 1, "sign of respite I shard recipe from the native category");
            int weaveTicks = respite.delay + 1;
            xp = f.xp(Skills.DIVINATION); int[] weave = {-2, -2, -2};
            for (int i = 1; i < weaveTicks; i++) { weave = tickFx(f, null); check(f.amount(29269) == 0 && f.amount(39488) == 30 && near(f.xp(Skills.DIVINATION) - xp, 0.0), "no product before tick " + weaveTicks + " (tick " + i + ")"); }
            weave = tickFx(f, null);
            check(f.amount(29269) == 1 && f.amount(39488) == 29 && near(f.xp(Skills.DIVINATION) - xp, 2.0), "sign of respite I from one shard, 2 XP");
            check(weave[0] == 21248 && weave[1] == 4249, "weave sequence 21248 + spot 4249: " + weave[0] + "/" + weave[1]);

            // (11) Memory strands: the pouch balance reaches its client varbit 34807 as soon as it changes.
            reset(f); f.give(39486, 50); f.run(2); f.itemOption(f.slot(39486), 3); f.run(1);
            check(Integer.valueOf(Native950DivinationMemorial.state(f.player).pouch).equals(f.varbits.get(34807)) && Native950DivinationMemorial.state(f.player).pouch >= 50, "strand balance on varbit 34807: " + f.varbits.get(34807));

            // (12) Area music resolves by name in the paired catalogue.
            Native950RegionMusicCatalog music = new Native950RegionMusicCatalog();
            check("Hall of Memories".equals(music.lookup(8846).name) && "Invaders Must Die II".equals(music.lookup(23130).name) && "The Elder Halls".equals(music.lookup(16994).name), "Hall of Memories / Guthixian Cache / Elder Halls music");
        }
    }
}

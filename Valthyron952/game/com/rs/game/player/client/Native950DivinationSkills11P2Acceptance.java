package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;

import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.rs.game.player.client.Native950DivinationMemorial.*;

/**
 * SKILLS11P2 Divination acceptance: the Memorial to Guthix end to end on the 2721 cache and map, every player step an
 * encrypted client input (NPC option, object option on the map multilocs, backpack option, chat continue / option) through
 * the real router and real ticks. Asserted numbers are RS3 wiki values (Memorial to Guthix, Engram, Template:Engram benefits
 * and charging, Memory strand, Guthixian butterfly, Divination cape / Template:Skill cape perks, Chronicle fragment):
 * the tutorial (80 strands + Naragi engram, 500 pale energy, plinth, echo, statue, Harmony of Naragun); engram hand-in XP
 * 68,769.1 at 99; engram collect at the wiki map pin with its butterfly; charging costs x1 / x1.4 / x1.8; buff slots 1, then
 * 2/3/4 by prestige and +1 with the Aagi bot; the weekly lock and the 1,000-strand Unlock-Selection; prestige 40,512 XP;
 * strands 17-31 (+4 per prestige, not the fourth; +5 with Seren in the Hall) once a minute at 20%; Orla's 1,000-strand
 * rewards and 1,000 strands = a medium lamp; Ethereal Connection vs the Divination cape (+30 s once, cape first); Abyssal
 * Transit doubles chronicle charge; Harmony of Naragun swaps a chronicle for a butterfly; tag 157 across save/relog.
 * On master f15ca7d none of this exists (the class, Orla, the plinths and the engram routes are absent).
 */
public final class Native950DivinationSkills11P2Acceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-3; }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950DivinationMemorial.verify(); Native950DivinationHall.verify(); Native950DivinationPortents.verify();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "native scheduler failed");
        System.out.println("PASS Divination skills11 pass 2 (Memorial to Guthix): " + checks + " checks");
        System.exit(0);
    }

    static WorldObject object(int id, int x, int y, int plane) {
        WorldTile t = new WorldTile(x, y, plane); World.getRegion(t.getRegionId(), true);
        WorldObject o = World.getObjectWithType(t, 10);
        check(o != null && o.getId() == id, "map object " + id + " at " + t + " (found " + (o == null ? null : o.getId()) + ")");
        return o;
    }
    /** Continues every chat page until an option menu (returns true) or nothing is open. */
    static boolean pages(Native950QuestTestFixture f) {
        for (int i = 0; i < 20; i++) {
            int face = f.dialogue();
            if (face == 1188) return true;
            if (face != 1184 && face != 1191 && face != 1186 && face != 1189) return false;
            f.cont(); f.run(1);
        }
        return false;
    }
    static long now = 1_790_000_000_000L; // a Tuesday in 2026 (UTC)

    static void run() throws Exception {
        Native950DivinationMemorial.resetWorld();
        Native950DivinationMemorial.clock = () -> now;
        World.getRegion(MEMORIAL_REGION, true);
        Native950DivinationMemorial.populate(MEMORIAL_REGION);
        Native950QuestTestFixture f = new Native950QuestTestFixture("mtg-probe", new WorldTile(2287, 3554, 0));
        try {
            f.level(Skills.DIVINATION, 99); f.sync();
            // (1) The site: Orla at her wiki pin, twelve echo plinths at theirs, the fountain multiloc at 2268,3553.
            NPC orla = orla();
            check(orla != null && orla.getId() == ORLA && orla.getX() == 2289 && orla.getY() == 3554, "Orla Fairweather at 2289,3554");
            check(plinths().size() == 12, "twelve echo plinths");
            WorldObject fountain = object(FOUNTAIN, 2268, 3553, 0);
            f.run(1);
            check(Integer.valueOf(0).equals(f.varbits.get(FOUNTAIN_VARBIT)) && Integer.valueOf(0).equals(f.varbits.get(Engram.SHEEP.varbit)),
                    "fountain shows Investigate and engrams are hidden before the tutorial: " + f.varbits.get(FOUNTAIN_VARBIT));

            // (2) Tutorial: Orla gives 80 memory strands and the Naragi engram.
            f.talk(orla); pages(f);
            State s = state(f.player);
            check(s.tutorial == T_CHARGE && s.pouch == 80 && f.amount(Engram.NARAGI.item) == 1, "Orla: 80 strands + Naragi engram, tutorial " + s.tutorial + " pouch " + s.pouch);
            // Check without energy: the wiki cost. Then charge with 500 pale energy.
            f.frames.clear(); f.itemOption(f.slot(Engram.NARAGI.item), 1); f.run(2);
            check(f.said("This engram needs 80 memory strands and 500 pale energy to charge."), "Naragi cost shown");
            f.give(Engram.NARAGI.energy, 500); f.run(1);
            f.itemOption(f.slot(Engram.NARAGI.item), 1); f.run(2);
            check(pages(f), "charge prompt"); f.choose(1); f.run(2);
            check(f.amount(Engram.NARAGI.charged) == 1 && f.amount(Engram.NARAGI.item) == 0 && f.amount(Engram.NARAGI.energy) == 0 && state(f.player).pouch == 0,
                    "Naragi engram charged with 500 pale energy and 80 strands");
            // Hand-in: 68,769.1 XP at 99, Harmony of Naragun unlocked.
            double xp = f.xp(Skills.DIVINATION);
            f.talk(orla); pages(f);
            s = state(f.player);
            check(near(f.xp(Skills.DIVINATION) - xp, 68769.1), "engram hand-in XP at 99: " + (f.xp(Skills.DIVINATION) - xp));
            check(s.tutorial == T_PLINTH && (s.echoes & Engram.NARAGI.bit()) != 0 && (s.unlocked & Engram.NARAGI.bit()) != 0 && f.amount(Engram.NARAGI.charged) == 0,
                    "echo added, buff unlocked");
            // Plinth: add the echo, then check the echo.
            NPC plinth = plinths().get(0);
            f.approachNpc(plinth); f.npcClick(plinth, 1); f.run(2);
            f.button(1821,33,1,-1,-1); f.run(2);
            check(state(f.player).tutorial == T_ECHO && (state(f.player).plinths & 15) == Engram.NARAGI.ordinal() + 1, "echo placed on the plinth");
            NPC displayed=Native950DivinationEchoes.display(f.player,0); f.sync(); f.npcClick(displayed, 1); f.run(2); f.choose(1); f.run(1);
            check(state(f.player).tutorial == T_RETURN_ECHO, "echo checked");
            f.talk(orla); pages(f);
            check(state(f.player).tutorial == T_STATUE, "Orla: investigate the statue");
            f.approach(fountain); f.objectClick(fountain, 1, FOUNTAIN_BEFORE); f.run(2);
            check(state(f.player).tutorial == T_FOUNTAIN && Integer.valueOf(FOUNTAIN_ACTIVE_VALUE).equals(f.varbits.get(FOUNTAIN_VARBIT)), "statue investigated: fountain varbit 5: stage " + state(f.player).tutorial + " varbit " + f.varbits.get(FOUNTAIN_VARBIT) + " at " + f.player + " msgs " + f.messages());
            // Direct: the only unlocked buff, one slot.
            check(buffSlots(f.player) == 1, "one buff slot after the first echo");
            f.objectClick(fountain, 1, FOUNTAIN_ACTIVE); f.run(2);
            f.button(1822,51,1,-1,-1); f.button(1822,43,1,-1,-1); f.button(1822,192,1,-1,-1); f.run(2);
            s = state(f.player);
            check(active(f.player, Engram.NARAGI) && s.tutorial == T_RETURN_BUFF && selectionLocked(s), "Harmony of Naragun active and locked for the week");
            f.talk(orla); pages(f);
            check(state(f.player).tutorial == T_DONE, "tutorial complete");
            f.run(1);
            check(Integer.valueOf(1).equals(f.varbits.get(Engram.SHEEP.varbit)) && Integer.valueOf(0).equals(f.varbits.get(Engram.NARAGI.varbit)),
                    "engrams become collectable (Naragi only after a prestige)");

            // (3) The weekly lock: a locked buff cannot be switched off; Unlock-Selection costs 1,000 strands.
            check(!toggle(f.player, Engram.NARAGI), "locked selection");
            f.run(1); f.frames.clear(); f.approach(fountain); f.objectClick(fountain, 4, FOUNTAIN_ACTIVE); f.run(3);
            check(f.said("You need 1000 more"), "Unlock-Selection needs 1,000 strands: " + f.messages());
            s = state(f.player); s.pouch = 1000; save(f.player, s);
            f.objectClick(fountain, 4, FOUNTAIN_ACTIVE); f.run(2);
            f.choose(1); f.run(1);
            check(!selectionLocked(state(f.player)) && state(f.player).pouch == 0, "1,000 strands unlock the selection");
            check(toggle(f.player, Engram.NARAGI) && !active(f.player, Engram.NARAGI), "unlocked selection can change");
            check(toggle(f.player, Engram.NARAGI) && selectionLocked(state(f.player)), "re-selected and locked again");
            now += 7L * 86_400_000L; // the next weekly reset
            check(!selectionLocked(state(f.player)), "weekly reset frees the selection");
            check(week(1_790_000_000_000L) != week(1_790_000_000_000L + 7L * 86_400_000L), "week index");

            // (4) Harmony of Naragun: a Guthixian butterfly instead of a chronicle, one at a time; catching pays the lowest skill.
            check(harmonyReplacesChronicle(f.player) && butterflies(f.player).size() == 1, "butterfly replaces the chronicle");
            check(!harmonyReplacesChronicle(f.player), "only one butterfly at a time (a chronicle spawns instead)");
            NPC fly = butterflies(f.player).get(0);
            int skill = butterflySkill(f.player); double before = f.xp(skill);
            f.sync(); f.approachNpc(fly); f.npcClick(fly, 1); f.run(2);
            int lvl = f.player.getSkills().getLevelForXp(skill);
            check(fly.hasFinished() && near(f.xp(skill) - before, butterflyXp(lvl) * (skill == Skills.INVENTION ? 0.5 : 1)), "butterfly XP in the lowest skill: " + (f.xp(skill) - before));
            check(butterflyXp(29) == 174 && butterflyXp(30) == 480 && butterflyXp(79) == 1264 && butterflyXp(99) == 2178 && butterflyXp(120) == 2640, "butterfly XP formula");

            // (5) Engrams on the map: Sheep engram at Fred's house (3203,3292), multiloc 106318 -> "Collect" 106319.
            WorldObject sheep = object(Engram.SHEEP.object, 3203, 3292, 0);
            f.approach(sheep); f.objectClick(sheep, 1, 106319); f.run(2);
            check(f.amount(Engram.SHEEP.item) == 1 && (state(f.player).collected & Engram.SHEEP.bit()) != 0 && butterflies(f.player).size() == 1, "Sheep engram collected, butterfly spawned");
            f.frames.clear(); f.objectClick(sheep, 1, 106319); f.run(2);
            check(f.amount(Engram.SHEEP.item) == 1 && f.said("You already have this engram."), "one engram at a time");
            // Destroyed engrams can be reclaimed, without a second butterfly.
            f.player.getInventory().deleteItem(Engram.SHEEP.item, 1); int flies = butterflies(f.player).size();
            f.objectClick(sheep, 1, 106319); f.run(2);
            check(f.amount(Engram.SHEEP.item) == 1 && butterflies(f.player).size() == flies, "reclaimed without another butterfly");
            // Charging costs: 220 strands + 300 lustrous (x1), 308 + 420 (x1.4), 396 + 540 (x1.8).
            check(Engram.SHEEP.strandCost(0) == 220 && Engram.SHEEP.energyCost(0) == 300 && Engram.SHEEP.strandCost(1) == 308 && Engram.SHEEP.energyCost(1) == 420
                    && Engram.SHEEP.strandCost(2) == 396 && Engram.SHEEP.energyCost(2) == 540 && Engram.SHEEP.strandCost(7) == 396, "charging cost by prestige");
            s = state(f.player); s.pouch = 200; save(f.player, s); f.give(STRAND, 20); f.give(Engram.SHEEP.energy, 300); f.run(1);
            f.itemOption(f.slot(Engram.SHEEP.item), 1); f.run(2); check(pages(f), "Sheep charge prompt"); f.choose(1); f.run(2);
            check(f.amount(Engram.SHEEP.charged) == 1 && state(f.player).pouch == 0 && f.amount(STRAND) == 0 && f.amount(Engram.SHEEP.energy) == 0,
                    "charged from the pouch, then backpack strands");
            // Teleport before prestige: the memorial entrance.
            f.itemOption(f.slot(Engram.SHEEP.charged), 3); f.run(3);
            check(f.player.matches(Native950DivinationHall.STRAND_ARRIVAL), "engram teleport to the memorial: " + f.player);
            f.move(2288, 3554, 0); f.talk(orla); pages(f);
            check((state(f.player).unlocked & Engram.SHEEP.bit()) != 0 && !selectionLocked(state(f.player)), "first Sheep echo unlocks Wisp Herder and frees the selection");
            if (f.dialogue() == 1188) { f.choose(3); f.run(1); }

            // (6) Prestige: needs all twelve echoes; 40,512 XP at 99; slots 2, +1 with the Aagi bot.
            f.frames.clear(); f.approach(fountain); f.objectClick(fountain, 3, FOUNTAIN_ACTIVE); f.run(2);
            pages(f); f.choose(1); f.run(1);
            check(f.said("You still need to charge"), "prestige needs every echo");
            s = state(f.player); s.echoes = ALL_ECHOES; s.unlocked = ALL_ECHOES; save(f.player, s);
            xp = f.xp(Skills.DIVINATION);
            f.objectClick(fountain, 3, FOUNTAIN_ACTIVE); f.run(2); pages(f); f.choose(1); f.run(1);
            s = state(f.player);
            check(s.prestige == 1 && s.echoes == 0 && s.plinths == 0 && near(f.xp(Skills.DIVINATION) - xp, 40512) && active(f.player, Engram.NARAGI),
                    "prestige 1: 40,512 XP, echoes cleared, buffs kept: " + (f.xp(Skills.DIVINATION) - xp));
            check(buffSlots(s, false) == 2 && buffSlots(s, true) == 3, "slots at prestige 1");
            s.prestige = 3; check(buffSlots(s, false) == 4 && buffSlots(s, true) == 5, "slots at prestige 3: 4, 5 with Aagi");
            s.prestige = 9; check(buffSlots(s, true) == 5, "never more than five");
            s.prestige = 1; save(f.player, s);
            check(Engram.NARAGI.strandCost(s.prestige) == 112 && Engram.NARAGI.energyCost(s.prestige) == 700, "second charge 140%");
            f.run(1);
            check(Integer.valueOf(1).equals(f.varbits.get(Engram.NARAGI.varbit)), "Naragi engram collectable in Naragun after a prestige");
            // Teleport after prestige: the fountain of energy.
            f.give(STRAND, 1); f.run(2); f.itemOption(f.slot(STRAND), 1); f.run(3);
            check(f.player.matches(FOUNTAIN_ARRIVAL), "strand teleport goes to the fountain after prestige: " + f.player);
            f.player.getInventory().deleteItem(STRAND, 1);

            // (7) Orla's earned completion reward survives prestige; each entitlement pays once.
            f.move(2288, 3554, 0); s = state(f.player); s.pouch = 0; save(f.player, s);
            check(claimRewards(f.player) == 2000 && state(f.player).pouch == 2000, "first completion and level-99 rewards survive prestige: 2,000");
            check(claimRewards(f.player) == 0, "each reward once");
            s = state(f.player); s.echoes = ALL_ECHOES; save(f.player, s);
            check(claimRewards(f.player) == 0 && state(f.player).pouch == 2000, "repeating the full echo set grants no second completion reward");
            s = state(f.player); s.echoes = 0; save(f.player, s);
            xp = f.xp(Skills.DIVINATION); f.npcClick(orla, 3); f.run(2);
            check(near(f.xp(Skills.DIVINATION) - xp, 2 * 17744.2) && state(f.player).pouch == 0,
                    "2,000 strands = two medium lamps: " + (f.xp(Skills.DIVINATION) - xp));
            check(Native950XpLamps.reward(Skills.DIVINATION, 99, 1) == 17744.2, "medium lamp at 99 (wiki: 4,104 strands ~ 72,822 XP)");

            // (8) Strand gathering: once a minute, 20%, 17-31, +4 per prestige (not the fourth), +5 with Seren in the Hall.
            check(strandLow(false) == 17 && strandHigh(0, false) == 31 && strandHigh(1, false) == 35 && strandHigh(3, false) == 43 && strandHigh(4, false) == 43
                    && strandHigh(5, false) == 47 && strandHigh(9, false) == 47 && strandLow(true) == 22 && strandHigh(5, true) == 52, "strand batch limits");
            Native950DivinationMemorial.random = () -> 0.0;
            f.player.getTemporaryAttributtes().remove("native950.divination.memorial.strandRoll");
            check(gatherStrands(f.player) == 0, "the first minute starts the clock");
            now += 30_000; check(gatherStrands(f.player) == 0, "not within the minute");
            now += 30_000; check(gatherStrands(f.player) == 17 && state(f.player).pouch == 17, "a batch of 17 at the minute");
            Native950DivinationMemorial.random = () -> 0.5; now += 60_000;
            check(gatherStrands(f.player) == 0, "80% of minutes find nothing");
            Native950DivinationMemorial.random = () -> 0.19999; now += 60_000;
            check(gatherStrands(f.player) == 17 + 3, "prestige 1: 17-35 range");
            s = state(f.player); s.pouch = POUCH_CAP; save(f.player, s); now += 60_000; f.frames.clear();
            check(gatherStrands(f.player) == 0, "nothing past the cap"); f.run(1);
            check(f.said("your currency pouch is full") && state(f.player).pouch == POUCH_CAP, "10,000 cap message");
            Native950DivinationMemorial.random = () -> 0.9;

            // (9) Ethereal Connection vs the Divination cape: +30 s once per spring, the cape first, never both.
            s = state(f.player); s.active = Engram.WORLD_GATE.bit() | Engram.NARAGI.bit(); s.pouch = 0; save(f.player, s);
            Native950Divination.Spring lease = new Native950Divination.Spring(1, 0);
            Native950Divination.capeExtension(lease, f.player);
            check(lease.expiresAt == 30_000 && "ethereal".equals(lease.extendedBy), "Ethereal Connection +30 s");
            Native950Divination.capeExtension(lease, f.player);
            check(lease.expiresAt == 30_000, "once per spring");
            f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE, new Item(29185, 1));
            lease = new Native950Divination.Spring(1, 0); Native950Divination.capeExtension(lease, f.player);
            check(lease.expiresAt == 30_000 && "cape".equals(lease.extendedBy), "cape takes precedence, no stacking: " + lease.expiresAt + " " + lease.extendedBy);
            f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE, null);
            s = state(f.player); s.active = Engram.NARAGI.bit(); save(f.player, s);
            lease = new Native950Divination.Spring(1, 0); Native950Divination.capeExtension(lease, f.player);
            check(lease.expiresAt == 0, "neither: no extension");

            // (10) Abyssal Transit doubles a chronicle's charge towards the rift.
            f.clearInventory();
            Native950Divination.Colony colony = Native950Divination.colony("gleaming");
            f.move(colony.standX, colony.standY, 0);
            WorldObject rift = colony.rift(); World.getRegion(rift.getRegionId(), true); World.spawnObject(rift);
            Native950Divination.resetRiftPower(rift);
            f.give(Native950Divination.CHRONICLE_FRAGMENT, 3);
            check(Native950Divination.empower(f.player, rift, 1) && Native950Divination.riftPowerPercent(rift) == 3, "one chronicle: 3%");
            s = state(f.player); s.active |= Engram.BALANCE_ELEMENTAL.bit(); save(f.player, s);
            check(Native950Divination.empower(f.player, rift, 1) && Native950Divination.riftPowerPercent(rift) == 10, "Abyssal Transit: the next one counts twice (3 of 30 = 10%)");
            Native950Divination.resetRiftPower(rift);
            // Wisp Herder: a converted memory can draw an additional wisp of the colony's tier (APPROX 1/50).
            Native950Divination.herderRoll = n -> 0;
            check(Native950Divination.herdWisp(f.player, rift) == null, "no extra wisp without Wisp Herder");
            s = state(f.player); s.active |= Engram.SHEEP.bit(); save(f.player, s);
            NPC herded = Native950Divination.herdWisp(f.player, rift);
            check(herded != null && herded.getId() == com.rs.game.player.actions.divination.WispInfo.GLEAMING.getNpcId(), "Wisp Herder: an extra gleaming wisp");
            Native950Divination.herderRoll = n -> 1;
            check(Native950Divination.herdWisp(f.player, rift) == null, "only on the roll");
            World.removeNative950Npc(herded);
            s = state(f.player); s.active &= ~Engram.SHEEP.bit(); save(f.player, s);

            // (11) Save/relog keeps tag 157; a corrupt payload is rejected alone.
            s = state(f.player); s.pouch = 4321; s.plinths = 5L << 8; save(f.player, s);
            f.move(2288, 3554, 0);
            f = f.relog("mtg-probe");
            State back = state(f.player);
            check(back.prestige == 1 && back.pouch == 4321 && back.plinths == 5L << 8 && back.tutorial == T_DONE && (back.unlocked & Engram.SHEEP.bit()) != 0
                    && (back.active & Engram.BALANCE_ELEMENTAL.bit()) != 0 && (back.flags & 3) == 3, "tag 157 survives save/relog");
            check(!validSaved(new byte[]{1, 99}) && !validSaved(new byte[]{9}) && validSaved(back.encode()), "corrupt tag 157 rejected");
            List<Engram> all = java.util.Arrays.asList(Engram.values());
            int strands = 0, energy = 0; for (Engram e : all) { strands += e.strandCost(0); energy += e.energyCost(0); }
            check(strands == 2280 && energy == 4350, "totals for one prestige: 2,280 strands, 4,350 energy");
            strands = 0; for (Engram e : all) strands += e.strandCost(1); check(strands == 3192, "second prestige 3,192 strands");
            strands = 0; for (Engram e : all) strands += e.strandCost(2); check(strands == 4104, "later prestiges 4,104 strands");
            // (11b) Hall of Memories extras: the plinth shows its active form 111377 while it holds a fragment; partial and
            // full memory jars cannot be banked ("jars that have been filled to any extent may not be banked": cache param 59).
            hallExtras(f);
            // (11c) Sign of the porter: "Other" items are banked when picked up off the ground, one charge each.
            porterPickup(f);
            // (11d) The Divination cape: 99,000 coins (cape + hood) from Orla in Draynor; 120,000 for the master cape at 120.
            f.clearInventory(); f.give(995, 250_000); f.run(2);
            check(!buyCape(f.player, true), "master cape needs virtual 120");
            check(buyCape(f.player, false) && f.amount(995) == 151_000 && (f.amount(CAPE) == 1 || f.amount(CAPE_T) == 1) && f.amount(HOOD) == 1, "Divination cape and hood for 99,000");
            f.player.getSkills().setXpWithoutRefresh(Skills.DIVINATION, XP_120);
            check(buyCape(f.player, true) && f.amount(995) == 31_000 && f.amount(MASTER_CAPE) == 1, "master cape for 120,000");
            f.level(Skills.DIVINATION, 99); f.clearInventory();
            // (12) Buffs in other skills: memory shards, Argento's Kindness divine eggs, Fairy Fire divine fire spirits.
            buffs(f);
            // (13) Damage back to the attacker (the Vengeance path): degradation 600 LP; a sign of death 15% of the target's base LP.
            reflects(f);
        } finally { f.close(); Native950DivinationMemorial.resetWorld(); }
    }

    static void hallExtras(Native950QuestTestFixture f) {
        Native950DivinationHall.resetWorld(); Native950DivinationHall.holdRotation = true;
        World.getRegion(Native950DivinationHall.HALL_REGION, true); Native950DivinationHall.populate(Native950DivinationHall.HALL_REGION);
        f.clearInventory(); f.level(Skills.DIVINATION, 99);
        f.move(Native950DivinationHall.HALL_ARRIVAL.getX(), Native950DivinationHall.HALL_ARRIVAL.getY(), 0); f.run(2);
        f.give(Native950DivinationHall.CORE_FRAGMENT_ITEM, 6); f.run(2);
        for (int i = 0; i < 6; i++) {
            int[] t = Native950DivinationHall.PLINTHS[i];
            WorldObject plinth = World.getObjectWithType(new WorldTile(t[0], t[1], 0), 11);
            check(plinth != null && plinth.getId() == Native950DivinationHall.PLINTH, "inactive plinth " + i);
            f.approach(plinth); f.objectClick(plinth, 1, Native950DivinationHall.PLINTH); f.run(2);
            WorldObject now = World.getObjectWithType(new WorldTile(t[0], t[1], 0), 11);
            check(now != null && now.getId() == Native950DivinationHall.PLINTH_ACTIVE, "plinth " + i + " shows its active form: " + (now == null ? null : now.getId()));
        }
        check(Native950DivinationHall.budMemory() != null, "six plinths open the bud");
        Native950DivinationHall.forceBudTicks(1); f.run(2);
        for (int[] t : Native950DivinationHall.PLINTHS) {
            WorldObject back = World.getObjectWithType(new WorldTile(t[0], t[1], 0), 11);
            check(back != null && back.getId() == Native950DivinationHall.PLINTH, "plinth back to inactive at " + t[0] + "," + t[1]);
        }
        check(!Native950Banking.bankable(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(Native950DivinationHall.JAR_PARTIAL))
                && !Native950Banking.bankable(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(Native950DivinationHall.JAR_FULL))
                && Native950Banking.bankable(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(Native950DivinationHall.JAR_EMPTY)), "only empty jars bank");
        Native950DivinationHall.resetWorld(); f.move(2288, 3554, 0); f.clearInventory(); f.run(2);
    }

    static void porterPickup(Native950QuestTestFixture f) {
        com.rs.game.player.Player p = f.player;
        f.clearInventory(); f.move(2288, 3556, 0);
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(29275, 1)); f.run(2);
        check(Native950DivinationPorter.charges(p) == 5, "sign of the porter I active: 5 charges");
        check(Native950DivinationPorter.otherCategory(1739) && !Native950DivinationPorter.otherCategory(1511), "cowhide is an 'Other' item, logs are not");
        int banked = p.getBank().getItem(1739) == null ? 0 : p.getBank().getItem(1739).getAmount();
        com.rs.game.item.floor.FloorItem hide = World.addGroundItem(new Item(1739, 1), new WorldTile(p), p, true, 60, 2, 120, false);
        f.pickup(hide);
        check(f.amount(1739) == 0 && p.getBank().getItem(1739) != null && p.getBank().getItem(1739).getAmount() == banked + 1 && Native950DivinationPorter.charges(p) == 4,
                "picked-up cowhide goes to the bank for one charge");
        com.rs.game.item.floor.FloorItem logs = World.addGroundItem(new Item(1511, 1), new WorldTile(p), p, true, 60, 2, 120, false);
        f.pickup(logs);
        check(f.amount(1511) == 1 && Native950DivinationPorter.charges(p) == 4, "a picked-up log is not an 'Other' item: stays in the backpack");
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET, null); Native950DivinationPorter.save(p, -1, 0);
        f.clearInventory();
    }

    static void buffs(Native950QuestTestFixture f) {
        Native950DivinationBuffs.verify();
        com.rs.game.player.Player p = f.player;
        f.clearInventory(); f.level(Skills.DIVINATION, 99); f.move(2288, 3554, 0); f.run(2);
        State s = state(p); s.active = 0; save(p, s);
        Native950DivinationBuffs.random = () -> 0.01;
        check(!Native950DivinationBuffs.shard(p, Engram.TIME) && f.amount(Native950DivinationBuffs.MEMORY_SHARD) == 0, "no shard without Sempiternal Souvenirs");
        s = state(p); s.active = Engram.TIME.bit() | Engram.GNOME.bit() | Engram.FAIRY.bit(); save(p, s);
        check(Native950DivinationBuffs.shard(p, Engram.TIME) && f.amount(Native950DivinationBuffs.MEMORY_SHARD) == 1, "Sempiternal Souvenirs: a memory shard");
        f.run(1); check(f.said("You find a small fragment of a memory."), "wiki shard message");
        Native950DivinationBuffs.random = () -> 0.5;
        check(!Native950DivinationBuffs.shard(p, Engram.TIME), "5% chance (APPROX)");
        // Argento's Kindness: a divine egg instead of a nest; Search pays energy/products and 430 XP at 99.
        check(Native950DivinationBuffs.divineEgg(p), "divine egg drops");
        check(Native950DivinationBuffs.eggXp(99) == 430, "divine egg 430 XP at 99");
        f.give(Native950DivinationBuffs.DIVINE_EGG, 2); f.run(2);
        double xp = f.xp(Skills.DIVINATION);
        f.itemOption(f.slot(Native950DivinationBuffs.DIVINE_EGG), 1); f.run(2);
        check(f.amount(Native950DivinationBuffs.DIVINE_EGG) == 1 && near(f.xp(Skills.DIVINATION) - xp, 430), "Search one egg: 430 XP");
        check(Native950DivinationBuffs.eggRoll(0)[0] == 31713 && Native950DivinationBuffs.eggRoll(127)[0] == 29287 && Native950DivinationBuffs.eggRoll(1)[0] == 29324,
                "egg table: 1/128 fading memory first, sign of item protection last");
        int weight = 0; for (int[] row : Native950DivinationBuffs.EGG_TABLE) weight += row[3];
        check(weight == 128, "egg table weights sum to 128");
        // Fairy Fire: a bonfire's fire spirit is a divine fire spirit; collecting it arms 1-3 logs at 50% FM XP as Divination XP.
        WorldObject fire = new WorldObject(70755, 10, 0, p.getX() + 2, p.getY(), 0);
        check(Native950DivinationBuffs.fairyFire(p), "Fairy Fire active");
        NPC spirit = Native950FireSpirit.spawn(p, fire);
        check(spirit != null && spirit.getId() == Native950DivinationBuffs.DIVINE_FIRE_SPIRIT, "a divine fire spirit instead of a fire spirit");
        f.sync(); f.approachNpc(spirit); f.npcClick(spirit, 1); f.run(2);
        check(spirit.hasFinished() && Native950DivinationBuffs.divineLogs(p) == 2, "collected: boost for 1-3 logs (" + Native950DivinationBuffs.divineLogs(p) + ")");
        xp = f.xp(Skills.DIVINATION);
        check(near(Native950DivinationBuffs.burned(p, 40), 20) && near(f.xp(Skills.DIVINATION) - xp, 20), "50% of a 40 XP log as Divination XP");
        Native950DivinationBuffs.burned(p, 40);
        check(Native950DivinationBuffs.divineLogs(p) == 0 && Native950DivinationBuffs.burned(p, 40) == 0, "boost used up");
        s = state(p); s.active = 0; save(p, s);
        f.clearInventory();
    }

    static void reflects(Native950QuestTestFixture f) {
        com.rs.game.player.Player p = f.player;
        f.clearInventory(); f.level(Skills.HITPOINTS, 80); f.level(Skills.DIVINATION, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET, null); p.getEquipment().getItems().set(Equipment.SLOT_CAPE, null);
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
            public boolean accurate(long a, long d) { return true; } public int damage(int max) { return max; }
            public double unit() { return 0.5; } public double round() { return 1.0; } public boolean hits(double c) { return true; } });
        combat.attach(p);
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(Native950KingBlackDragon.NPC_ID);
        check(profile != null && profile.hp == 4500, "a creature with a native combat row (King Black Dragon, 45,000 LP)");
        WorldTile at = new WorldTile(p.getX() + 2, p.getY(), 0);
        NPC foe = NPC.createNative950Diagnostic(Native950KingBlackDragon.NPC_ID, at);
        Native950World.getInstance().addAuthoredNpc(foe, profile, 0);
        try {
            combat.register(foe, profile, true);
            // Portent of degradation I at 80 Constitution: heals 1,050 and deals 600 to the attacker.
            f.give(31313, 1); int max = p.getMaxHitpoints(); p.setHitpoints(max / 2 + 10);
            int foeHp = foe.getHitpoints();
            int landed = combat.scriptedNpcHit(foe, p, 20, Native950CombatStyles.MELEE, false, com.rs.game.Hit.HitLook.MELEE_DAMAGE, false);
            check(landed == 20 && f.amount(31313) == 0, "degradation portent consumed on the hit that crosses 50%: landed " + landed + " left " + f.amount(31313) + " hp " + p.getHitpoints() + "/" + max + " con " + p.getSkills().getLevel(Skills.HITPOINTS) + " avail " + combat.available(p, foe));
            check(foeHp - foe.getHitpoints() == 60, "degradation deals 600 LP to the attacker: " + (foeHp - foe.getHitpoints()) * 10);
            // No pending damage on the next hit.
            foeHp = foe.getHitpoints(); p.setHitpoints(max);
            combat.scriptedNpcHit(foe, p, 5, Native950CombatStyles.MELEE, false, com.rs.game.Hit.HitLook.MELEE_DAMAGE, false);
            check(foe.getHitpoints() == foeHp, "no damage back without a portent");
            // Sign of death worn, the player dies to the attacker: revived for 15% and the attacker loses 15% of 45,000 = 6,750.
            Native950DeathLedger.binding(p, true);
            p.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(Native950DivinationPortents.SIGN_OF_DEATH, 1));
            foeHp = foe.getHitpoints(); p.setHitpoints(10);
            combat.scriptedNpcHit(foe, p, 50, Native950CombatStyles.MELEE, false, com.rs.game.Hit.HitLook.MELEE_DAMAGE, false);
            check(!p.isDead() && p.getEquipment().getItems().get(Equipment.SLOT_POCKET) == null, "sign of death revives: hp " + p.getHitpoints());
            check(foeHp - foe.getHitpoints() == 675, "sign of death takes 15% of the target's base LP (6,750): " + (foeHp - foe.getHitpoints()) * 10);
            check(Native950DivinationPortents.deathDamage(450_000, Native950DivinationPortents.SIGN_OF_DEATH_CAP) == 10_000
                    && Native950DivinationPortents.deathDamage(450_000, Native950DivinationPortents.PORTENT_OF_DEATH_CAP) == 30_000
                    && Native950DivinationPortents.deathDamage(45_000, Native950DivinationPortents.PORTENT_OF_DEATH_CAP) == 6_750, "caps 10,000 / 30,000");
        } finally { World.removeNative950Npc(foe); }
    }
}

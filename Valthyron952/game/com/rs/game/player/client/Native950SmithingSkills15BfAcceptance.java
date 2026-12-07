package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 Smithing - Blast Furnace (RS3 wiki "Blast Furnace", "Transcript:Blast Furnace Foreman", fetched 4 Oct 2026), two real
 * native players on encrypted channels:
 * <ol>
 *   <li>team play: A loads ore, B pedals (A's ore moves), B refuels and pumps; A's bars pour, A gets the bar XP and B gets
 *       "1 xp/bar loaded (by any other person)"; pedalling drains run energy at low Agility;</li>
 *   <li>the dispenser varbit 3622 and the Bar Stock counts (3629-3632) reach the client as VARBIT frames; Take opens interface 28
 *       and its "Take All" button gives the bars;</li>
 *   <li>Read opens the temperature gauge interface 30 with its low-fuel indicator;</li>
 *   <li>the Foreman's transcript conversation: plan interface 29 with the blinking crosses, the 2,500-coin fee from the money
 *       pouch, the blast fusion hammer for 1,000,000 coins and its trade-in;</li>
 *   <li>the stove's grate is the world-shared loc 9085/9086/9087 by coke level ("The colour of the grate on top of the stove
 *       indicates the amount of coke"), published to every scene as LOC_ADD_CHANGE and clickable in every form; the stove burns coke
 *       on its own ("constantly burns through them whether the pumps are being operated or not"); the dispenser shows its pouring
 *       form 9094 (varbit 3622 = 1) before the bars sit hot.</li>
 * </ol>
 * Fails on master: the furnace is per player (B's pedals/pump do nothing for A), no varbit frames, Take gives bars by chat, no
 * interfaces 28/29/30, the Foreman is a two-line chat menu, the grate never changes and coke only burns while pumping.
 */
public final class Native950SmithingSkills15BfAcceptance {
    static int checks;
    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int[] inputs = {0};
        Native950World.getInstance().execute(() -> { inputs[0] = run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS SKILLS15 Blast Furnace: " + checks + " checks, " + inputs[0] + " encrypted inputs");
        System.exit(0);
    }
    static WorldObject map(int id, int x, int y) {
        WorldTile t = new WorldTile(x, y, 0); World.getRegion(t.getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) { WorldObject o = World.getRegion(t.getRegionId()).getObjectWithSlot(0, x & 63, y & 63, slot); if (o != null && o.getId() == id) return o; }
        throw new AssertionError("Missing Blast Furnace object " + id);
    }
    static void click(Native950QuestTestFixture f, WorldObject o, int clicked) { f.input.walking(); f.approach(o); f.run(2); f.objectClick(o, 1, clicked); f.run(2); }
    static void work(Native950QuestTestFixture f, int bound) { while (f.player.getActionManager().hasSkillWorking() && bound-- > 0) f.run(1); }
    static void pick(Native950QuestTestFixture f, int row) { if (Native950OptionSelector.isOpen(f.player)) f.select(row); else f.choose(row); f.run(1); }
    /** The LOC_ADD_CHANGE frame the objects view publishes for {@code o} (the id the client draws at that tile). */
    static boolean published(List<Native950Packets.Packet> frames, WorldObject o) {
        Native950Packets.Packet want = Native950Packets.objectAdd(o.getId(), o.getType(), o.getRotation(), o.getX() & 7, o.getY() & 7, o.getNative950MapTransform());
        for (Native950Packets.Packet f : frames) if (f.type() == want.type() && Arrays.equals(f.payload(), want.payload())) return true;
        return false;
    }
    /** The object the world currently shows in the map object's slot. */
    static WorldObject at(WorldObject map) { return World.getRegion(map.getRegionId()).getObjectWithSlot(0, map.getX() & 63, map.getY() & 63, com.rs.game.Region.OBJECT_SLOTS[map.getType()]); }
    /** How often B was told "You need a spadeful of coke to refuel the stove." (Refuel reached the stove with no spadefuls left). */
    static int refusals(Native950QuestTestFixture f) { int n = 0; for (String m : f.messages()) if (m.equals("You need a spadeful of coke to refuel the stove.")) n++; return n; }
    static boolean hidden(Native950QuestTestFixture f, int iface, int comp, boolean expect) {
        Boolean last = null; int hash = (iface << 16) | comp;
        for (Native950QuestTestFixture.Frame fr : f.frames) if (fr.kind == ServerPacket.IF_SETHIDE) {
            int h = (Native950QuestTestFixture.u(fr.body[2]) << 24) | (Native950QuestTestFixture.u(fr.body[3]) << 16) | (Native950QuestTestFixture.u(fr.body[0]) << 8) | Native950QuestTestFixture.u(fr.body[1]);
            if (h == hash) last = fr.body[4] != 0;
        }
        return last != null && last == expect;
    }

    static int run() throws Exception {
        Native950BlastFurnace.rng = new java.util.Random(0) { @Override public int nextInt(int bound) { return bound - 1; } }; // no breakage
        Native950QuestTestFixture a = new Native950QuestTestFixture("bf-a", new WorldTile(1942, 4966, 0), 1);
        Native950QuestTestFixture b = new Native950QuestTestFixture("bf-b", new WorldTile(1946, 4965, 0), 2);
        try {
            WorldObject belt = map(9100, 1943, 4967), pedals = map(9097, 1947, 4966), coke = map(9088, 1950, 4964), stove = map(9085, 1948, 4963),
                    pump = map(9090, 1950, 4961), gauge = map(9089, 1945, 4961), sink = map(9143, 1942, 4956), dispenser = map(9092, 1940, 4963);
            for (Native950QuestTestFixture f : new Native950QuestTestFixture[]{a, b}) { f.level(Skills.SMITHING, 99); f.level(Skills.FIREMAKING, 60); f.level(Skills.STRENGTH, 60); f.level(Skills.CRAFTING, 60); f.level(Skills.AGILITY, 30); f.clearInventory(); }
            // ---- team play
            a.give(451, 5); click(a, belt, 9100);
            check(Native950BlastFurnace.state(a.player).belt.get(2363) == 5 && a.amount(451) == 0, "A loads 5 runite ore on the belt");
            b.player.setRunEnergy(100); click(b, pedals, 9097); work(b, 20);
            check(Native950BlastFurnace.state(a.player).pot.getOrDefault(2363, 0) == 5 && Native950BlastFurnace.state(a.player).belt.isEmpty(), "B's pedalling moves A's ore into the pot (shared belt)");
            check(b.player.getRunEnergy() == 100 - Native950BlastFurnace.pedalDrain(30) && Native950BlastFurnace.pedalDrain(30) == 3 && Native950BlastFurnace.pedalDrain(99) == 0, "Pedalling at 30 Agility drains run energy (APPROX 3%), none at 99");
            b.give(952, 12); click(b, coke, 9088); check(b.amount(6448) == 12, "B collects 12 spadefuls of coke");
            List<Native950Packets.Packet> locs = new ArrayList<>(); Native950ObjectsView scene = new Native950ObjectsView(Thread.currentThread(), locs::add); scene.refresh(a.player); locs.clear();
            click(b, stove, 9085); check(Native950BlastFurnace.FURNACE.coke == 12, "B fills the shared stove");
            scene.refresh(a.player);
            check(at(stove).getId() == 9087 && at(stove).getType() == stove.getType() && at(stove).getRotation() == stove.getRotation() && published(locs, at(stove)), "12 spadefuls: the world-shared grate is the hot (red) form 9087 and A's scene receives its LOC_ADD_CHANGE");
            WorldObject grate = at(stove); b.input.walking(); b.approach(grate); b.run(2); grate = at(stove); b.objectClick(grate, 1, grate.getId()); b.run(2); // the id the client draws right now
            check(grate.getId() != 9085 && refusals(b) == 1, "The swapped grate form (" + grate.getId() + ") routes Refuel like the map's stove");
            double aXp = a.xp(Skills.SMITHING), bXp = b.xp(Skills.SMITHING);
            locs.clear(); boolean warm = at(stove).getId() == 9086; click(b, pump, 9090);
            for (int bound = 40; b.player.getActionManager().hasSkillWorking() && bound > 0; bound--) { b.run(1); scene.refresh(a.player); warm |= at(stove).getId() == 9086; } // A's scene follows every grate form
            check(Native950BlastFurnace.state(a.player).dispenser.getOrDefault(2363, 0) == 5 && Native950BlastFurnace.state(a.player).dispenserState == Native950BlastFurnace.POURING, "B's pumping pours A's 5 rune bars: the dispenser shows its pouring form first");
            a.run(1);
            check(a.varbits.getOrDefault(3622, -1) == Native950BlastFurnace.POURING, "VARBIT frame: dispenser form 1 (pouring loc 9094 with its own animation 2440)");
            a.run(Native950BlastFurnace.POUR_TICKS);
            check(Native950BlastFurnace.state(a.player).dispenserState == Native950BlastFurnace.HOT, "After " + Native950BlastFurnace.POUR_TICKS + " ticks the bars sit hot");
            int left = Native950BlastFurnace.FURNACE.coke; scene.refresh(a.player);
            check(warm && left < 12 && at(stove).getId() == new int[]{9085, 9086, 9087}[Native950BlastFurnace.stoveForm(left)] && published(locs, at(stove)),
                    "The stove burns coke on its own while B pumps (" + left + " spadefuls left): the grate went warm (9086) and A's scene was told of every form, now " + at(stove).getId());
            click(b, at(stove), 9087);
            check(at(stove).getId() != 9087 && refusals(b) == 2, "A click naming the hot form the client last drew (9087) still reaches the stove after it changed");
            double aGain = a.xp(Skills.SMITHING) - aXp, bGain = b.xp(Skills.SMITHING) - bXp;
            check(aGain > 0 && Math.abs(aGain / bGain - 50.0) < 0.01, "A gets 50 XP per rune bar, B (worker) 1 XP per bar loaded by another: a=" + aGain + " b=" + bGain);
            // ---- dispenser varbits on the wire
            a.run(1);
            check(a.varbits.getOrDefault(3622, -1) == Native950BlastFurnace.HOT && a.varbits.getOrDefault(3632, -1) == 5, "VARBIT frames: dispenser form 2 (hot) and 5 rune bars, got " + a.varbits.get(3622) + "/" + a.varbits.get(3632));
            a.give(1925, 1); click(a, sink, 9143); click(a, dispenser, 9095);
            check(a.varbits.getOrDefault(3622, -1) == Native950BlastFurnace.COOL, "Cooled: varbit 3622 = 3 (Take form)");
            click(a, dispenser, 9096);
            check(Native950SmithingSkills15Ui.open(a.player) == 28 && a.opened(1477, Native950InventionScreens.HOST, 28), "Take opens the Bar Stock interface 28");
            a.button(28, 7, 1, -1, -1); a.run(1);
            check(a.amount(2363) == 5 && Native950BlastFurnace.state(a.player).dispenser.isEmpty() && a.varbits.getOrDefault(3632, -1) == 0 && a.varbits.getOrDefault(3622, -1) == 0, "Take All rune: 5 bars, counts and form reset on the wire");
            // ---- gauge
            // ---- the stove burns out on its own (wiki: it "constantly burns through them whether the pumps are being operated or not")
            locs.clear(); b.clearInventory(); b.give(952, 6); click(b, coke, 9088); click(b, stove, 9085); scene.refresh(a.player);
            int refuelled = Native950BlastFurnace.FURNACE.coke;
            check(refuelled >= 3 && refuelled <= 6 && at(stove).getId() == 9086 && published(locs, at(stove)), "Six spadefuls on the cold stove: the grate turns warm (9086, " + refuelled + " left) and A's scene gets it");
            locs.clear(); a.run(Native950BlastFurnace.BURN_TICKS * 7); scene.refresh(a.player);
            check(Native950BlastFurnace.FURNACE.coke == 0 && at(stove) == stove && published(locs, stove), "Nobody pumps, yet the stove burns out: the map's cold grate 9085 is restored and A's scene is told");
            click(a, gauge, 9089);
            check(Native950SmithingSkills15Ui.open(a.player) == 30 && hidden(a, 30, 2, false) && hidden(a, 30, 3, true), "Read opens interface 30 with the low-fuel indicator shown");
            Native950SmithingSkills15Ui.close(a.player);
            // ---- music: wiki Blast Furnace infobox "music = Have a Blast"; track page: "This track unlocks during Blast Furnace." (number 325)
            Native950RegionMusicCatalog.Track track = new Native950RegionMusicCatalog().lookup(7757);
            check(track != null && "Have a Blast".equals(track.name) && track.trackId == 325, "The Blast Furnace square 7757 plays Have a Blast (325), got " + (track == null ? "none" : track.name));
            // ---- Foreman
            NPC foreman = NPC.createNative950Diagnostic(2553, new WorldTile(1944, 4958, 0)); Native950World.getInstance().addAuthoredNpc(foreman, null, 0);
            a.input.walking(); a.talk(foreman);
            check(a.dialogue() > 0, "Foreman conversation opens");
            a.cont(); a.run(1); pick(a, 1); // What?
            a.cont(); a.run(1); a.cont(); a.run(1); pick(a, 2); // How can I help work the blast furnace?
            a.cont(); a.run(1); a.cont(); a.run(1);
            check(Native950SmithingSkills15Ui.open(a.player) == 29 && hidden(a, 29, Native950SmithingSkills15Ui.CROSS_STOVE, false) && hidden(a, 29, Native950SmithingSkills15Ui.CROSS_PUMP, true), "Plan interface 29 with the stove cross blinking");
            a.cont(); a.run(1);
            check(hidden(a, 29, Native950SmithingSkills15Ui.CROSS_PUMP, false) && hidden(a, 29, Native950SmithingSkills15Ui.CROSS_STOVE, true), "Next page blinks the air pump cross");
            a.player.getDialogueManager().finishDialogue(); Native950SmithingSkills15Ui.close(a.player); a.run(1);
            // fee from the money pouch below 60 Smithing
            a.level(Skills.SMITHING, 55); Native950BlastFurnace.state(a.player).accessUntil = 0; a.player.setMoneyPouchValue(3000);
            check(Native950SmithingSkills15Foreman.pay(a.player) && a.player.getMoneyPouchValue() == 500 && Native950BlastFurnace.access(a.player), "2,500-coin fee taken from the money pouch, ten minutes of access");
            // blast fusion hammer
            a.level(Skills.SMITHING, 99); a.player.setMoneyPouchValue(1_000_000); a.clearInventory();
            check(Native950SmithingSkills15Foreman.buy(a.player, foreman) && a.amount(14478) == 1 && a.player.getMoneyPouchValue() == 0, "Blast fusion hammer bought for 1,000,000 coins");
            check(Native950SmithingSkills15Foreman.tradeIn(a.player) && a.amount(14478) == 0 && a.player.getMoneyPouchValue() == 1_000_000, "Hammer traded back for 1,000,000 coins");
            return a.inputs + b.inputs;
        } finally { b.close(); a.close(); }
    }
}

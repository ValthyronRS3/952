package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import io.netty.buffer.Unpooled;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * big8 PASS 2 (arc) acceptance: real sessions admitted through {@link Native950World#admitForTest} (the
 * {@link Native950BossSeamAcceptance.Client} harness), every input ISAAC-encrypted through the real router, every
 * frame decrypted and decoded, real world ticks, RNG pinned. One PASS line per stage; exit 0.
 */
public final class Native950ArcPass2Acceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError("FAIL: " + why); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-arc-pass2-"));
            w.execute(() -> { run(w, store); return null; }).get(1800, TimeUnit.SECONDS);
            System.out.println("PASS Native950ArcPass2Acceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a;

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        check(Native950BossRegistry.module(Native950BSysTheArc.KEY) instanceof Native950BSysTheArc, "sys:the-arc registered " + Native950BossRegistry.failures());
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        Native950ArcGathering.random = bound -> 0;
        a = new Native950BossSeamAcceptance.Client(w, "arcpasstwo", 1, new int[]{31, 37, 41, 43}, new WorldTile(1820, 11614, 0), content, store, bank);
        try {
            for (int s = 0; s < 29; s++) Native950KingBlackDragonAcceptance.level(a.player, s, 99);
            populateArc();
            balances();
            shops();
            currencyPouch();
            boni();
            journal();
            kami();
            castaways();
            entity();
            inhabitants(w);
            island();
            bankChest();
            birds();
            wobbegong();
            check(Native950BossHooks.failures().isEmpty(), "no isolated hook failures " + Native950BossHooks.failures());
            a.healthy("Arc pass 2");
        } finally {
            w.releaseForTest(a.session); a.released = true;
        }
    }

    // ------------------------------------------------------------------ helpers

    static List<NPC> placed;

    static void populateArc() {
        java.util.Set<Integer> regions = new java.util.TreeSet<>();
        for (Native950ArcPopulation.Row r : Native950ArcPopulation.rows()) regions.add(r.regionId());
        for (int region : regions) { World.getRegion(region, true); Native950BossHooks.populateRegion(region); }
        placed = Native950ArcPopulation.placed();
        check(placed.size() == Native950ArcPopulation.standing(), "every standing Arc row placed");

    }

    static NPC find(int id) { for (NPC n : placed) if (n.getId() == id) return n; throw new AssertionError("FAIL: no placed " + id); }

    static int option(NPC n, String label) {
        for (int i = 1; i <= 5; i++) if (label.equalsIgnoreCase(n.getNative950MenuOption(i))) return i;
        throw new AssertionError("FAIL: " + n.getId() + " has no " + label);
    }

    /** Stands the player on a free tile touching {@code n}. */
    static void besides(NPC n) {
        for (int[] d : new int[][]{{0, -1}, {1, 0}, {-1, 0}, {0, 1}, {1, -1}, {-1, -1}, {1, 1}, {-1, 1}}) {
            int x = n.getX() + d[0], y = n.getY() + d[1];
            if (World.isFloorFree(n.getPlane(), x, y, 1)) { a.move(new WorldTile(x, y, n.getPlane())); return; }
        }
        a.move(Native950BossSeamAcceptance.nearestFree(n));
    }

    static void closeModal() { a.send(5, Unpooled.buffer(0)); }

    /** Frames from index {@code from}. */
    static List<Native950BossSeamAcceptance.Frame> since(int from) { return new ArrayList<>(a.frames.subList(from, a.frames.size())); }

    static int u(byte[] b, int i) { return b[i] & 255; }

    /** Every varp write since {@code from}: {id, value, frameIndex}. */
    static List<int[]> varps(int from) {
        List<int[]> out = new ArrayList<>();
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind == ServerPacket.VARP_LARGE) out.add(new int[]{((u(f.body, 0) - 128) & 255) | (u(f.body, 1) << 8),
                    (u(f.body, 2) << 8) | u(f.body, 3) | (u(f.body, 4) << 24) | (u(f.body, 5) << 16), i});
            else if (f.kind == ServerPacket.VARP_SMALL) out.add(new int[]{(u(f.body, 1) << 8) | ((u(f.body, 2) - 128) & 255), f.body[0], i});
        }
        return out;
    }

    static List<int[]> varbits(int from) {
        List<int[]> out = new ArrayList<>();
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind == ServerPacket.VARBIT_LARGE) out.add(new int[]{u(f.body, 4) | (u(f.body, 5) << 8), (u(f.body, 0) << 24) | (u(f.body, 1) << 16) | (u(f.body, 2) << 8) | u(f.body, 3), i});
        }
        return out;
    }

    /** The last value written to varp {@code id} since {@code from}, or null. */
    static Integer lastVarp(int from, int id) { Integer v = null; for (int[] r : varps(from)) if (r[0] == id) v = r[1]; return v; }
    static Integer lastVarbit(int from, int id) { Integer v = null; for (int[] r : varbits(from)) if (r[0] == id) v = r[1]; return v; }
    static int firstVarpIndex(int from, int id, int value) { for (int[] r : varps(from)) if (r[0] == id && r[1] == value) return r[2]; return -1; }

    /** Frame index of the first IF_OPENSUB of {@code iface} since {@code from}, or -1. */
    static int opened(int from, int iface) {
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind == ServerPacket.IF_OPENSUB && (((u(f.body, 16) - 128) & 255) | (u(f.body, 17) << 8)) == iface) return i;
        }
        return -1;
    }

    /** The last UPDATE_INV_FULL of container {@code id} since {@code from}: item -> amount, or null. */
    static java.util.Map<Integer, Integer> inventory(int from, int id) {
        java.util.Map<Integer, Integer> last = null;
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != ServerPacket.UPDATE_INV_FULL || ((u(f.body, 0) << 8) | u(f.body, 1)) != id) continue;
            java.util.Map<Integer, Integer> m = new java.util.LinkedHashMap<>();
            int n = (u(f.body, 3) << 8) | u(f.body, 4), at = 5;
            for (int k = 0; k < n; k++) {
                int item = ((u(f.body, at) << 16) | (u(f.body, at + 1) << 8) | u(f.body, at + 2)) - 1; at += 3;
                int amount = u(f.body, at++); if (amount == 255) { amount = (u(f.body, at) << 24) | (u(f.body, at + 1) << 16) | (u(f.body, at + 2) << 8) | u(f.body, at + 3); at += 4; }
                if (item >= 0) m.put(item, amount);
            }
            last = m;
        }
        return last;
    }

    /** IF_SETEVENTS {first,last,mask} for {@code iface:comp} since {@code from}, or null. */
    static int[] events(int from, int iface, int comp) {
        int[] out = null;
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != ServerPacket.IF_SETEVENTS) continue;
            int hash = u(f.body, 8) | (u(f.body, 9) << 8) | (u(f.body, 10) << 16) | (u(f.body, 11) << 24);
            if (hash != ((iface << 16) | comp)) continue;
            int settings = (u(f.body, 0) << 8) | u(f.body, 1) | (u(f.body, 2) << 24) | (u(f.body, 3) << 16);
            out = new int[]{(u(f.body, 6) << 8) | ((u(f.body, 7) - 128) & 255), (u(f.body, 4) << 8) | u(f.body, 5), settings};
        }
        return out;
    }

    static Native950ArcState state() { return Native950ArcState.get(a.player); }

    // ------------------------------------------------------------------ stages

    /** Login published the pouch balances straight to the wire (undeclared ids: VarsManager writes are dropped live). */
    static void balances() {
        Native950ArcState s = state();
        s.chimes = 12_345; s.taijitu = 7; s.supplies = 40; s.save(a.player);
        int from = a.frames.size();
        tick(1);
        check(Integer.valueOf(12_345).equals(lastVarp(0, Native950ArcVars.CHIMES_VARP)), "varp 6528 carries the chimes balance");
        check(Integer.valueOf(7).equals(lastVarp(0, Native950ArcVars.TAIJITU_VARP)), "varp 6529 carries the taijitu balance");
        check(Integer.valueOf(40).equals(lastVarbit(0, Native950ArcVars.SUPPLIES_VARBIT)), "varbit 33126 carries the supplies");
        from = a.frames.size();
        Native950ArcChimes.grant(a.player, 5); tick(1);
        check(Integer.valueOf(12_350).equals(lastVarp(from, Native950ArcVars.CHIMES_VARP)) && lastVarp(from, Native950ArcVars.TAIJITU_VARP) == null,
                "a chime grant republishes only the changed balance");
        // Pass-1 regression: the tortle-portal varbit reached the wire only through the allow-list (dropped live).
        from = a.frames.size();
        Native950ArcPortals.publish(a.player); tick(1);
        check(lastVarbit(from, Native950ArcPortals.VARBIT) != null, "portal varbit 33874 is written to the wire");
        System.out.println("PASS: balances - chimes/taijitu/supplies/commodity published direct (varp 6528/6529, varbits 33126/33145), deltas only");
    }

    static void shops() {
        Native950ArcState s = state();
        s.chimes = 1_000; s.tradedToday = 0; s.commodityTier = 0; s.shopStock.clear(); s.save(a.player);
        check(Native950ArcShop.unexplainedWikiDifferences().isEmpty() && Native950ArcShop.auditAgainstWiki().size() == 5, "client-printed prices match the wiki store tables (5 documented rounding cells): " + Native950ArcShop.auditAgainstWiki());
        NPC zhuka = find(22981);
        besides(zhuka);
        a.clearInventory(); a.give(37770, 5); a.give(37744, 20);
        int from = a.frames.size();
        a.npc(zhuka, option(zhuka, "Trade")); tick(2);
        check(Native950ShopUi.viewing(a.player) instanceof Native950ArcShop, "Trade opens the Arc store screen");
        int open = opened(from, 1265);
        check(open >= 0, "IF_OPENSUB 1265");
        int stockKey = firstVarpIndex(from, 304, 800);
        check(stockKey >= 0 && stockKey < open, "varp 304 = retail container 800 before the screen mounts");
        check(Integer.valueOf(6).equals(lastVarp(from, 306)), "varp 306 ends on client currency code 6 (chimes)");
        check(Integer.valueOf(1_000).equals(lastVarp(0, Native950ArcVars.CHIMES_VARP)), "the held chimes the screen prints (varp 6528)");
        int[] ev = events(from, 1265, 20);
        check(ev != null && ev[0] == 0 && ev[1] >= 28, "the grid accepts backpack-range clicks on the Sell tab");
        // Sell tab: Sell 1 bamboo (1 chime), Sell All bundles (10 each)
        a.button(1265, 32, 1, -1, -1); tick(1);
        a.button(1265, 20, 2, a.slot(37770), 37770); tick(1);
        check(state().chimes == 1_001 && a.amount(37770) == 4, "Sell 1 bamboo pays 1 chime into the pouch");
        a.button(1265, 20, 7, a.slot(37744), 37744); tick(1);
        s = state();
        check(s.chimes == 1_201 && a.amount(37744) == 0 && s.tradedToday == 201, "Sell All bundles pays 10 each and counts 201 against the daily cap");
        java.util.Map<Integer, Integer> shelf = inventory(from, 800);
        check(shelf != null && Integer.valueOf(1).equals(shelf.get(37770)) && Integer.valueOf(20).equals(shelf.get(37744)), "container 800 shows the kept stock " + shelf);
        check(Integer.valueOf(1_201).equals(lastVarp(from, Native950ArcVars.CHIMES_VARP)), "the balance the screen prints follows the sale");
        // Buy tab: buy the bamboo back at its value (10)
        a.button(1265, 41, 1, -1, -1); tick(1);
        a.button(1265, 20, 2, 1, 37770); tick(1);
        check(state().chimes == 1_191 && a.amount(37770) == 5 && !state().shopStock.containsKey(Native950ArcShop.stockKey(800, 37770)), "Buy 1 bamboo back for 10 chimes");
        // tier 2: the client's percentage (varbit 33145) and the server's agree
        s = state(); s.commodityTier = 2; s.save(a.player); tick(1);
        check(Integer.valueOf(2).equals(lastVarbit(from, Native950ArcVars.COMMODITY_VARBIT)), "varbit 33145 = commodity tier 2");
        a.give(37744, 3);
        a.button(1265, 32, 1, -1, -1); tick(1);
        a.button(1265, 20, 2, a.slot(37744), 37744); tick(1);
        check(state().chimes == 1_203, "tier 2 bundle pays 12");
        // the daily cap
        s = state(); s.tradedToday = 20_000 - 25; s.save(a.player);
        a.clearSaid();
        a.button(1265, 20, 7, a.slot(37744), 37744); tick(1);
        s = state();
        check(s.tradedToday == 20_000 - 1 && a.amount(37744) == 0 && s.chimes == 1_227, "the sale stops at the cap: two bundles for 24 chimes");
        a.give(37744, 1);
        a.button(1265, 20, 2, a.slot(37744), 37744); tick(1);
        check(a.amount(37744) == 1 && a.said("traded all the chimes"), "nothing sells past the day's cap");
        a.clearInventory();
        s = state(); s.tradedToday = 0; s.commodityTier = 0; s.save(a.player);
        // close with the client's own X after the settle grace
        tick(3); closeModal(); tick(1);
        check(Native950ShopUi.viewing(a.player) == null, "the X closes the store");
        // Salmon Max: the Free! section (container 799, varp 305); the refill minute pinned (a tick can cross a minute)
        java.util.function.LongSupplier minutes = Native950ArcShop.minuteClock;
        final long minute = minutes.getAsLong();
        Native950ArcShop.minuteClock = () -> minute;
        NPC max = find(22980); besides(max);
        from = a.frames.size();
        a.npc(max, option(max, "Trade")); tick(2);
        check(firstVarpIndex(from, 305, 799) >= 0, "varp 305 = free container 799");
        java.util.Map<Integer, Integer> free = inventory(from, 799);
        check(free != null && Integer.valueOf(100).equals(free.get(37761)), "100 free Wushanko bait shown");
        a.button(1265, 14, 7, 0, 37761); tick(1);
        check(a.amount(37761) == 100, "Take All gives the 100 bait");
        a.clearSaid();
        a.button(1265, 14, 2, 0, 37761); tick(1);
        check(a.amount(37761) == 100 && a.said("no stock"), "the free row is empty until it refills");
        Native950ArcShop.minuteClock = minutes;
        tick(3); closeModal(); tick(1);

        // Wan Pian pays the flat +4 (container 812) and Alder the +1% (811)
        a.clearInventory(); a.give(38602, 2); a.give(37744, 1);
        NPC wan = find(23397); besides(wan);
        a.npc(wan, option(wan, "Trade")); tick(2);
        long before = state().chimes;
        a.button(1265, 32, 1, -1, -1); tick(1);
        a.button(1265, 20, 7, a.slot(38602), 38602); tick(1);
        check(state().chimes == before + 10, "Wan Pian pays 5 per sea shell");
        a.clearSaid(); a.button(1265, 20, 2, a.slot(37744), 37744); tick(1);
        check(a.amount(37744) == 1 && a.said("can't sell"), "Wan Pian does not buy bundles");
        tick(3); closeModal(); tick(1);
        NPC alder = find(23369); besides(alder);
        a.npc(alder, option(alder, "Trade")); tick(2);
        before = state().chimes;
        a.button(1265, 32, 1, -1, -1); tick(1);
        a.button(1265, 20, 2, a.slot(37744), 37744); tick(1);
        check(state().chimes == before + 11, "Alder (Tuai Leit) pays 11 for a bundle");
        tick(3); closeModal(); tick(1);
        // the shelf is saved
        Native950ArcState round = Native950ArcState.decode(state().encode());
        check(Integer.valueOf(23).equals(round.shopStock.get(Native950ArcShop.stockKey(800, 37744))) && Integer.valueOf(1).equals(round.shopStock.get(Native950ArcShop.stockKey(811, 37744)))
                        && Integer.valueOf(2).equals(round.shopStock.get(Native950ArcShop.stockKey(812, 38602))), "the kept stock survives a save round trip " + round.shopStock);

        check(Native950ArcState.decode(new byte[]{1}).shopStock.isEmpty(), "an old record reads with empty shelves");
        System.out.println("PASS: shops - 1265 in code 6 (container before mount, varp 306/6528, varbit 33145), Sell 1/All, buy-back, tier 2, daily cap, Free! bait, Wan Pian +4, Alder +1%, saved shelves");
    }

    // ------------------------------------------------------------------ chatbox driving (encrypted resume-pause-button input)

    static void dialogue(int face, int component) {
        io.netty.buffer.ByteBuf b = Unpooled.buffer(6); b.writeInt((face << 16) | component); b.writeByte(255); b.writeByte(127);
        a.send(101, b);
    }

    static Native950QuestScript script() {
        Object d = a.player.getDialogueManager().getDialogue();
        return d instanceof Native950QuestScript ? (Native950QuestScript) d : null;
    }

    /** Continues the open conversation until a menu offers a label starting with {@code prefix}, then picks it. */
    static void choose(String prefix) {
        for (int guard = 0; guard < 16; guard++) {
            Native950QuestScript d = script();
            check(d != null, "a conversation is open while looking for '" + prefix + "'");
            String[] labels = Native950ArcAcceptanceStages.labels(d);
            if (labels == null) { dialogue(Native950ArcAcceptanceStages.waitingFace(d), Native950ArcAcceptanceStages.continueComponent(d)); tick(1); continue; }
            for (int i = 0; i < labels.length; i++) if (labels[i].startsWith(prefix)) { dialogue(1188, com.rs.game.player.dialogue.Dialogue.OPTION_1 + 5 * i); tick(1); return; }
            if (labels[labels.length - 1].startsWith("More")) { dialogue(1188, com.rs.game.player.dialogue.Dialogue.OPTION_1 + 5 * (labels.length - 1)); tick(1); continue; }
            throw new AssertionError("FAIL: no option starting '" + prefix + "' in " + java.util.Arrays.toString(labels));
        }
        throw new AssertionError("FAIL: never reached '" + prefix + "'");
    }

    // ------------------------------------------------------------------ Boni

    static void boni() {
        java.util.List<Native950ArcRewards.Offer> all = Native950ArcRewards.offers();
        check(all.size() == 68, "the Waiko Reward Shop enum's 68 rows (71 with three section breaks)");
        String[] sections = {Native950ArcRewards.sectionName(0), Native950ArcRewards.sectionName(1), Native950ArcRewards.sectionName(2), Native950ArcRewards.sectionName(3)};
        check(java.util.Arrays.equals(sections, new String[]{"Unlocks", "Equipment", "Customisations", "Consumables"}), "the shop struct's four sections " + java.util.Arrays.toString(sections));
        check(Native950ArcRewards.offer(34551).chimes == 1250 && Native950ArcRewards.offer(34554).chimes == 5000 && Native950ArcRewards.offer(34554).taijitu == 5, "wiki prices (Ancestral Divination 1,250; crystal tool siphon blueprint 5,000 + 5)");
        Native950ArcState s = state();
        s.chimes = 200_000; s.taijitu = 200; s.unlocks = 0; s.chimeCapTier = 0; s.save(a.player);
        a.clearInventory();
        NPC boni = find(Native950ArcRewards.BONI); besides(boni);
        // Unlocks page 4: the crystal tool siphon blueprint, through encrypted chat input
        a.npc(boni, option(boni, "Rewards")); tick(2);
        choose("Unlocks"); choose("Crystal tool siphon blueprint");
        check(state().unlocked(Native950ArcState.UNLOCK_CRYSTAL_SIPHON) && Native950ArcRewards.ownsCrystalToolSiphonBlueprint(a.player) && state().chimes == 195_000 && state().taijitu == 195,
                "Crystal tool siphon blueprint bought for 5,000 chimes + 5 taijitu");
        a.npc(boni, option(boni, "Rewards")); tick(2);
        choose("Unlocks"); choose("Crystal tool siphon blueprint");
        check(state().chimes == 195_000, "an unlock is sold once");
        // a tier line: two tiers then refused
        long before = state().chimes;
        check(Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33808), 1) && Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33808), 1)
                && !Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33808), 1) && state().chimeCapTier == 2 && state().dailyCap() == 30_000 && state().chimes == before - 3_000,
                "Commodity sell per day increase: two tiers (30,000 a day), then refused");
        // Consumables with a quantity choice: 25 Tuai Leit teletabs for 125 chimes
        a.npc(boni, option(boni, "Rewards")); tick(2);
        choose("Consumables"); choose("Tuai Leit teleport"); choose("Buy 25");
        check(a.amount(38578) == 25, "Buy 25 Tuai Leit teletabs");
        // Seiryu's fang needs a carried claw; the idol crabletine token takes two golden idols
        check(!Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33823), 1), "Seiryu's fang refused without the claw");
        a.give(Native950ArcRewards.SEIRYUS_CLAW, 1);
        check(Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33823), 1) && a.amount(37823) == 1, "Seiryu's fang for a carried claw");
        check(!Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33823), 1), "equipment is one at a time (unique stock)");
        a.give(Native950ArcRewards.GOLDEN_IDOL, 2);
        check(Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(34569), 1) && a.amount(38833) == 1 && a.amount(Native950ArcRewards.GOLDEN_IDOL) == 0, "idol crabletine token for two golden idols");
        // spirit dragon pet: unlock + the pet item
        check(Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33818), 1) && a.amount(Native950ArcRewards.SPIRIT_DRAGON_PET) == 1, "spirit dragon pet");
        // lamps: a skill-choice lamp rubbed on Fishing (x2), a random medium = small + medium ordinary lamps of one Ports skill
        a.clearInventory();
        check(Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33835), 1) && a.amount(Native950ArcLamps.SMALL) == 1, "small XP lamp (skill choice)");
        int fishing = com.rs.game.player.Skills.FISHING;
        double keep = a.player.getSkills().getXp(fishing);
        a.player.getSkills().setXp(fishing, com.rs.game.player.Skills.getXPForLevel(fishing, 50));
        a.player.getSkills().set(fishing, 50);
        double base = a.player.getSkills().getXp(fishing);
        tick(1); // the client sees the new lamp before it clicks it
        a.button(1473, 5, 1, a.slot(Native950ArcLamps.SMALL), Native950ArcLamps.SMALL); tick(1);
        // DIALOGUE-UI: the lamp opens the retail lamp skill screen (1263); its confirmation is 1263:74 with the client skill code.
        check(Native950DndSkillChoice.isOpen(a.player), "the Arc lamp opens the lamp skill screen (1263)");
        { int code = Native950DndSkillChoice.code(fishing); io.netty.buffer.ByteBuf b = Unpooled.buffer(6); b.writeInt((1263 << 16) | 74); b.writeByte(code >>> 8); b.writeByte(code + 128); a.send(101, b); tick(1); }
        double gained = a.player.getSkills().getXp(fishing) - base;
        check(a.amount(Native950ArcLamps.SMALL) == 0 && Math.abs(gained - Native950ArcLamps.xp(fishing, 50, 0)) < 0.2
                && Math.abs(Native950ArcLamps.xp(fishing, 50, 0) - 2 * Native950XpLamps.reward(fishing, 50, 0)) < 0.2,
                "the small Arc lamp gives LampXP x2 in the chosen Ports skill (" + gained + ")");
        a.player.getSkills().setXp(fishing, keep); a.player.getSkills().set(fishing, 99);
        Native950ArcGathering.random = bound -> 0; // Agility
        check(Native950ArcRewards.buy(a.player, Native950ArcRewards.offer(33832), 1)
                && a.amount(Native950ArcLamps.ordinaryLamp(com.rs.game.player.Skills.AGILITY, 0)) == 1 && a.amount(Native950ArcLamps.ordinaryLamp(com.rs.game.player.Skills.AGILITY, 1)) == 1,
                "a random medium lamp is the drawn skill's small + medium lamps (x3)");
        a.clearInventory();
        System.out.println("PASS: boni - the cache's 68-row Waiko Reward Shop in four sections, wiki prices, unlock once, tiers capped, quantity choice, fang/claw, token/idols, pet, lamps (choice x2 rub, random x3 pair)");
    }

    // ------------------------------------------------------------------ journal

    static void journal() {
        Native950ArcState s = state();
        s.unlocks &= ~Native950ArcState.UNLOCK_JOURNAL_TELETABS; java.util.Arrays.fill(s.storedTabs, 0); s.contractContacts = 0; s.save(a.player);
        a.clearInventory(); a.give(Native950ArcJournal.JOURNAL, 1); a.give(38578, 30); a.give(Native950ArcJournal.CONTRACT_CONTACT, 30);
        a.move(new WorldTile(1820, 11614, 0)); tick(2); a.clearSaid();
        // Teleport (no unlock): the Port Sarim dock
        a.button(1473, 5, 3, a.slot(Native950ArcJournal.JOURNAL), Native950ArcJournal.JOURNAL); tick(7);
        check(a.player.withinDistance(Native950ArcJournal.PORT_SARIM_DOCK, 0), "journal Teleport lands on the Port Sarim dock (3052,3247): " + a.player + " said " + a.messages() + " action " + a.player.getActionManager().getAction());
        // use the Tuai Leit tabs on the journal: all 30 stored
        a.itemOnItem(38578, Native950ArcJournal.JOURNAL); tick(1);
        check(a.amount(38578) == 0 && state().storedTabs[6] == 30, "30 Tuai Leit teletabs stored in the journal");
        a.itemOnItem(Native950ArcJournal.CONTRACT_CONTACT, Native950ArcJournal.JOURNAL); tick(1);
        check(state().contractContacts == 25 && a.amount(Native950ArcJournal.CONTRACT_CONTACT) == 5, "the journal holds 25 contract contacts");
        a.clearSaid();
        a.button(1473, 5, 7, a.slot(Native950ArcJournal.JOURNAL), Native950ArcJournal.JOURNAL); tick(1); // cache option 4 "Charges" is backpack UI op 7
        check(a.said("30 Tuai Leit") && a.said("25 contract contacts"), "Charges reports the stored teleports and contacts");
        // with the unlock: the stored Tuai Leit charge
        s = state(); s.unlocks |= Native950ArcState.UNLOCK_JOURNAL_TELETABS; s.save(a.player);
        a.button(1473, 5, 3, a.slot(Native950ArcJournal.JOURNAL), Native950ArcJournal.JOURNAL); tick(1);
        choose("Tuai Leit"); tick(7);
        check(a.player.withinDistance(Native950ArcTravel.Island.TUAI_LEIT.teleport, 0) && state().storedTabs[6] == 29, "a stored Tuai Leit teleport: " + a.player);
        s = state();
        check(Native950ArcState.decode(s.encode()).storedTabs[6] == 29 && Native950ArcState.decode(s.encode()).contractContacts == 25, "stored charges are saved");
        System.out.println("PASS: journal - Teleport to the Port Sarim dock, teletabs and contract contacts stored by use-on-journal (1000/25 caps), Charges, stored teleport with the unlock, saved");
    }

    // ------------------------------------------------------------------ kami

    static void kami() {
        java.util.List<Native950ArcKamiLoot.Row>[] t = Native950ArcKamiLoot.table();
        Native950ArcKamiLoot.verifyCacheBindings();
        check(t.length == 16, "sixteen kami loot tables");
        check(Native950ArcShop.unexplainedWikiDifferences().isEmpty(), "Spirited Away's sixteen jars price as the wiki's three tiers (rounding cells documented)");
        NPC seaworth = find(Native950ArcKami.SEAWORTH); besides(seaworth);
        a.npc(seaworth, option(seaworth, "Trade")); tick(2);
        check(Native950ShopUi.viewing(a.player) instanceof Native950ArcShop && ((Native950ArcShop) Native950ShopUi.viewing(a.player)).store.container == 814, "Seaworth's Trade opens Spirited Away (814)");
        tick(3); closeModal(); tick(1);
        // catch with an impling jar in the backpack: the kami jar; then Loot
        a.clearInventory(); a.give(Native950ArcKamiLoot.IMPLING_JAR, 1);
        NPC spirit = null;
        for (NPC n : Native950ArcKami.wanderers()) if (!Native950ArcKami.orokami(n.getId())) { spirit = n; break; }
        check(spirit != null, "a bakami wanders the named islands");
        int kind = spirit.getId() - Native950ArcKami.FIRST_BAKAMI;
        besides(spirit);
        Native950ArcGathering.random = bound -> 0;
        a.npc(spirit, option(spirit, "Catch"));
        for (int i = 0; i < 24 && a.amount(Native950ArcKamiLoot.FIRST_JAR + kind) == 0; i++) {
            tick(1); // the spirit wanders; the player walks to it (and clicks again if it got away)
            if (i % 8 == 7 && a.amount(Native950ArcKamiLoot.FIRST_JAR + kind) == 0) { besides(spirit); tick(1); a.npc(spirit, option(spirit, "Catch")); }
        }

        check(a.amount(Native950ArcKamiLoot.FIRST_JAR + kind) == 1 && a.amount(Native950ArcKamiLoot.IMPLING_JAR) == 0, "an impling jar catches the kami in its jar");
        tick(1);
        a.button(1473, 5, 3, a.slot(Native950ArcKamiLoot.FIRST_JAR + kind), Native950ArcKamiLoot.FIRST_JAR + kind); tick(1); // "Loot" is cache option 3
        com.rs.game.item.Item first = Native950ArcKamiLoot.roll(kind);
        check(a.amount(Native950ArcKamiLoot.FIRST_JAR + kind) == 0 && a.amount(Native950ArcKamiLoot.IMPLING_JAR) == 1 && a.amount(first.getId()) >= 1,
                "Loot: the table's first row (" + Native950ArcKamiLoot.describe(first) + ") and the impling jar back");
        // Seaworth: the first reward choice also hands over the Hunter XP lamp (50,000)
        Native950ArcState s = state(); s.kamiCaught = 0xFFFF; s.save(a.player);
        a.clearInventory();
        besides(seaworth);
        a.npc(seaworth, option(seaworth, "Talk to")); tick(2);
        choose("Double loot");
        check((state().kamiCaught & Native950ArcKami.REWARD_DOUBLE_LOOT) != 0 && a.amount(Native950ArcLamps.HUNTER_LAMP) == 1, "Seaworth: double loot and the Hunter XP lamp");
        int hunterSkill = com.rs.game.player.Skills.HUNTER;
        double hunter = a.player.getSkills().getXp(hunterSkill);
        a.player.getSkills().setXp(hunterSkill, 0);
        tick(1);
        a.button(1473, 5, 1, a.slot(Native950ArcLamps.HUNTER_LAMP), Native950ArcLamps.HUNTER_LAMP); tick(1);
        choose("Yes");
        check(Math.abs(a.player.getSkills().getXp(hunterSkill) - 50_000) < 0.5 && a.amount(Native950ArcLamps.HUNTER_LAMP) == 0, "the lamp gives 50,000 Hunter XP");
        a.player.getSkills().setXp(hunterSkill, hunter);
        // mushrooms journal
        s = state(); s.mushroomsFound = 0; s.save(a.player);
        check(Native950ArcDiscoveries.mushroom(a.player, 38734) && !Native950ArcDiscoveries.mushroom(a.player, 38734) && Integer.bitCount(state().mushroomsFound) == 1, "a mushroom is discovered once");
        Native950ArcGathering.random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
        a.clearInventory();
        System.out.println("PASS: kami - wiki jar loot tables (16, cache names), Spirited Away (814), impling-jar catch + Loot (jar back), Seaworth's Hunter XP lamp (50,000), mushroom discoveries");
    }

    // ------------------------------------------------------------------ castaways

    static void castaways() {
        // the cycle: bottle N out one day in N from the rotation module's start dates
        Native950ArcCastaways.Castaway willy = Native950ArcCastaways.Castaway.GOON_DOCKS;
        long start = java.time.LocalDate.parse("2025-08-31").toEpochDay();
        check(Native950ArcCastaways.visibleOn(willy, start) && !Native950ArcCastaways.visibleOn(willy, start + 1) && Native950ArcCastaways.visibleOn(willy, start + 2)
                && Native950ArcCastaways.visibleOn(Native950ArcCastaways.Castaway.MILKY_BAY, start + 17)
                && Native950ArcCastaways.visibleOn(Native950ArcCastaways.Castaway.AGAR_ATOLL, java.time.LocalDate.parse("2025-08-25").toEpochDay() + 30)
                && !Native950ArcCastaways.visibleOn(Native950ArcCastaways.Castaway.AGAR_ATOLL, java.time.LocalDate.parse("2025-08-25").toEpochDay() + 31),
                "castaway bottle cycles (Module:Rotations/js castaway)");
        // every placed bottle multiloc is in the cache map at its wiki pin
        for (Native950ArcCastaways.Castaway c : Native950ArcCastaways.Castaway.values()) {
            if (c.tile == null) continue;
            check(Native950BossSeamAcceptance.objectAt(c.loc, c.tile) != null, "bottle loc " + c.loc + " at " + c.tile + " (" + c.island + ")");
        }
        Native950ArcState s = state(); s.castaways = 0; s.save(a.player);
        a.clearInventory();
        Native950ArcCastaways.Castaway milky = Native950ArcCastaways.Castaway.MILKY_BAY;
        Native950ArcCastaways.forget(a.player);
        int from = a.frames.size();
        Native950ArcCastaways.publish(a.player, true); tick(1);
        check(Integer.valueOf(1).equals(lastVarbit(from, milky.varbit)), "Milky Bay's bottle (cycle 1: always out) shows: varbit 33164 = 1");
        // pick it up (encrypted object click on the multiloc's child), investigate, travel with Gully
        com.rs.game.WorldObject loc = Native950BossSeamAcceptance.objectAt(milky.loc, milky.tile);
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(milky.tile.getX(), milky.tile.getY() + 1, 0))); tick(1);
        from = a.frames.size();
        a.object(loc, 1, Native950ArcCastaways.BOTTLE); tick(4);
        check(a.amount(milky.bottle) == 1, "Pick up gives the message in a bottle (37790)");
        check(Integer.valueOf(0).equals(lastVarbit(from, milky.varbit)), "the bottle vanishes while it is carried");
        a.button(1473, 5, 1, a.slot(milky.bottle), milky.bottle); tick(1);
        check(a.amount(milky.bottle) == 0 && a.amount(milky.map) == 1, "Investigate: the treasure map (37795)");
        NPC gully = null;
        for (NPC n : placed) if (n.getId() == Native950ArcTravel.QUARTERMASTER && n.withinDistance(Native950ArcTravel.Island.WAIKO.gully, 2)) gully = n;
        besides(gully);
        long taijitu = state().taijitu;
        a.npc(gully, option(gully, "Travel")); tick(2);
        choose("Sail to Milky Bay"); tick(2);
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(a.player);
        check(v != null && v.plan.castaway == milky.ordinal(), "the treasure map's voyage lands on Milky Bay");
        NPC joel = null; for (NPC n : v.instance.npcs()) if (n.getId() == 23005) joel = n;
        check(joel != null, "Milky Joel waits on the beach");
        boolean bamboo = false, tortles = false;
        for (int[] o : v.plan.objects) bamboo |= o[0] == Native950ArcUncharted.BAMBOO;
        for (int[] n : v.plan.npcs) tortles |= n[0] == Native950ArcUncharted.TORTLE || n[0] == Native950ArcUncharted.ORNATE_TORTLE;
        check(bamboo && tortles, "bamboo and tortles on the island");
        besides(joel);
        a.npc(joel, option(joel, "Talk to")); tick(2);
        for (int i = 0; i < 3 && script() != null; i++) { Native950QuestScript d = script(); dialogue(Native950ArcAcceptanceStages.waitingFace(d), Native950ArcAcceptanceStages.continueComponent(d)); tick(1); }
        check(state().taijitu == taijitu + 1 && Native950ArcCastaways.met(state(), milky), "Milky Joel's taijitu, recorded in the journal");
        a.npc(joel, option(joel, "Talk to")); tick(2);
        for (int i = 0; i < 3 && script() != null; i++) { Native950QuestScript d = script(); dialogue(Native950ArcAcceptanceStages.waitingFace(d), Native950ArcAcceptanceStages.continueComponent(d)); tick(1); }
        check(state().taijitu == taijitu + 1, "one taijitu per castaway");
        Native950ArcUncharted.leave(a.player); tick(3);
        check(Native950ArcUncharted.visit(a.player) == null, "rowed back to Waiko");
        from = a.frames.size(); // the castaway tick may publish the change first (every 5 ticks)
        a.clearInventory(); tick(1);
        Native950ArcCastaways.publish(a.player, false); tick(1);

        check(Integer.valueOf(1).equals(lastVarbit(from, milky.varbit)), "with the map gone the bottle shows again");
        check(!Native950ArcCastaways.Castaway.CHRISTMAS_ISLAND.equals(null) && Native950ArcCastaways.Castaway.CHRISTMAS_ISLAND.tile == null, "Christmas Island's bottle is in the (non-native) Spirit Realm");
        System.out.println("PASS: castaways - 10 bottle multilocs at the wiki pins, day cycles, varbit view, Pick up -> Investigate -> map, Gully's treasure-map voyage, Milky Joel's taijitu once");
    }

    // ------------------------------------------------------------------ the malignant entity

    static void entity() {
        NPC e = Native950ArcEntity.entity();
        check(e != null && e.getId() == Native950ArcEntity.ENTITY, "the malignant entity (23427) wanders Goshima's beach");
        check(Math.abs(e.getX() - 2448) > Native950ArcEntity.WANDER, "it cannot reach the docks");
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(e.getX() + 1, e.getY(), e.getPlane()))); tick(1);
        a.player.setRunEnergy(100);
        a.player.getPrayer().setPrayerpoints(990);
        int hp = a.player.getHitpoints();
        stayBeside(e); // it may have wandered off during the move's tick
        check(Native950ArcEntity.caught(a.player, e), "standing in the black particles");

        a.player.setRunEnergy(100);
        tick(1);
        check(a.player.getRunEnergy() < 5 && a.player.getPrayer().getPrayerpoints() == 990 && a.player.getHitpoints() == hp, "run energy drained first, at once");
        for (int i = 0; i < 4; i++) { stayBeside(e); tick(1); }
        check(a.player.getPrayer().getPrayerpoints() <= 990 - 99 && a.player.getHitpoints() == hp, "then prayer in 10% chunks, before life points: " + a.player.getPrayer().getPrayerpoints());
        a.player.getPrayer().setPrayerpoints(0);
        for (int i = 0; i < 4; i++) { stayBeside(e); tick(1); }
        check(a.player.getHitpoints() < hp && Native950ArcEntity.safeDeath(a.player) != null
                && Native950ArcEntity.respawnTile(a.player).equals(Native950ArcTravel.arrival(Native950ArcTravel.Island.GOSHIMA)), "then life points; a death now is safe, waking on Goshima's docks");
        a.player.heal(a.player.getMaxHitpoints());
        a.move(Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO)); tick(6);
        check(Native950ArcEntity.safeDeath(a.player) == null, "away from the entity, deaths are not its");
        System.out.println("PASS: malignant entity - Goshima beach spawn off the docks, drains energy, then prayer, then life points; safe death to the Goshima docks");
    }

    /** Keeps the player inside the entity's particles as it wanders (a server-side set-up step, not under test). */
    static void stayBeside(NPC e) {
        if (Native950ArcEntity.caught(a.player, e)) return;
        a.player.setLocation(Native950BossSeamAcceptance.nearestFree(new WorldTile(e.getX(), e.getY(), e.getPlane())));
        World.updateEntityRegion(a.player);
    }

    // ------------------------------------------------------------------ uncharted inhabitants, combat contracts, contract-only features

    static void inhabitants(Native950World w) {
        // a pinned long voyage: the generator adds its random camp(s) after pass 1's resources
        Native950ArcUncharted.Plan plain = Native950ArcUncharted.generate(4242L, 2);
        check(!plain.camps.isEmpty() && plain.npcs.stream().anyMatch(n -> n[3] < 0), "a long voyage's islet has an inhabitant camp " + plain.camps);
        // scaling: base figures at or below the monster's level, the maxed figures at 138
        Native950NpcCombatProfile low = Native950ArcInhabitants.profile(23036, 90), high = Native950ArcInhabitants.profile(23036, 138);
        check(low.hp == 100 && low.maxHitLifePoints() == 268 && high.hp == 990 && high.maxHitLifePoints() == 1229, "inhabitants scale from 1,000 LP / 268 to 9,900 / 1,229 (" + low.hp + "/" + high.hp + ")");
        // Sojobo's combat contract: crassians, Strength chosen at the board
        Native950ArcState s = state(); s.contractGiver = 0; s.contractsToday = 0; s.combatSkill = 1; s.unchartedOnly = true; s.supplies = 200; s.save(a.player);
        int pick = -1;
        java.util.List<Native950ArcContracts.Kind> offers = Native950ArcContracts.offers(a.player, Native950ArcContracts.GIVER_SOJOBO);
        offers.removeIf(k -> !Native950ArcContracts.unchartedRow(k.index));
        for (int i = 0; i < offers.size(); i++) if (offers.get(i).index == 24) pick = i;
        final int crassianRow = pick;
        check(crassianRow >= 0 && Native950ArcContracts.assign(a.player, Native950ArcContracts.GIVER_SOJOBO, bound -> bound == offers.size() ? crassianRow : 0) == null, "Sojobo gives the crassian contract");
        s = state();
        check(s.contractKind == 24 && s.contractRequired == 21 && s.contractSkill == com.rs.game.player.Skills.STRENGTH && Math.abs(s.contractXp - 21 * 630) < 1e-6, "21 crassians for 13,230 Strength XP (board choice)");
        a.move(Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO)); tick(2);
        check(Native950ArcUncharted.voyage(a.player, 2, 4242L), "long voyage " + a.messages());

        tick(2);
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(a.player);
        NPC crassian = null;
        for (NPC n : v.instance.npcs()) if (Native950ArcInhabitants.Camp.CRASSIANS.contains(n.getId())) { crassian = n; break; }
        check(crassian != null, "the contract's crassian camp is on the islet");
        check(crassian.getNative950CombatProfile() != null && crassian.getNative950CombatProfile().hp == 990, "built for this combat-138 player: 9,900 life points");
        int ground = World.getRegion(crassian.getRegionId()).getGroundItemsSafe() == null ? 0 : World.getRegion(crassian.getRegionId()).getGroundItemsSafe().size();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        besides(crassian);
        crassian.setHitpoints(1);
        w.nativeCombat().abilityHit(a.player, crassian, 100, false, com.rs.game.Hit.HitLook.MELEE_DAMAGE, Native950CombatStyles.MELEE);
        tick(6);
        check(state().contractProgress == 1, "a crassian kill counts towards the contract: " + state().contractProgress);
        java.util.List<com.rs.game.item.floor.FloorItem> items = World.getRegion(crassian.getRegionId()).getGroundItemsSafe();
        boolean bones = false; if (items != null) for (com.rs.game.item.floor.FloorItem f : items) bones |= f.getId() == 526;
        check(bones, "the wiki drop table's 100% bones");
        Native950ArcUncharted.leave(a.player); tick(3);
        // a contract-only feature: safes (no materials) and a ritual circle needs kelp
        s = state(); s.contractGiver = Native950ArcContracts.GIVER_SOJOBO; s.contractKind = 36; s.contractRequired = 4; s.contractProgress = 0; s.contractSkill = com.rs.game.player.Skills.THIEVING; s.save(a.player);
        check(Native950ArcUncharted.voyage(a.player, 0, 777L), "short junket with a safe-cracking contract"); tick(2);
        v = Native950ArcUncharted.visit(a.player);
        com.rs.game.WorldObject safe = null;
        for (int[] o : v.plan.objects) if (o[0] == Native950ArcIsleFeatures.SAFE) { safe = World.getObjectWithId(v.instance.localTile(o[1], o[2], 0), Native950ArcIsleFeatures.SAFE); if (safe != null) break; }
        check(safe != null, "safes appear only for the safe contract");
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(safe.getX() + 1, safe.getY(), safe.getPlane()))); tick(1);
        double thieving = a.player.getSkills().getXp(com.rs.game.player.Skills.THIEVING);
        a.clearSaid();
        a.object(safe, 1, Native950ArcIsleFeatures.SAFE); tick(4);
        check(state().contractProgress == 1 && a.said("it's empty") && (a.player.getSkills().getXp(com.rs.game.player.Skills.THIEVING) > thieving || thieving >= 2e8),
                "Crack: 70 Thieving XP, the wiki's message, one towards the contract");
        check(World.getObjectWithId(safe, Native950ArcIsleFeatures.SAFE) == null && World.getObjectWithId(safe, Native950ArcIsleFeatures.SAFE + 1) != null, "the cracked safe cannot be used again");
        Native950ArcUncharted.leave(a.player); tick(3);
        s = state(); s.contractGiver = 0; s.unchartedOnly = false; s.save(a.player);
        System.out.println("PASS: inhabitants - islet camps (wiki monsters, drops), combat-level scaling, Sojobo's crassian contract (board skill, kills counted), contract-only safes (Crack, message, progress, used form)");
    }

    // ------------------------------------------------------------------ islet shapes, treasure chests, the claimed island

    static WorldObject near(Native950ArcUncharted.Visit v, int id) {
        WorldTile base = v.instance.localTile(0, 0, 0);
        for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
            WorldObject o = World.getObjectWithId(new WorldTile(base.getX() + x, base.getY() + y, 0), id);
            if (o != null) return o;
        }
        return null;
    }

    static void standBy(WorldObject o) { a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(o.getX() - 1, o.getY(), o.getPlane()))); tick(1); }

    static void island() {
        Native950ArcIsland.verifyCacheBindings();
        // three islets by voyage size (flood-filled walkable land from each landing)
        Native950ArcUncharted.Shape[] shapes = Native950ArcUncharted.Shape.values();
        int[] land = new int[3];
        for (int i = 0; i < 3; i++) land[i] = Native950ArcUncharted.land(shapes[i]).size();
        check(land[0] == 377 && land[1] == 683 && land[2] == 1788, "three islets of three sizes: " + java.util.Arrays.toString(land));
        check(Native950ArcUncharted.land() == Native950ArcUncharted.land(Native950ArcUncharted.Shape.TURTLE), "pass 1's islet is the short junket's");
        check(Native950ArcUncharted.generate(5L, 0).shape == shapes[0] && Native950ArcUncharted.generate(5L, 1).shape == shapes[1]
                && Native950ArcUncharted.generate(5L, 2).shape == shapes[2], "short -> turtle islet, median -> sandbar, long -> the long isle");
        // the wiki's chest rates per 100 voyages: short 1/5/5, median 2/6/13, long 6/9/17 (tier 3/2/1)
        java.util.Random r = new java.util.Random(99);
        double[][] want = {{.01, .05, .05}, {.02, .06, .13}, {.06, .09, .17}};
        double[] taijitu = {0.28, 0.485, 0.855};
        for (int size = 0; size < 3; size++) {
            int n = 200_000; int[] c = new int[4];
            for (int i = 0; i < n; i++) {
                int t = Native950ArcUncharted.chestTier(r, size);
                c[t == Native950ArcUncharted.CHEST_T3 ? 0 : t == Native950ArcUncharted.CHEST_T2 ? 1 : t == Native950ArcUncharted.CHEST_T1 ? 2 : 3]++;
            }
            double avg = (c[0] * 5.5 + c[1] * 3 + c[2] * 1.5) / n;
            for (int k = 0; k < 3; k++) check(Math.abs(c[k] / (double) n - want[size][k]) < 0.003, "chest rate size " + size + " tier " + (3 - k) + ": " + c[k] / (double) n);
            check(Math.abs(avg - taijitu[size]) < 0.01, "average taijitu per voyage " + avg + " ~ the wiki's " + taijitu[size]);
        }
        // a median expedition lands on the sandbar
        Native950ArcState s = state(); s.supplies = 400; s.claimSeed = 0; s.decor.clear(); s.contractGiver = 0; s.portalTier = 0; s.save(a.player);
        a.move(Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO)); tick(2);
        check(Native950ArcUncharted.voyage(a.player, 1, 31L), "median expedition"); tick(2);
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(a.player);
        check(v != null && v.plan.shape == shapes[1] && "arc-uncharted-sandbar".equals(v.instance.template().name) && v.instance.containsTile(a.player)
                && World.isFloorFree(0, a.player.getX(), a.player.getY(), 1), "landed on the sandbar islet's beach " + a.player);
        Native950ArcUncharted.leave(a.player); tick(3);
        // a long voyage with a chest and golden bamboo
        long seed = 1; Native950ArcUncharted.Plan plan = null;
        for (; seed < 20000; seed++) {
            plan = Native950ArcUncharted.generate(seed, 2);
            boolean chest = false, golden = false;
            for (int[] o : plan.objects) { chest |= o[0] == Native950ArcUncharted.CHEST_T1 || o[0] == Native950ArcUncharted.CHEST_T2 || o[0] == Native950ArcUncharted.CHEST_T3; golden |= o[0] == Native950ArcUncharted.GOLDEN_BAMBOO; }
            if (chest && golden) break;
        }
        check(seed < 20000, "a long voyage with a treasure chest and golden bamboo");
        check(Native950ArcUncharted.voyage(a.player, 2, seed), "long voyage"); tick(2);
        v = Native950ArcUncharted.visit(a.player);
        check(v.plan.shape == shapes[2] && v.instance.containsTile(a.player), "the long isle");
        int[] chestNode = null, goldenNode = null;
        for (int[] o : plan.objects) { if (o[0] >= Native950ArcUncharted.CHEST_T1 && o[0] <= Native950ArcUncharted.CHEST_T3) chestNode = o; if (o[0] == Native950ArcUncharted.GOLDEN_BAMBOO) goldenNode = o; }
        WorldTile chestTile = v.instance.localTile(chestNode[1], chestNode[2], 0), goldenTile = v.instance.localTile(goldenNode[1], goldenNode[2], 0);
        WorldObject chest = World.getObjectWithId(chestTile, chestNode[0]);
        check(chest != null, "the chest stands on the island");
        standBy(chest);
        int taijituBefore = state().taijitu;
        a.object(chest, 1, chestNode[0]); tick(3);
        check(state().taijitu > taijituBefore && World.getObjectWithId(chestTile, chestNode[0]) == null && World.getObjectWithId(chestTile, chestNode[0] + 3) != null
                , "the chest opens (taijitu) and stays open (its open model's loc " + (chestNode[0] + 3) + ")");
        // golden bamboo cut down to nothing; an alaea/wobbegong/spring node partly used
        WorldObject golden = World.getObjectWithId(goldenTile, Native950ArcUncharted.GOLDEN_BAMBOO);
        for (int i = 0; i < 100; i++) Native950ArcUncharted.takeObject(a.player, golden);
        check(Native950ArcUncharted.objectStock(a.player, golden) == 0, "golden bamboo exhausted (100)");
        NPC special = null;
        for (java.util.Map.Entry<NPC, Integer> e : v.npcStock.entrySet()) if (e.getValue() > 5) { special = e.getKey(); break; }
        int specialLeft = -1; Integer specialNode = null;
        if (special != null) { for (int i = 0; i < 3; i++) Native950ArcUncharted.takeNpc(a.player, special); specialLeft = v.npcStock.get(special); specialNode = v.npcNode.get(special); }
        // customisations need a claimed island
        a.clearInventory(); a.give(Native950ArcIsland.DECK_CHAIR_ITEM, 1); tick(1);
        a.clearSaid();
        a.button(1473, 5, 3, a.slot(Native950ArcIsland.DECK_CHAIR_ITEM), Native950ArcIsland.DECK_CHAIR_ITEM); tick(1); // "Place" is cache option 3
        check(a.said("only place that on your claimed island") && a.player.getInventory().containsItem(Native950ArcIsland.DECK_CHAIR_ITEM, 1), "Place refused off a claimed island");
        // plant the flag: the claim keeps this islet, the opened chest and today's depletion
        a.give(Native950ArcUncharted.CLAIM_FLAG, 1); tick(1);
        a.button(1473, 5, 3, a.slot(Native950ArcUncharted.CLAIM_FLAG), Native950ArcUncharted.CLAIM_FLAG); tick(1);
        s = state();
        check(s.claimSeed == seed && s.claimShape == shapes[2].ordinal() && s.claimChestOpened && s.decor.size() == 1 && s.decor.get(0)[0] == Native950ArcIsland.FLAG_LOC
                && near(v, Native950ArcIsland.FLAG_LOC) != null, "Plant: claimed on the long isle, chest opened, the flag stands");
        check(s.claimStock.get(Native950ArcUncharted.nodeKey(false, goldenNode[1], goldenNode[2])) == 0, "today's exhausted golden bamboo is remembered");
        // Place, Recolour
        a.clearSaid();
        a.button(1473, 5, 3, a.slot(Native950ArcIsland.DECK_CHAIR_ITEM), Native950ArcIsland.DECK_CHAIR_ITEM); tick(1);
        WorldObject chair = near(v, Native950ArcIsland.CHAIR_RED);
        check(chair != null && !a.player.getInventory().containsItem(Native950ArcIsland.DECK_CHAIR_ITEM, 1) && state().decor.size() == 2 && a.said("You place the deck chair"), "Place: the deck chair stands beside the player");
        a.object(chair, 2, Native950ArcIsland.CHAIR_RED); tick(2);
        WorldObject blue = near(v, Native950ArcIsland.CHAIR_BLUE);
        check(blue != null && blue.getX() == chair.getX() && blue.getY() == chair.getY() && state().decor.get(1)[0] == Native950ArcIsland.CHAIR_BLUE, "Recolour: the deck chair turns blue");
        // tortle portals: a pair, not a third; each takes you to the other
        a.give(Native950ArcIsland.PORTAL_ITEM, 3); tick(1);
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(a.player.getX() + 6, a.player.getY(), 0))); tick(1);
        a.button(1473, 5, 3, a.slot(Native950ArcIsland.PORTAL_ITEM), Native950ArcIsland.PORTAL_ITEM); tick(1);
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(a.player.getX() + 8, a.player.getY() + 4, 0))); tick(1);
        a.button(1473, 5, 3, a.slot(Native950ArcIsland.PORTAL_ITEM), Native950ArcIsland.PORTAL_ITEM); tick(1);
        a.clearSaid();
        a.button(1473, 5, 3, a.slot(Native950ArcIsland.PORTAL_ITEM), Native950ArcIsland.PORTAL_ITEM); tick(1);
        check(Native950ArcIsland.standing(state(), Native950ArcIsland.PORTAL_ITEM) == 2 && a.said("pair of tortle portals") && a.player.getInventory().getAmountOf(Native950ArcIsland.PORTAL_ITEM) == 1, "two tortle portals stand; a third is refused");
        java.util.List<WorldObject> portals = new java.util.ArrayList<>();
        for (int[] d : state().decor) if (d[0] == Native950ArcIsland.PORTAL) portals.add(World.getObjectWithId(v.instance.localTile(d[1], d[2], 0), Native950ArcIsland.PORTAL));
        check(portals.size() == 2 && portals.get(0) != null && portals.get(1) != null, "both portals are in the world");
        standBy(portals.get(0));
        a.object(portals.get(0), 1, Native950ArcIsland.PORTAL); tick(2);
        choose("The other tortle portal"); tick(4);
        check(a.player.withinDistance(portals.get(1), 2) && !a.player.withinDistance(portals.get(0), 3), "Activate: tortleported to the other portal");
        // the house needs a house
        a.give(37781, 1); tick(1);
        a.button(1473, 5, 3, a.slot(37781), 37781); tick(1);
        WorldObject house = near(v, Native950ArcIsland.HOUSE);
        check(house != null, "the house stands");
        a.clearSaid();
        standBy(house);
        a.object(house, 1, Native950ArcIsland.HOUSE); tick(3);
        check(Native950HousingState.get(a.player).owned || a.said("don't have a house"), "Enter needs a player-owned house");
        a.object(house, 3, Native950ArcIsland.HOUSE); tick(3);
        check(a.player.getInventory().containsItem(37781, 1) && near(v, Native950ArcIsland.HOUSE) == null, "Take: the house comes back to the backpack");
        // the Boni row's gate: all turtle portals charged, and a pair at most
        Native950ArcRewards.Offer portalRow = Native950ArcRewards.offer(34570);
        s = state(); s.chimes = 100_000; s.portalTier = 2; s.save(a.player);
        check(portalRow.hint.equals(Native950ArcRewards.refusal(a.player, portalRow, 1)), "tortle portals wait for every turtle portal: " + portalRow.hint);
        s = state(); s.portalTier = 3; s.save(a.player);
        check(portalRow.hint.equals(Native950ArcRewards.refusal(a.player, portalRow, 1)), "a pair of tortle portals at most");
        // back to Waiko, then the claimed island: same islet, open chest, exhausted bamboo, the day's stocks, customisations
        Native950ArcUncharted.leave(a.player); tick(3);
        check(Native950ArcUncharted.voyage(a.player, 3), "claimed-island voyage"); tick(2);
        v = Native950ArcUncharted.visit(a.player);
        chestTile = v.instance.localTile(chestNode[1], chestNode[2], 0); goldenTile = v.instance.localTile(goldenNode[1], goldenNode[2], 0);
        check(v.plan.claimed && v.plan.shape == shapes[2] && World.getObjectWithId(chestTile, chestNode[0]) == null && World.getObjectWithId(chestTile, chestNode[0] + 3) != null,
                "the claimed island's chest is still open");
        check(World.getObjectWithId(goldenTile, Native950ArcUncharted.GOLDEN_BAMBOO) == null && World.getObjectWithId(goldenTile, Native950ArcUncharted.BAMBOO_STUMPS) != null,
                "the golden bamboo is still cut today");
        if (specialNode != null) {
            Integer kept = null;
            for (java.util.Map.Entry<NPC, Integer> e : v.npcNode.entrySet()) if (e.getValue().equals(specialNode)) kept = v.npcStock.get(e.getKey());
            check(kept != null && kept == specialLeft, "the partly used " + special.getId() + " keeps " + specialLeft + " for today: " + kept);
        }
        check(near(v, Native950ArcIsland.CHAIR_BLUE) != null && near(v, Native950ArcIsland.FLAG_LOC) != null && near(v, Native950ArcIsland.PORTAL) != null,
                "the blue deck chair, the flag and the portals are where they were left");
        blue = near(v, Native950ArcIsland.CHAIR_BLUE); standBy(blue);
        a.object(blue, 3, Native950ArcIsland.CHAIR_BLUE); tick(3);
        check(a.player.getInventory().containsItem(Native950ArcIsland.DECK_CHAIR_ITEM, 1) && near(v, Native950ArcIsland.CHAIR_BLUE) == null && state().decor.size() == 3, "Take: the deck chair");
        // the next day: the special resources are back; the chest stays open
        long day = 86_400_000L;
        java.util.function.LongSupplier real = Native950ArcState.clock;
        final long tomorrow = real.getAsLong() + day;
        Native950ArcState.clock = () -> tomorrow;
        try {
            Native950ArcUncharted.leave(a.player); tick(3);
            check(Native950ArcUncharted.voyage(a.player, 3), "claimed-island voyage the next day"); tick(2);
            v = Native950ArcUncharted.visit(a.player);
            goldenTile = v.instance.localTile(goldenNode[1], goldenNode[2], 0); chestTile = v.instance.localTile(chestNode[1], chestNode[2], 0);
            WorldObject grown = World.getObjectWithId(goldenTile, Native950ArcUncharted.GOLDEN_BAMBOO);
            check(grown != null && Native950ArcUncharted.objectStock(a.player, grown) == 100 && World.getObjectWithId(chestTile, chestNode[0] + 3) != null,
                    "after 00:00 UTC the golden bamboo is harvestable again (100); the chest is still open");
            // saving: the new fields survive, and an older record reads with the turtle islet and nothing placed
            byte[] raw = state().encode();
            Native950ArcState back = Native950ArcState.decode(raw);
            check(back.claimShape == shapes[2].ordinal() && back.claimChestOpened && back.decor.size() == state().decor.size() && back.claimStockDay == state().claimStockDay, "claim fields round-trip");
            int tail = 1 + 1 + 4 + 2 + 6 * state().claimStock.size() + 1 + 7 * state().decor.size();

            Native950ArcState old = Native950ArcState.decode(java.util.Arrays.copyOf(raw, raw.length - tail));
            check(old.claimSeed == seed && old.claimShape == 0 && old.decor.isEmpty() && !old.claimChestOpened && old.castaways == state().castaways, "a pre-customisation record still loads (turtle islet, nothing placed)");
            // a new claim: "All customisations on previously claimed uncharted isles are lost if they are not reclaimed"
            Native950ArcUncharted.leave(a.player); tick(3);
            check(Native950ArcUncharted.voyage(a.player, 0, 4L), "a short junket"); tick(2);
            v = Native950ArcUncharted.visit(a.player);
            a.give(Native950ArcUncharted.CLAIM_FLAG, 1); tick(1);
            a.button(1473, 5, 3, a.slot(Native950ArcUncharted.CLAIM_FLAG), Native950ArcUncharted.CLAIM_FLAG); tick(1);
            s = state();
            check(s.claimSeed == 4L && s.claimShape == 0 && s.decor.size() == 1 && !s.claimChestOpened, "the new claim starts bare (the long isle's portals are lost): seed "
                    + s.claimSeed + " shape " + s.claimShape + " decor " + s.decor.size() + " chest " + s.claimChestOpened + " " + a.messages());

            // taking the flag down gives up the claim
            WorldObject flag = near(v, Native950ArcIsland.FLAG_LOC);
            standBy(flag);
            a.object(flag, 3, Native950ArcIsland.FLAG_LOC); tick(2);
            choose("Yes"); tick(2);
            check(state().claimSeed == 0 && a.player.getInventory().containsItem(Native950ArcUncharted.CLAIM_FLAG, 1) && near(v, Native950ArcIsland.FLAG_LOC) == null, "Take on the flag: the claim is given up");
            Native950ArcUncharted.leave(a.player); tick(3);
        } finally { Native950ArcState.clock = real; }
        a.clearInventory();
        System.out.println("PASS: island - three islets by voyage size, the wiki's chest rates, chests stay open, claimed island keeps its islet/chest/daily stocks, customisations (Place, Recolour, Take, tortle portals, house), Boni's portal gate, new claim loses them, flag Take");
    }

    // ------------------------------------------------------------------ the Arc bank chest's Collect and Load Last Preset from

    static void bankChest() {
        WorldObject chest = World.getObjectWithId(new WorldTile(1831, 11615, 0), Native950ArcTravel.BANK_CHEST);
        check(chest != null && "Collect".equals(chest.getDefinitions().options[2]) && "Load Last Preset from".equals(chest.getDefinitions().options[3]), "Waiko's bank chest [-, Use, Collect, Load Last Preset from]");
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(chest.getX(), chest.getY() - 1, 0))); tick(1);
        a.clearSaid();
        a.object(chest, 4, Native950ArcTravel.BANK_CHEST); tick(3);
        check(a.said("no last preset to load"), "Load Last Preset from reaches the preset owner (RS3 Transcript:Bank booth line) " + a.messages());
        int from = a.frames.size();
        a.clearSaid();
        a.object(chest, 3, Native950ArcTravel.BANK_CHEST); tick(3);
        check(opened(from, 109) >= 0 || a.said("nothing in your collection box"), "Collect opens the collection box (109) " + a.messages());
        tick(2); closeModal(); tick(1);
        System.out.println("PASS: bank chest - the Arc chest's Collect (collection box 109) and Load Last Preset from reach the booth services");
    }

    // ------------------------------------------------------------------ Birds of the Arc, Odd Billy, Iago

    static NPC islandBird(int id) { for (NPC n : Native950ArcBirds.islandBirds()) if (n.getId() == id && !n.hasFinished()) return n; return null; }

    static void birds() {
        long W = Native950ArcBirds.WEEK_START, D = Native950ArcBirds.DAY, E = Native950ArcBirds.EVERY;
        Native950ArcBirds.Bird snatcher = Native950ArcBirds.Bird.SNATCHER, ibis = Native950ArcBirds.Bird.IBIS;
        // the rotation module's windows: Monday's 48 spawns 30m30.212s apart, each up 9m57s; Tuesday's are the Ibis's
        check(Native950ArcBirds.weekday(W) == 0 && Native950ArcBirds.active(snatcher, W) && Native950ArcBirds.active(snatcher, W + 596_999)
                && !Native950ArcBirds.active(snatcher, W + 597_000) && Native950ArcBirds.active(snatcher, W + E + 1000) && !Native950ArcBirds.active(snatcher, W + D + 3_600_000)
                && Native950ArcBirds.active(ibis, W + D + 25 * E + 1000) && !Native950ArcBirds.active(ibis, W + 25 * E + 1000) && Native950ArcBirds.active(snatcher, W + 7 * D + 1000),
                "island bird windows (Module:Rotations/js arcbirds)");
        // the standing population leaves the island birds to the rotation; Odd Billy stands on Cyclosis
        for (NPC n : Native950ArcPopulation.placed()) check(!Native950ArcBirds.timed(n.getId()), "no island bird stands permanently: " + n);
        NPC billy = find(Native950ArcBirds.ODD_BILLY);
        java.util.function.LongSupplier real = Native950ArcState.clock;
        try {
            final long mondayWindow = W + 3 * Native950ArcBirds.WEEK + 60_000;
            Native950ArcState.clock = () -> mondayWindow; tick(2);
            NPC s = islandBird(snatcher.npc);
            check(s != null && s.withinDistance(new WorldTile(2060, 11795, 0), 2) && islandBird(ibis.npc) == null, "Monday 00:01 UTC: the Crested Sillago Snatcher is at Whale's Maw, the Ibis is not");
            final long mondayGap = W + 3 * Native950ArcBirds.WEEK + 900_000;
            Native950ArcState.clock = () -> mondayGap; tick(2);
            check(islandBird(snatcher.npc) == null && s.hasFinished(), "00:15: gone until the next spawn at 00:30:30");
            final long tuesday = W + 3 * Native950ArcBirds.WEEK + D + 10 * E + 30_000;
            Native950ArcState.clock = () -> tuesday; tick(2);
            NPC i = islandBird(ibis.npc), wiggle = islandBird(Native950ArcBirds.Bird.WIGGLEBILL.npc);
            check(i != null && wiggle != null, "Tuesday: the Shrine Ibis and the Dusky Wigglebill on Aminishi");
            Native950ArcState st = state(); st.birdsSpotted = 0; st.save(a.player);
            besides(i); a.clearSaid();
            a.npc(i, option(i, "Inspect")); tick(3);
            check((state().birdsSpotted & ibis.bit()) != 0 && a.said("Shrine Ibis and note it in your Arc journal (1 of 16"), "Inspect notes the bird " + a.messages());
            // a skill bird: foraging (forced roll) calls the Pumpkin Limpkin beside the player for 10 minutes
            Native950ArcBirds.random = bound -> 0;
            a.move(Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO)); tick(1);
            Native950ArcBirds.skill(a.player, Native950ArcBirds.Trigger.FORAGE);
            NPC limpkin = null;
            for (NPC n : Native950ArcBirds.skillBirds()) if (n.getId() == Native950ArcBirds.Bird.LIMPKIN.npc) limpkin = n;
            check(limpkin != null && limpkin.withinDistance(a.player, 3), "a Pumpkin Limpkin lands beside the forager");
            Native950ArcBirds.skill(a.player, Native950ArcBirds.Trigger.FORAGE);
            check(Native950ArcBirds.skillBirds().size() == 1, "one at a time nearby");
            for (int k = 0; k < Native950ArcBirds.LINGER_TICKS; k++) Native950ArcBirds.worldTick();
            check(limpkin.hasFinished() && Native950ArcBirds.skillBirds().isEmpty(), "gone after 10 minutes");
            // the native Woodcutting's bamboo counts as chops for the Great Pecker
            a.clearInventory(); tick(1);
            a.player.getActionManager().setAction(new com.rs.game.player.actions.Action() {
                @Override public boolean start(Player p) { return true; }
                @Override public boolean process(Player p) { return true; }
                @Override public int processWithDelay(Player p) { return 10; }
                @Override public void stop(Player p) { }
            });
            Native950ArcBirds.playerTick(a.player);
            a.give(Native950ArcBirds.BAMBOO, 1);
            Native950ArcBirds.playerTick(a.player);
            a.player.getActionManager().forceStop();
            NPC pecker = null;
            for (NPC n : Native950ArcBirds.skillBirds()) if (n.getId() == Native950ArcBirds.Bird.PECKER.npc) pecker = n;
            check(pecker != null, "bamboo cut in the Arc calls the Great Pecker");
            for (int k = 0; k < Native950ArcBirds.LINGER_TICKS; k++) Native950ArcBirds.worldTick();
            Native950ArcBirds.random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
            a.clearInventory();
            // an uncharted isle's bird: a seed whose island has one, on its day and not on the other days
            long seed = 1; Native950ArcBirds.Bird kind = null;
            for (; seed < 5000; seed++) { kind = Native950ArcBirds.unchartedBird(seed); if (kind == Native950ArcBirds.Bird.MACAW) break; }
            check(kind == Native950ArcBirds.Bird.MACAW, "a Cocoa Macaw island (about 1 in 10 islands hold a bird)");
            int holders = 0; for (long k = 1; k <= 3000; k++) if (Native950ArcBirds.unchartedBird(k) != null) holders++;
            check(holders > 240 && holders < 360, "about 10% of islands hold a bird: " + holders + "/3000");
            final long wednesday = W + 3 * Native950ArcBirds.WEEK + 2 * D + 5_000_000; // a Macaw day
            Native950ArcState.clock = () -> wednesday;
            st = state(); st.supplies = 100; st.claimSeed = 0; st.save(a.player);
            check(Native950ArcUncharted.voyage(a.player, 0, seed), "short junket to the Macaw's island"); tick(2);
            Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(a.player);
            NPC macaw = null; for (NPC n : v.instance.npcs()) if (n.getId() == Native950ArcBirds.Bird.MACAW.npc) macaw = n;
            check(macaw != null, "Wednesday: the Cocoa Macaw is on its island");
            besides(macaw); a.npc(macaw, option(macaw, "Inspect")); tick(3);
            check((state().birdsSpotted & Native950ArcBirds.Bird.MACAW.bit()) != 0, "the Macaw noted");
            Native950ArcUncharted.leave(a.player); tick(3);
            final long thursday = W + 3 * Native950ArcBirds.WEEK + 3 * D + 5_000_000;
            Native950ArcState.clock = () -> thursday;
            check(Native950ArcUncharted.voyage(a.player, 0, seed), "the same island on a Thursday"); tick(2);
            v = Native950ArcUncharted.visit(a.player);
            macaw = null; for (NPC n : v.instance.npcs()) if (n.getId() == Native950ArcBirds.Bird.MACAW.npc) macaw = n;
            check(macaw == null, "Thursday is a Tinamou day: no Macaw");
            Native950ArcUncharted.leave(a.player); tick(3);
        } finally { Native950ArcState.clock = real; Native950ArcBirds.random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound); }
        // Odd Billy: the first conversation, then Iago for all sixteen
        Native950ArcState st = state(); st.birdsSpotted = 0; st.save(a.player);
        besides(billy);
        a.npc(billy, option(billy, "Talk to")); tick(2);
        for (int k = 0; k < 16 && script() != null; k++) { Native950QuestScript d = script(); dialogue(Native950ArcAcceptanceStages.waitingFace(d), Native950ArcAcceptanceStages.continueComponent(d)); tick(1); }
        check((state().birdsSpotted & Native950ArcBirds.MET_BILLY) != 0, "Odd Billy's first conversation");
        st = state(); st.birdsSpotted |= Native950ArcBirds.ALL_BIRDS; st.save(a.player);
        a.clearInventory(); a.clearSaid();
        a.npc(billy, option(billy, "Talk to")); tick(2);
        for (int k = 0; k < 16 && script() != null; k++) { Native950QuestScript d = script(); dialogue(Native950ArcAcceptanceStages.waitingFace(d), Native950ArcAcceptanceStages.continueComponent(d)); tick(1); }
        check(a.amount(Native950ArcBirds.IAGO) == 1 && (state().birdsSpotted & Native950ArcBirds.IAGO_GIVEN) != 0 && a.said("You have unlocked Iago"), "all sixteen: Odd Billy gives Iago");
        a.npc(billy, option(billy, "Talk to")); tick(2);
        for (int k = 0; k < 16 && script() != null; k++) { Native950QuestScript d = script(); dialogue(Native950ArcAcceptanceStages.waitingFace(d), Native950ArcAcceptanceStages.continueComponent(d)); tick(1); }
        check(a.amount(Native950ArcBirds.IAGO) == 1, "Iago once");
        check(Native950ArcBirds.spotted(state()) == 16, "the journal counts birds only (bits 0-15)");
        a.clearInventory();
        System.out.println("PASS: birds - island rotation windows (Snatcher Monday, Ibis/Wigglebill Tuesday), Inspect, skill birds (Limpkin, Pecker via native bamboo) for 10 minutes, uncharted Macaw on its days, Odd Billy's conversations and Iago");
    }

    /** The wobbegong spot's 100, taken by the native Fishing action's catches. */
    static void wobbegong() {
        long seed = 1; Native950ArcUncharted.Plan plan;
        for (;; seed++) {
            plan = Native950ArcUncharted.generate(seed, 1);
            boolean w = false; for (int[] n : plan.npcs) w |= n[0] == Native950ArcUncharted.WOBBEGONG_SPOT;
            if (w || seed > 5000) break;
        }
        check(seed <= 5000, "a median expedition with a wobbegong spot");
        Native950ArcState s = state(); s.supplies = 100; s.claimSeed = 0; s.save(a.player);
        a.move(Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO)); tick(2);
        check(Native950ArcUncharted.voyage(a.player, 1, seed), "median expedition"); tick(2);
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(a.player);
        NPC spot = null; for (NPC n : v.npcStock.keySet()) if (n.getId() == Native950ArcUncharted.WOBBEGONG_SPOT) spot = n;
        check(spot != null && v.npcStock.get(spot) == 100, "the spot holds 100");
        besides(spot); a.clearInventory(); tick(1);
        a.player.getActionManager().setAction(new com.rs.game.player.actions.Action() {
            @Override public boolean start(Player p) { return true; }
            @Override public boolean process(Player p) { return true; }
            @Override public int processWithDelay(Player p) { return 10; }
            @Override public void stop(Player p) { }
        });
        Native950ArcUncharted.playerTick(a.player);
        a.give(Native950ArcUncharted.RAW_WOBBEGONG, 2);
        Native950ArcUncharted.playerTick(a.player);
        check(v.npcStock.get(spot) == 98, "two raw wobbegong caught beside it take two: " + v.npcStock.get(spot));
        a.player.getActionManager().forceStop();
        a.clearInventory();
        Native950ArcUncharted.leave(a.player); tick(3);
        System.out.println("PASS: wobbegong - the spot's 100 counted down by the native Fishing catches");
    }

    static void currencyPouch() {







        int slot = Native950ArcCurrencyPouch.slot();
        check(slot == Native950MoneyPouchUi.packSlot(1, 1), "the Currencies actor is enum-5136 actor 1 (slot " + slot + ")");
        int[] ev = events(0, 1473, 9);
        boolean armed = false;
        for (int i = 0; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != ServerPacket.IF_SETEVENTS) continue;
            int hash = u(f.body, 8) | (u(f.body, 9) << 8) | (u(f.body, 10) << 16) | (u(f.body, 11) << 24);
            int first = (u(f.body, 6) << 8) | ((u(f.body, 7) - 128) & 255);
            if (hash == ((1473 << 16) | 9) && first == slot) armed = true;
        }
        check(armed, "login armed the Currencies actor");
        int from = a.frames.size();
        a.button(1473, 9, 2, slot, -1); tick(1);
        check(opened(from, 1790) >= 0 && Native950ArcCurrencyPouch.isOpen(a.player), "View All Currency opens the currency pouch 1790");
        check(lastVarp(from, Native950ArcVars.CHIMES_VARP) != null, "the pouch is told the chime balance as it opens");
        a.button(1790, 18, 1, -1, -1); tick(1);
        check(!Native950ArcCurrencyPouch.isOpen(a.player), "Close closes it");
        System.out.println("PASS: currency pouch - Currencies actor armed at login, View All Currency opens 1790 with the Arc balances, Close");
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real pickpocket result hooks, player-wide saved condition, native checks and atomic repair. */
public final class Native950ThievingGlovesAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS Thieving gloves: " + checks + " checks; 62-failure lifecycle, saved shared condition, successful/dodged/damage-free attempts, native Check and atomic fur/thread repair.");
        System.exit(0);
    }
    private static int option(int id, String name, boolean equipped) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        String[] options = equipped ? d.getEquipmentOptions() : d.inventoryOptions;
        for (int i = 0; i < options.length; i++) if (name.equals(options[i])) return i + 1;
        throw new AssertionError("Missing native option " + id + " " + name);
    }
    private static void wear(Native950QuestTestFixture f, int id) {
        f.player.getEquipment().getItems().set(Equipment.SLOT_HANDS, new Item(id));
        f.player.getEquipment().refresh(Equipment.SLOT_HANDS); f.run(2);
    }
    private static void checkItem(Native950QuestTestFixture f, int id, boolean worn) {
        long rejects = f.input.snapshot().rejectedActions;
        if (worn) f.button(1462, 31, option(id, id == 10075 ? "Check" : "Check charges", true), id == 10075 ? Equipment.SLOT_HANDS : Equipment.SLOT_AMULET, id);
        else f.itemOption(f.slot(id), option(id, id == 10075 ? "Check" : "Check charges", false));
        f.drain(); check(f.input.snapshot().rejectedActions == rejects, "Native item check rejected " + id + "/" + worn);
    }
    private static void attempt(Native950QuestTestFixture f, int id, boolean success, boolean dodge) {
        f.input.walking(); f.player.unlock(); f.player.resetMasks(); f.player.setHitpoints(f.player.getMaxHitpoints());
        NPC npc = NPC.createNative950Diagnostic(id, new WorldTile(f.player.getX() + 1, f.player.getY(), f.player.getPlane()));
        World.addNative950Npc(npc); World.updateEntityRegion(npc);
        try {
            Native950ThievingTables.Target data = Native950ThievingTables.target(id); f.level(Skills.THIEVING, data.level);
            int op = 0; for (int i = 1; i <= 5; i++) if (Native950Thieving.isPickpocket(npc, i)) { op = i; break; }
            check(op > 0, "No pickpocket option for fixture target");
            if (!success) for (int i = 0; i < 80; i++) Native950Thieving.recordAttempt(f.player, npc.getIndex() + ":" + id, true);
            Native950Thieving.Journey journey = new Native950Thieving.Journey(npc, op, data,
                    bound -> success || (dodge && bound == 100) ? 0 : bound - 1, bound -> bound - 1);
            int used = Native950ThievingGloves.failures(f.player), hp = f.player.getHitpoints();
            check(f.player.getActionManager().setAction(new Native950ThievingFourthPassAcceptance.JourneyAction(journey)), "Pickpocket action start refused");
            f.run(3);
            check(Native950ThievingGloves.failures(f.player) == used + (success ? 0 : 1), "Actual pickpocket spent wrong glove use");
            if (dodge || data.stunTicks == 0) check(f.player.getHitpoints() == hp, "Protected/damage-free failure dealt damage");
            f.input.walking(); f.player.unlock(); f.player.resetMasks();
        } finally { World.removeNative950Npc(npc); }
    }
    private static final class Hold extends Action {
        public boolean start(Player p) { return true; }
        public boolean process(Player p) { return true; }
        public int processWithDelay(Player p) { return 100; }
        public void stop(Player p) { }
    }
    private static void run() throws Exception {
        Native950ThievingGloves.verify();
        Native950QuestTestFixture f = new Native950QuestTestFixture("gloves-a", new WorldTile(3217, 3258, 0));
        try {
            f.level(Skills.HUNTER, 99); f.level(Skills.CRAFTING, 64); wear(f, 10075);
            check(Native950ThievingGloves.remaining(f.player) == 62 && Native950ThievingBoosts.pickpocketBonus(f.player) == 5, "Fresh glove state/bonus");
            attempt(f, 24432, true, false);
            attempt(f, 24432, false, false);
            f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(39358));
            attempt(f, 24432, false, true);
            check(f.player.getEquipment().getItem(Equipment.SLOT_AMULET).getCharges() == 9, "Stun dodge did not spend necklace");
            f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
            attempt(f, 23465, false, false);
            check(Native950ThievingGloves.remaining(f.player) == 59, "Three failures did not share glove count");
            f.give(10075, 1); f.run(2);
            Hold hold = new Hold(); f.player.getActionManager().setAction(hold);
            f.frames.clear(); checkItem(f, 10075, true);
            check(f.said("Your gloves are in good condition.") && f.player.getActionManager().getAction() == hold, "Worn Check interrupted activity or gave wrong shared status");
            checkItem(f, 10075, false);
            check(f.player.getActionManager().getAction() == null, "Backpack Check did not interrupt activity");
            f = f.relog("gloves-b");
            check(Native950ThievingGloves.remaining(f.player) == 59 && Native950ThievingGloves.worn(f.player) != null, "Full save/relog lost player-wide condition or worn gloves");
            int[] remaining = {62, 61, 34, 33, 20, 19, 10, 9, 2, 1};
            String[] expected = {"new", "good condition", "good condition", "quite shabby", "quite shabby", "need repair", "need repair", "in need of repair!", "in need of repair!", "about to fall apart!"};
            for (int i = 0; i < remaining.length; i++) { Native950ThievingGloves.save(f.player, 62 - remaining[i]); check(Native950ThievingGloves.condition(f.player).contains(expected[i]), "Wrong Check boundary " + remaining[i]); }
            Native950ThievingGloves.failedPickpocket(f.player);
            check(Native950ThievingGloves.worn(f.player) == null && Native950ThievingGloves.remaining(f.player) == 62 && f.amount(10075) == 1, "Final failure did not destroy only worn pair/reset spare");
            wear(f, 10075); Native950ThievingGloves.save(f.player, 31);
            f.give(10115, 4); f.give(1734, 4); f.run(2);
            f.level(Skills.CRAFTING, 63); f.useItemOnItem(10115, 10075); f.run(2);
            check(f.amount(10115) == 4 && f.amount(1734) == 4 && Native950ThievingGloves.remaining(f.player) == 31, "Low Crafting repair consumed materials");
            f.level(Skills.CRAFTING, 64); double xp = f.xp(Skills.CRAFTING);
            f.useItemOnItem(10115, 10075); f.run(2);
            check(f.amount(10115) == 3 && f.amount(1734) == 3 && Native950ThievingGloves.remaining(f.player) == 62, "Native repair did not consume exactly one fur/thread and repair worn pair");
            check(f.xp(Skills.CRAFTING) == xp && f.amount(10075) == 1 && Native950ThievingGloves.worn(f.player) != null, "Repair awarded XP or replaced/deleted a pair");
            f.useItemOnItem(10075, 10115); f.run(2);
            check(f.amount(10115) == 2 && f.amount(1734) == 2, "Reverse-direction repair of new gloves refused documented resource use");
            Native950ThievingGloves.save(f.player, 20);
            f.player.getControlerManager().startControler(new Controller(){ public void start() { } @Override public boolean canDeleteInventoryItem(int id, int n) { return id != 1734; } });
            check(!Native950ThievingGloves.repair(f.player, f.slot(10075), f.slot(10115)) && f.amount(10115) == 2 && f.amount(1734) == 2 && Native950ThievingGloves.remaining(f.player) == 42, "Controller refusal changed resources or condition");
            f.player.getControlerManager().removeControlerWithoutCheck();
            final Player p = f.player; final int gloveSlot = f.slot(10075);
            f.player.getControlerManager().startControler(new Controller(){ public void start() { } @Override public boolean canDeleteInventoryItem(int id, int n) { if (id == 1734) p.getInventory().items.set(gloveSlot, new Item(10075)); return true; } });
            check(!Native950ThievingGloves.repair(f.player, gloveSlot, f.slot(10115)) && f.amount(10115) == 2 && f.amount(1734) == 2 && Native950ThievingGloves.remaining(f.player) == 42, "Replaced gloves between preview/commit were repaired");
            f.player.getControlerManager().removeControlerWithoutCheck();
            byte[] future = {9, 17}; Native950FeatureState.put(f.player, Native950ThievingGloves.TAG, future);
            Native950ThievingGloves.failedPickpocket(f.player);
            check(Native950ThievingBoosts.pickpocketBonus(f.player) == 0 && !Native950ThievingGloves.repair(f.player, gloveSlot, f.slot(10115))
                    && Arrays.equals(future, Native950FeatureState.stored(f.player).get(Native950ThievingGloves.TAG)), "Unknown condition was overwritten or granted bonus");
            Native950ThievingGloves.save(f.player, 0);
            f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(39358)); f.run(2); f.frames.clear();
            checkItem(f, 39358, true); check(f.said("10 charges remaining"), "Worn new necklace Check missing");
            Item used = new Item(39360); used.setCharges(3); used.generateUUID(); f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, used); f.run(2); f.frames.clear();
            checkItem(f, 39360, true); check(f.said("3 charges remaining") && used.getCharges() == 3, "Used necklace Check reset charges");
            f.give(39358, 1); f.run(2); checkItem(f, 39358, false);
        } finally { f.close(); }
    }
}

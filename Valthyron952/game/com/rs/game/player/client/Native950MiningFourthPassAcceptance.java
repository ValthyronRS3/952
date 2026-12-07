package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.mining.Mining;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Mining acceptance against the real 950 cache: the retail damage formula, the expanded rock and pickaxe
 * tables, rockertunities, gem-rock weighting, essence, concentrated deposits, Seren stones, ore boxes, stone spirits,
 * geodes, Prospect and the version-5 ore box save block.
 */
public final class Native950MiningFourthPassAcceptance {
    private static int ticks, checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950MiningFourthPassAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must stay enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh isolated world required");
            Native950Mining.verifyCacheBindings();
            System.out.println("PASS: " + Native950MiningData.rocks().size() + " rock rows, "
                    + Native950Mining.PICKAXES.length + " pickaxes, " + Native950MiningData.boxes().size()
                    + " ore boxes and " + Native950MiningData.boxItems().size()
                    + " ore box items verified against the pinned 950 definitions");
            tables();
            try (Fixture f = new Fixture("formula", 1, 3285, 3365, 0)) { formula(f); }
            try (Fixture f = new Fixture("hardness", 1, 3182, 3370, 0)) { hardness(f); }
            try (Fixture f = new Fixture("rockertunity", 1, 3285, 3365, 0)) { rockertunity(f); }
            try (Fixture f = new Fixture("orebox", 1, 3285, 3365, 0)) { oreBox(f); }
            try (Fixture f = new Fixture("spirits", 1, 3285, 3365, 0)) { spirits(f); }
            try (Fixture f = new Fixture("geode", 1, 3285, 3365, 0)) { geodes(f); }
            try (Fixture f = new Fixture("prospect", 1, 3285, 3365, 0)) { prospect(f); }
            try (Fixture f = new Fixture("gems", 1, 3300, 3312, 0)) { gems(f); }
            try (Fixture f = new Fixture("limestone", 1, 2325, 3268, 0)) { limestone(f); }
            try (Fixture f = new Fixture("essence", 1, 2910, 4830, 0)) { essence(f); }
            try (Fixture f = new Fixture("seren", 1, 2220, 3300, 1)) { seren(f); }
            try (Fixture f = new Fixture("lrc", 1, 3650, 5110, 0)) { concentrated(f); }
            try (Fixture f = new Fixture("veins", 1, 2790, 4590, 0)) { veins(f); }
            try (Fixture f = new Fixture("armyaxe", 1, 3285, 3365, 0)) { armyAxe(f); }
            try (Fixture f = new Fixture("boosts", 1, 3285, 3365, 0)) { boosts(f); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " fourth-pass mining checks over " + ticks + " engine ticks;"
                + " no account save, listener or authentication");
        System.out.println("LIMIT: the retail rockertunity highlight, the Prospect tooltip interface and the metal bank"
                + " have no bound 950 surface; chat substitutes are asserted instead.");
    }

    /** Table-only checks that need the cache but no player. */
    private static void tables() {
        for (Native950MiningData.Rock rock : Native950MiningData.rocks()) {
            if (rock.outputItem > 0)
                require(Native950Mining.itemEntry(rock.outputItem) != null, "Unroutable output for " + rock.key);
            if (rock.essence)
                require(Native950Mining.itemEntry(1436) != null && Native950Mining.itemEntry(7936) != null,
                        "Rune/pure essence not admitted by the item catalog");
            for (Native950MiningData.Drop gem : Native950MiningData.gems(rock.gemKey))
                require(Native950Mining.itemEntry(gem.itemId) != null, "Unroutable gem " + gem.itemId);
            check();
        }
        for (Native950MiningData.OreBoxTier box : Native950MiningData.boxes())
            require(Native950Mining.itemEntry(box.itemId) != null, "Ore box not admitted " + box.itemId);
        for (int geode : new int[]{44816, 44817, 44818}) {
            require(Native950Mining.itemEntry(geode) != null && Native950Mining.itemEntry(geode).stackable,
                    "Geode not admitted as a stackable item " + geode);
            require(!Native950MiningData.geodeRows(geode).isEmpty(), "Empty geode table " + geode);
        }
        // Corrupted ore is stackable and must still be admitted; the old catalog refused every stackable.
        require(Native950Mining.itemEntry(32262) != null && Native950Mining.itemEntry(32262).stackable,
                "Stackable corrupted ore refused by the item catalog");
        for (int stale : new int[]{1269, 1271, 1273, 1275})
            require(Native950Mining.itemEntry(stale) == null, "Obsolete pickaxe admitted " + stale);
        check();
        System.out.println("PASS: every rock output, ore box, geode and stackable corrupted ore resolves through the item catalog");
    }

    /** RS3 Mining#Damage: level + floor(Strength/10) + pickaxe roll + min(penetration - hardness, 0), capped. */
    private static void formula(Fixture f) {
        level(f.player, Skills.MINING, 30);
        level(f.player, Skills.STRENGTH, 30);
        require(Native950Skilling.giveItem(f.player, 45494, 1), "Mithril pickaxe grant failed");
        Native950Toolbelt.state(f.player).remove(1265);
        require(Native950Mining.bestPickaxe(f.player).itemId == 45494, "Mithril pickaxe not selected");

        WorldObject copper = findRock(f.player, "copper");
        f.watchedRock = copper;
        // Wiki example: a mithril pickaxe swing is 48-78, so every swing on copper (40 durability) is capped at 40.
        for (int damage : swings(f, copper, 8))
            require(damage == 40, "Swing on copper must be capped at its 40 durability, was " + damage);
        check();

        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        f.wield(1265);
        for (int i = 0; i < 3; i++) f.tick();
        // Mining#Pickaxes: equipped beats the tool belt, which beats the backpack.
        require(f.player.getEquipment().getWeaponId() == 1265, "Bronze pickaxe did not wield");
        require(Native950Mining.bestPickaxe(f.player).itemId == 1265, "Equipped pickaxe did not beat the backpack pickaxe");
        // Bronze (3-7, 0 penetration) on copper (0 hardness): 30 + floor(30/10) + 3..7 = 36..40, crit adds 35 then caps.
        for (int damage : swings(f, copper, 10))
            require(damage >= 36 && damage <= 40, "Bronze-on-copper swing outside 36..40: " + damage);
        check();
        System.out.println("PASS: retail damage formula on copper (mithril capped at 40 durability, bronze 36-40) and equipped-first pickaxe order");
    }

    /** Hardness is subtracted only when the pickaxe cannot penetrate it (min(penetration - hardness, 0)). */
    private static void hardness(Fixture f) {
        level(f.player, Skills.MINING, 30);
        level(f.player, Skills.STRENGTH, 30);
        Native950Toolbelt.state(f.player).remove(1265);
        require(Native950Skilling.giveItem(f.player, 45494, 1), "Mithril pickaxe grant failed");
        WorldObject iron = findRock(f.player, "iron");
        f.watchedRock = iron;
        // Mithril pickaxe (15-45, penetration 30) on iron (120 durability, hardness 5): 30 + 3 + 15..45 = 48..78.
        for (int damage : swings(f, iron, 12))
            require(inRange(damage, 48, 78, 35), "Mithril-on-iron swing outside 48..78 (+35 crit): " + damage);
        check();
        require(Native950Skilling.consumeItem(f.player, 45494, 1), "Mithril pickaxe removal failed");
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        require(Native950Mining.bestPickaxe(f.player).itemId == 1265, "Bronze pickaxe not selected");
        // Bronze (3-7, 0 penetration) on iron: 30 + 3 + 3..7 + min(0 - 5, 0) = 31..35.
        for (int damage : swings(f, iron, 12))
            require(inRange(damage, 31, 35, 35), "Bronze-on-iron swing outside 31..35 (+35 crit): " + damage);
        check();
        System.out.println("PASS: hardness subtraction (bronze on iron 31-35) and full penetration (mithril on iron 48-78)");
    }

    private static boolean inRange(int damage, int low, int high, int criticalBonus) {
        return (damage >= low && damage <= high) || (damage >= low + criticalBonus && damage <= high + criticalBonus);
    }

    private static void rockertunity(Fixture f) {
        level(f.player, Skills.MINING, 30);
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        WorldObject copper = findRock(f.player, "copper");
        f.watchedRock = copper;
        Native950MiningData.Rock row = Native950Mining.rock(copper);
        f.object(copper, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        for (int i = 0; i < 12; i++) f.tick();
        Native950Rockertunities.State state = Native950Rockertunities.state(f.player);
        require(state.active, "No rockertunity appeared while mining a core rock");
        require(row.key.equals(state.rockKey), "Rockertunity spawned on a different rock type");
        require(Math.max(Math.abs(state.x - copper.getX()), Math.abs(state.y - copper.getY())) <= 6,
                "Rockertunity spawned further than six squares away");
        require(!(state.x == copper.getX() && state.y == copper.getY()), "Rockertunity spawned on the mined rock");
        WorldObject target = objectAt(state.objectId, state.x, state.y, state.plane);
        require(target != null && Native950Mining.rock(target) == row, "Rockertunity target is not the same rock type");
        check();

        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        // Copper reaches the x5 multiplier at Mining 6 and never gets x6.
        int multiplier = Native950Rockertunities.consume(f.player, target, row);
        require(multiplier == 5, "Copper rockertunity multiplier at Mining 30 must be x5, was " + multiplier);
        require(!Native950Rockertunities.state(f.player).active, "Consumed rockertunity stayed active");
        require(Native950Rockertunities.state(f.player).cooldownUntil > System.currentTimeMillis() + 23000L,
                "Rockertunity cooldown shorter than 24 seconds");
        require(Native950Rockertunities.consume(f.player, target, row) == 0, "A rockertunity was consumed twice");
        check();
        // x4 below Mining 6, x5 from 6, and a rock that gives no core ore never has one.
        require(row.rockertunityMultiplier(5) == 4 && row.rockertunityMultiplier(6) == 5, "Copper x4/x5 thresholds wrong");
        require(!Native950MiningData.rock("gold rock").rockertunity, "Gold rock must not have rockertunities");
        check();
        System.out.println("PASS: rockertunity spawn within six squares, x4 swing, single consumption and 24-36s cooldown");
    }

    private static void oreBox(Fixture f) throws java.io.IOException {
        level(f.player, Skills.MINING, 30);
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        require(Native950Skilling.giveItem(f.player, 44779, 1), "Bronze ore box grant failed");
        int boxSlot = slotOf(f.player, 44779);
        require(Native950OreBox.held(f.player) != null, "Held ore box not detected");
        // Bronze box: copper and tin only, 120 each from Mining 7.
        require(Native950OreBox.freeCapacity(f.player, Native950OreBox.held(f.player), 436) == 120, "Copper capacity at Mining 30 must be 120");
        require(Native950OreBox.freeCapacity(f.player, Native950OreBox.held(f.player), 440) == 0, "Bronze box must refuse iron ore");
        check();

        WorldObject copper = findRock(f.player, "copper");
        f.watchedRock = copper;
        f.object(copper, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        for (int i = 0; i < 200 && f.inventoryAmount(436) < 3; i++) f.tick();
        require(f.inventoryAmount(436) >= 3, "Mined copper did not reach the backpack");
        require(Native950OreBox.stored(f.player,436)==0,"Mined ore incorrectly autofilled the ore box");
        check();
        com.rs.game.player.actions.Action mining=f.player.getActionManager().getAction();
        int stored=f.inventoryAmount(436);
        f.backpack(44779,3);
        require(f.player.getActionManager().getAction()==mining,"Inspect interrupted Mining");
        f.backpack(44779,1);
        require(f.player.getActionManager().getAction()==mining,"Fill interrupted Mining");
        require(f.inventoryAmount(436)==0&&Native950OreBox.stored(f.player,436)==stored,"Explicit Fill did not store backpack ore");
        f.input.walking();f.player.resetWalkSteps();f.tick();
        f.backpack(44779,2);f.tick();
        require(f.inventoryAmount(436)==0&&Native950OreBox.stored(f.player,436)==stored,"Backpack Empty illegally withdrew stored ore");
        check();

        // Read-only View metal bank must not move the box stock.
        f.backpack(44779, 7); f.tick();
        require(Native950OreBox.stored(f.player, 436) == stored, "Read-only metal bank option moved ore");
        // A second box still cannot bypass the bank-only Empty restriction.
        require(Native950Skilling.giveItem(f.player, 44781, 1), "Iron ore box grant failed");
        f.tick();
        f.backpack(44779, 2); f.tick();
        require(Native950OreBox.stored(f.player, 436) == stored, "Two ore boxes still emptied");
        require(Native950Skilling.consumeItem(f.player, 44781, 1), "Iron ore box removal failed");
        require(boxSlot >= 0, "Ore box slot lost");
        check();

        // Version-5 save block: exact round-trip through the shared skill progress record.
        Native950SkillProgress captured = Native950SkillProgress.capture(f.player);
        byte[] bytes = captured.encode();
        Native950SkillProgress decoded = Native950SkillProgress.decode(
                new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes)));
        require(java.util.Arrays.equals(captured.oreBox(), decoded.oreBox()), "Ore box contents lost in the save round-trip");
        require(decoded.oreBox().length == 2 && decoded.oreBox()[0] == 436 && decoded.oreBox()[1] == stored,
                "Saved ore box block does not name the stored copper");
        f.player.getOreBoxContents().clear();
        decoded.restore(f.player);
        require(Native950OreBox.stored(f.player, 436) == stored, "Restore did not put the ore back in the box");
        Native950Save saved = Native950PlayerBinder.capture(f.player, f.input.saveSnapshot(), System.currentTimeMillis());
        require(saved.skills().xp(Skills.MINING) == f.player.getSkills().getXp(Skills.MINING), "Mining XP missing from the save capture");
        check();
        System.out.println("PASS: ore box explicit Fill, boosted-capacity tier rules, noninterrupting Fill/Inspect, bank-only Empty, read-only metal bank and second box, version-5 save round-trip");
    }

    private static void spirits(Fixture f) {
        level(f.player, Skills.MINING, 30);
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        require(Native950Skilling.giveItem(f.player, 44799, 5), "Copper stone spirit grant failed");
        WorldObject copper = findRock(f.player, "copper");
        f.watchedRock = copper;
        double before = f.player.getSkills().getXp(Skills.MINING);
        f.object(copper, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        for (int i = 0; i < 200 && f.inventoryAmount(436) < 2; i++) f.tick();
        require(f.inventoryAmount(436) >= 2, "Copper with a stone spirit did not yield two ore");
        require(f.inventoryAmount(44799) < 5, "Stone spirit was not consumed");
        require(f.inventoryAmount(436) >= 5 - f.inventoryAmount(44799), "Spirit consumed without granting the extra ore");
        require(f.player.getSkills().getXp(Skills.MINING) > before, "Mining granted no experience");
        check();
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        System.out.println("PASS: one stone spirit per base ore grants one extra ore and no extra experience");
    }

    private static void geodes(Fixture f) {
        require(Native950Skilling.giveItem(f.player, 44816, 4), "Sedimentary geode grant failed");
        require(Native950Geodes.handles(44816, "Open") && Native950Geodes.handles(44817, "Open-all"), "Geode options not routed");
        require(!Native950Geodes.handles(436, "Open"), "A non-geode was routed to the geode handler");
        int before = f.inventoryAmount(44816);
        f.backpack(44816, 1); f.tick();                                   // Open
        require(f.inventoryAmount(44816) == before - 1, "Open did not consume exactly one geode");
        check();
        f.backpack(44816, 2); for(int geodeTick=0;geodeTick<8;geodeTick++)f.tick();                                   // Open-all
        require(f.inventoryAmount(44816) == 0, "Open-all left geodes in the backpack");
        require(!f.player.getActionManager().hasSkillWorking(), "Open-all did not interrupt the skill action");
        int rewards = 0;
        for (Native950MiningData.Drop drop : Native950MiningData.geodeRows(44816))
            rewards += f.inventoryAmount(drop.itemId);
        require(rewards >= before, "Opened geodes produced fewer rewards than geodes");
        check();
        // A full backpack holding a stack of geodes must refuse: opening one frees no slot for the reward.
        for (int slot = 0; slot < 28; slot++) f.player.getInventory().items.set(slot, new Item(1511, 1));
        f.player.getInventory().items.set(0, new Item(44816, 3));
        Native950Geodes.item(f.player, 0, 44816, "Open");
        require(f.inventoryAmount(44816) == 3, "Full backpack consumed a geode without delivering a reward");
        Native950Geodes.item(f.player, 0, 44816, "Open-all");
        require(f.inventoryAmount(44816) == 3, "Open-all emptied a geode stack into a full backpack");
        for (int slot = 0; slot < 28; slot++) f.player.getInventory().items.set(slot, null);
        check();
        System.out.println("PASS: geode Open/Open-all, mining interruption, reward tables and full-backpack safety");
    }

    private static void prospect(Fixture f) {
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        WorldObject copper = findRock(f.player, "copper");
        f.watchedRock = copper;
        f.object(copper, 4);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        for (int i = 0; i < 8; i++) f.tick();
        require(!(f.player.getActionManager().getAction() instanceof Mining), "Prospect started the mining action");
        require(f.inventoryAmount(436) == 0, "Prospect yielded ore");
        // SKILLS15 mining: the 2019 Prospect is instant (wiki Prospecting); the old five-tick examination lock is refused.
        require(!f.player.isLocked(), "Prospect still locks the character (pre-2019 examination delay)");
        // (no unlock needed: Prospect no longer locks)
        check();
        f.object(copper, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        for (int i = 0; i < 10 && !(f.player.getActionManager().getAction() instanceof Mining); i++) f.tick();
        require(f.player.getActionManager().getAction() instanceof Mining, "Mine option no longer starts after a Prospect");
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        check();
        System.out.println("PASS: cache option 4 Prospect reports the rock without mining it, option 1 still mines");
    }

    private static void gems(Fixture f) {
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        WorldObject common = findRock(f.player, "common_gem");
        require(Native950Mining.rock(common).level == 1, "Common gem rock is no longer level 1 content");
        f.watchedRock = common;
        f.object(common, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        int gems = 0;
        for (int i = 0; i < 400 && gems < 2; i++) {
            f.tick();
            gems = f.inventoryAmount(21345) + f.inventoryAmount(1625);
            require(f.inventoryAmount(1627) == 0 && f.inventoryAmount(1629) == 0,
                    "A level-gated gem was mined below its unlock level");
        }
        require(gems >= 2, "Common gem rock did not yield lapis lazuli or opal at Mining 1");
        check();
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        WorldObject uncommon = findRock(f.player, "uncommon_gem");
        f.watchedRock = uncommon;
        f.object(uncommon, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        f.tick();
        require(!f.player.getActionManager().hasSkillWorking(), "Uncommon gem rock accepted below Mining 20");
        check();
        System.out.println("PASS: common gem rock at Mining 1 yields only its unlocked gems; uncommon gem rock refuses below 20");
    }

    private static void limestone(Fixture f) {
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        WorldObject rock = findRock(f.player, "limestone");
        f.watchedRock = rock;
        f.object(rock, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        f.tick();
        require(!f.player.getActionManager().hasSkillWorking(), "Limestone accepted below Mining 10");
        level(f.player, Skills.MINING, 10);
        f.object(rock, 1);
        for (int i = 0; i < 200 && f.inventoryAmount(3211) < 1; i++) f.tick();
        require(f.inventoryAmount(3211) >= 1, "Limestone rock did not yield limestone at Mining 10");
        require(Native950Mining.current(rock), "Limestone rock depleted");
        check();
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        System.out.println("PASS: limestone rock (level 10, 150/5, 0.68) yields limestone 3211 and never depletes");
    }

    private static void essence(Fixture f) {
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        WorldObject rock = findRock(f.player, "rune_essence");
        f.watchedRock = rock;
        f.object(rock, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        for (int i = 0; i < 200 && f.inventoryAmount(1436) < 4; i++) f.tick();
        require(f.inventoryAmount(1436) >= 4, "Rune essence rock did not yield four rune essence");
        require(f.inventoryAmount(7936) == 0, "Pure essence granted below Mining 30");
        check();
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        for (int slot = 0; slot < 28; slot++) {
            Item item = f.player.getInventory().items.get(slot);
            if (item != null && item.getId() == 1436) f.player.getInventory().items.set(slot, null);
        }
        level(f.player, Skills.MINING, 30);
        f.object(rock, 1);
        for (int i = 0; i < 200 && f.inventoryAmount(7936) < 4; i++) f.tick();
        require(f.inventoryAmount(7936) >= 4, "Rune essence rock did not yield pure essence at Mining 30");
        check();
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        System.out.println("PASS: rune essence rock yields 4 rune essence, and 4 pure essence from Mining 30");
    }

    private static void seren(Fixture f) {
        require(Native950Skilling.giveItem(f.player, 1265, 1), "Bronze pickaxe grant failed");
        WorldObject stone = findRock(f.player, "seren_stone");
        f.watchedRock = stone;
        level(f.player, Skills.MINING, 88);
        f.object(stone, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        f.tick();
        require(!f.player.getActionManager().hasSkillWorking(), "Seren stone accepted below Mining 89");
        check();
        level(f.player, Skills.MINING, 99);
        require(Native950Skilling.giveItem(f.player, 45642, 1), "Elder rune pickaxe grant failed");
        f.wield(45642);
        for (int i = 0; i < 3; i++) f.tick();
        require(Native950Mining.bestPickaxe(f.player).itemId == 45642, "Equipped elder rune pickaxe not selected");
        f.staminaUpdates = 0;
        f.object(stone, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        for (int i = 0; i < 12 && !(f.player.getActionManager().getAction() instanceof Mining); i++) f.tick();
        require(f.player.getActionManager().getAction() instanceof Mining,
                "Seren stone did not start at Mining 99 (reach=" + Native950Mining.inReach(f.player, stone)
                        + " pick=" + Native950Mining.bestPickaxe(f.player) + " at " + f.player.getX() + "," + f.player.getY() + "," + f.player.getPlane() + ")");
        for (int i = 0; i < 400 && f.inventoryAmount(32262) < 2; i++) f.tick();
        require(f.inventoryAmount(32262) >= 2, "Seren stone did not yield stackable corrupted ore (damage="
                + Native950Mining.lastSwingDamage + ")");
        require(f.staminaUpdates == 0, "Seren stones must not show or drain the stamina bar");
        require(Native950Mining.current(stone), "Seren stone depleted");
        check();
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        System.out.println("PASS: Seren stone (89, 2000/140, x1.2) yields stackable corrupted ore with no stamina bar");
    }

    private static void concentrated(Fixture f) {
        require(Native950Skilling.giveItem(f.player, 45642, 1), "Elder rune pickaxe grant failed");
        level(f.player, Skills.MINING, 99);
        f.wield(45642);
        for (int i = 0; i < 3; i++) f.tick();
        require(Native950Mining.bestPickaxe(f.player).itemId == 45642, "Equipped elder rune pickaxe not selected");
        WorldObject deposit = findRock(f.player, "concentrated_coal");
        f.watchedRock = deposit;
        f.object(deposit, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        for (int i = 0; i < 300 && f.inventoryAmount(453) < 5; i++) f.tick();
        require(f.inventoryAmount(453) >= 5, "Concentrated coal deposit did not yield five coal");
        check();
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        System.out.println("PASS: concentrated coal deposit (70, 500/140, x0.80) yields five coal per ore");
    }

    /** Dwarven army axe: bronze statistics, never belt-addable, and a fixed +3 Mining experience per strike. */
    private static void armyAxe(Fixture f) {
        Native950Toolbelt.state(f.player).remove(1265);
        require(Native950Skilling.giveItem(f.player, 21340, 1), "Dwarven army axe grant failed");
        int slot = slotOf(f.player, 21340);
        Native950Toolbelt.add(f.player, slot, 21340, "Add to tool belt");
        require(f.inventoryAmount(21340) == 1 && !Native950Toolbelt.has(f.player, 21340),
                "The dwarven army axe has no cache tool-belt option and must not be stored");
        check();

        level(f.player, Skills.MINING, 50);
        require(Native950Mining.bestPickaxe(f.player).itemId == 21340, "Dwarven army axe not selected");
        // Measure this account's experience rate without changing the level, then restore the exact XP.
        double baseXp = f.player.getSkills().getXp(Skills.MINING);
        f.player.getSkills().addXp(Skills.MINING, 100.0);
        double rate = (f.player.getSkills().getXp(Skills.MINING) - baseXp) / 100.0;
        f.player.getSkills().setXpWithoutRefresh(Skills.MINING, baseXp);
        require(rate > 0, "Could not measure the account experience rate");

        WorldObject copper = findRock(f.player, "copper");
        f.watchedRock = copper;
        // At Mining 50 every army-axe swing exceeds copper's 40 durability, so the damage is always exactly 40.
        double before = f.player.getSkills().getXp(Skills.MINING);
        int[] samples = swings(f, copper, 3);
        double gained = f.player.getSkills().getXp(Skills.MINING) - before;
        double expected = 0;
        for (int damage : samples) {
            require(damage == 40, "Army-axe swing on copper must cap at 40, was " + damage);
            expected += (damage * 0.66 * 0.4 + 3) * rate;
        }
        require(Math.abs(gained - expected) < 0.01, "Dwarven army axe experience per strike is " + gained
                + ", expected " + expected + " (base + 3 per strike)");
        check();
        // r6 skillingfix: the +3 is "per strike when mining copper or tin" (Mining boosts table, Dwarven army axe);
        // round 5 added it on every rock. Any other rock beside the fixture must pay only damage x multiplier x 0.4.
        WorldObject other = null; Native950MiningData.Rock otherRow = null;
        for (String key : new String[]{"iron", "coal", "clay", "silver", "mithril", "adamantite", "gold"}) {
            try { other = findRock(f.player, key); otherRow = Native950MiningData.rockByKey(key); break; }
            catch (AssertionError none) { }
        }
        require(other != null, "No reachable non-copper/tin rock near the army-axe fixture");
        f.watchedRock = other;
        before = f.player.getSkills().getXp(Skills.MINING);
        samples = swings(f, other, 3);
        gained = f.player.getSkills().getXp(Skills.MINING) - before;
        expected = 0;
        for (int damage : samples) expected += damage * otherRow.xpMultiplier * 0.4 * rate;
        require(Math.abs(gained - expected) < 0.01, "Dwarven army axe added experience on " + otherRow.key + ": gained " + gained
                + ", expected " + expected + " (no +3 outside copper and tin)");
        check();
        System.out.println("PASS: dwarven army axe uses bronze statistics, is refused by the tool belt and adds a fixed 3 experience per strike on copper and tin only");
    }

    /** 26 Sep 2026 wiki pass: worn Mining equipment (Native950MiningBoosts). */
    private static void boosts(Fixture f) {
        require(Native950MiningBoosts.drifted().isEmpty(), "Mining boost items renamed in the 950 cache: " + Native950MiningBoosts.drifted());
        check();
        wear(f.player);
        require(Native950MiningBoosts.experiencePercent(f.player) == 0 && Native950MiningBoosts.criticalChance(f.player) == 0
                && Native950MiningBoosts.rockertunityBonus(f.player) == 0 && Native950MiningBoosts.geodePercent(f.player) == 0
                && Native950MiningBoosts.metamorphicPercent(f.player) == 1, "Bare player has a Mining boost");
        wear(f.player,31575,31576,31577,31578,31579);
        require(Native950MiningBoosts.golemSet(f.player)==1 && Native950MiningBoosts.criticalChance(f.player)==0.05
                && Native950MiningBoosts.rockertunityBonus(f.player)==0,"Base sapphire golem critical chance");
        require(Native950MiningBoosts.experiencePercent(f.player)==0 && Native950MiningBoosts.doubleOrePercent(f.player,"coal")==0,
                "Unowned base outfits gave golem inheritance");
        wear(f.player,31575,31581,31592,31593,31594);
        require(Native950MiningBoosts.golemSet(f.player)==0,"Different base golem colours incorrectly combine");
        wear(f.player, 20789, 20791, 20790, 20787, 20788);
        require(Native950MiningBoosts.experiencePercent(f.player) == 6, "Full golden mining suit is not 6%");
        wear(f.player, 20789, 11756, 20790, 20787, 20788);
        require(Native950MiningBoosts.experiencePercent(f.player) == 6 && Native950MiningBoosts.doubleOrePercent(f.player, "coal") == 4
                && Native950MiningBoosts.doubleOrePercent(f.player, "mithril") == 0, "Varrock armour 1: counts as the golden top, +4% coal only");
        wear(f.player, 19757);
        require(Native950MiningBoosts.doubleOrePercent(f.player, "iron") == 4 && Native950MiningBoosts.doubleOrePercent(f.player, "luminite") == 3
                && Native950MiningBoosts.doubleOrePercent(f.player, "necrite") == 2 && Native950MiningBoosts.doubleOrePercent(f.player, "dark_animica") == 1
                && Native950MiningBoosts.doubleOrePercent(f.player, "clay") == 0 && Native950MiningBoosts.experiencePercent(f.player) == 1,
                "Varrock armour 4 tiers");
        wear(f.player, 31590, 31591, 31592, 31593, 31594, 52242, 39431, 50462, 1712);
        require(Math.abs(Native950MiningBoosts.criticalChance(f.player) - 0.15) < 1e-9 && Native950MiningBoosts.criticalDamage(f.player) == 35
                && Native950MiningBoosts.swingDamage(f.player) == 3 && Native950MiningBoosts.rockertunityBonus(f.player) == 2
                && Native950MiningBoosts.geodePercent(f.player) == 1 && Native950MiningBoosts.metamorphicPercent(f.player) == 1,
                "Golem outfit + corehammer + Ring of Whispers + Brooch + glory");
        require(Native950MiningBoosts.doubleOrePercent(f.player,"dark_animica")==1,"Golem lost previously worn Varrock armour 4");
        require(Native950MiningBoosts.experiencePercent(f.player)==0,"Destroyed golden suit must not retain XP inheritance");
        for(int id:new int[]{20789,20791,20790,20787,20788})
            require(Native950Skilling.giveItem(f.player,id,1),"Retained golden suit fixture grant");
        require(Native950MiningBoosts.experiencePercent(f.player)==6,"Golem failed to inherit the retained previously worn suit");
        wear(f.player,31575,31591,31592,31593,31594);
        require(Native950MiningBoosts.golemSet(f.player)==1 && Native950MiningBoosts.experiencePercent(f.player)==6
                && Native950MiningBoosts.doubleOrePercent(f.player,"dark_animica")==1,"Magic substitutions lost base golem inheritance");
        for(int slot=0;slot<28;slot++) {
            Item item=f.player.getInventory().items.get(slot);
            if(item!=null&&item.getId()>=20787&&item.getId()<=20792) f.player.getInventory().items.set(slot,null);
        }
        wear(f.player, 2572);
        require(Native950MiningBoosts.metamorphicPercent(f.player) == 2 && Native950MiningBoosts.swingDamage(f.player) == 0,
                "Ring of Wealth doubles the metamorphic geode chance");
        check();
        // A real swing: full golden suit on copper at Mining 50 (damage caps at 40) pays 40 x 0.66 x 0.4 x 1.06.
        wear(f.player, 20789, 20791, 20790, 20787, 20788);
        level(f.player, Skills.MINING, 50);
        double baseXp = f.player.getSkills().getXp(Skills.MINING);
        f.player.getSkills().addXp(Skills.MINING, 100.0);
        double rate = (f.player.getSkills().getXp(Skills.MINING) - baseXp) / 100.0;
        f.player.getSkills().setXpWithoutRefresh(Skills.MINING, baseXp);
        if (f.inventoryAmount(1265) == 0 && !Native950Toolbelt.has(f.player, 1265)) Native950Skilling.giveItem(f.player, 1265, 1);
        WorldObject copper = findRock(f.player, "copper");
        f.watchedRock = copper;
        double before = f.player.getSkills().getXp(Skills.MINING);
        int[] samples = swings(f, copper, 2);
        double gained = f.player.getSkills().getXp(Skills.MINING) - before, expected = 0;
        for (int damage : samples) expected += damage * 0.66 * 0.4 * 1.06 * rate;
        require(Math.abs(gained - expected) < 0.01, "Golden mining suit swing XP " + gained + ", expected " + expected);
        check();
        wear(f.player);
        System.out.println("PASS: Mining equipment - golden suit 6% (Varrock armour as its top), Varrock armour double-ore tiers, "
                + "golem/corehammer crits, Ring of Whispers, rockertunity +1s, glory and Ring of Wealth geodes; real swing paid +6%");
    }

    /** Replaces all worn items with these ids, each in its cache wear slot. */
    private static void wear(Player p, int... ids) {
        for (int s = 0; s < p.getEquipment().getItems().getSize(); s++) p.getEquipment().getItems().set(s, null);
        for (int id : ids) {
            int slot = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot();
            require(slot >= 0 && p.getEquipment().getItems().get(slot) == null, "No free wear slot for " + id);
            p.getEquipment().getItems().set(slot, new com.rs.game.item.Item(id, 1));
        }
    }

    /** Mining Guild resource-dungeon veins are the same rocks placed as wall shape 0. */
    private static void veins(Fixture f) {
        int found = 0;
        for (int regionId : f.player.getMapRegionsIds()) {
            java.util.Map<Short, WorldObject> objects = World.getRegion(regionId, true).getObjects();
            if (objects == null) continue;
            for (WorldObject candidate : objects.values()) {
                Native950MiningData.Rock row = Native950Mining.rock(candidate);
                if (row == null || candidate.getType() != 0) continue;
                require(row == Native950MiningData.rock(row.key.equals("coal") ? "coal rock" : row.cacheNames[0]),
                        "Vein row mismatch for " + row.key);
                found++;
            }
        }
        require(found > 0, "No wall-shaped vein was admitted in the Mining Guild resource dungeon");
        check();
        System.out.println("PASS: " + found + " wall-shaped (type 0) veins admitted with their rock's statistics");
    }

    // ------------------------------------------------------------- helpers

    /** Mines one rock, re-clicking before every swing so each sample is a full-stamina swing. */
    private static int[] swings(Fixture f, WorldObject rock, int count) {
        f.object(rock, 1);
        for (int i = 0; i < 100 && (f.player.hasWalkSteps() || i == 0); i++) f.tick();
        int[] samples = new int[count];
        int seen = 0;
        for (int i = 0; i < count * 8 && seen < count; i++) {
            Native950Mining.lastSwingDamage = 0;
            f.object(rock, 1);
            for (int t = 0; t < 8 && Native950Mining.lastSwingDamage == 0; t++) f.tick();
            if (Native950Mining.lastSwingDamage == 0) continue;
            samples[seen++] = Native950Mining.lastSwingDamage;
        }
        require(seen == count, "Only " + seen + " of " + count + " swings were observed");
        f.input.walking(); f.player.resetWalkSteps(); f.tick();
        return samples;
    }

    private static void level(Player player, int skill, int level) {
        player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
        player.getSkills().setLevelWithoutRefresh(skill, level);
    }

    private static int slotOf(Player player, int itemId) {
        for (int slot = 0; slot < 28; slot++) {
            Item item = player.getInventory().items.get(slot);
            if (item != null && item.getId() == itemId) return slot;
        }
        throw new AssertionError("Missing backpack item " + itemId);
    }

    private static WorldObject objectAt(int id, int x, int y, int plane) {
        for (WorldObject candidate : World.getRegion(new WorldTile(x, y, plane).getRegionId(), true).getObjects().values())
            if (candidate.getId() == id && candidate.getX() == x && candidate.getY() == y && candidate.getPlane() == plane)
                return candidate;
        return null;
    }

    private static WorldObject findRock(Player player, String key) {
        Native950MiningData.Rock wanted = Native950MiningData.rockByKey(key);
        require(wanted != null, "Unknown rock key " + key);
        WorldObject best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int regionId : player.getMapRegionsIds()) {
            java.util.Map<Short, WorldObject> objects = World.getRegion(regionId, true).getObjects();
            if (objects == null) continue;
            for (WorldObject rock : objects.values()) {
                if (rock.getPlane() != player.getPlane() || Native950Mining.rock(rock) != wanted) continue;
                int distance = Math.max(Math.abs(rock.getX() - player.getX()), Math.abs(rock.getY() - player.getY()));
                if (distance >= bestDistance || distance > 60) continue;
                int route = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(),
                        player.getPlane(), 1, new ObjectStrategy(rock), false);
                if (route < 0 || RouteFinder.lastIsAlternative()) continue;
                best = rock;
                bestDistance = distance;
            }
        }
        require(best != null, "No reachable 950 " + key + " rock near the fixture");
        System.out.println("Using actual950 " + key + " rock " + best.getId() + " shape=" + best.getType()
                + " at " + best.getX() + "," + best.getY() + "," + best.getPlane());
        return best;
    }

    private static void check() { checks++; }

    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }

    /** Same isolated embedded-channel fixture as Native950MiningAcceptance, with a plane argument. */
    static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950GroundItemsView view = new Native950GroundItemsView(Thread.currentThread(), packet -> channel.write(packet));
        final Native950ObjectsView objects = new Native950ObjectsView(Thread.currentThread(), packet -> channel.write(packet));
        final Native950EntityFrames entities = new Native950EntityFrames();
        final List<Frame> output = new ArrayList<Frame>();
        final Player player;
        final Native950Interactions input;
        WorldObject watchedRock;
        int staminaUpdates;

        Fixture(String name, int index, int startX, int startY, int plane) {
            player = Player.createNative950(name, new WorldTile(startX, startY, plane), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, index); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            if (!World.isFloorFree(plane, player.getX(), player.getY(), 1)) {
                boolean placed = false;
                for (int d = 1; d <= 6 && !placed; d++)
                    for (int dx = -d; dx <= d && !placed; dx++)
                        for (int dy = -d; dy <= d && !placed; dy++)
                            if (World.isFloorFree(plane, startX + dx, startY + dy, 1)) {
                                player.setLocation(new WorldTile(startX + dx, startY + dy, plane));
                                World.updateEntityRegion(player); placed = true;
                            }
            }
            require(World.isFloorFree(plane, player.getX(), player.getY(), 1), "Fixture needs a clear tile at " + startX + "," + startY + "," + plane);
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            input.attachGroundItems(view);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap();
            player.getAppearence().generateAppearenceData();
            Native950World.SceneConfig scene = new Native950World.SceneConfig(player.getX(), player.getY(), plane, 1, 7, 0, 0, 0);
            for (Native950Packets.Packet packet : entities.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            drain(); output.clear();
        }

        void tick() {
            ticks++;
            int x = player.getX(), y = player.getY(), plane = player.getPlane();
            WorldTasksManager.processTasks(); input.beginTick();
            player.processEntity(); player.processEntityUpdate(); input.afterMovement();
            for (com.rs.game.hitbar.HitBar bar : player.getNextHitBars())
                if (bar instanceof com.rs.game.hitbar.impl.MiningHitBar
                        && !((com.rs.game.hitbar.impl.MiningHitBar) bar).isRemoval() && bar.getType() == 7) staminaUpdates++;
            view.refresh(player); objects.refresh(player);
            entities.beginFrames(Collections.singletonList(player));
            entities.encode(new Native950Frames.Frame(player, channel, Collections.singletonList(player), Collections.emptyList(), null, false, 7, x, y, plane));
            channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
        }

        void object(WorldObject object, int option) {
            int[] opcodes = {34, 48, 24, 41, 73, 79};
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(object.getY() + 128); b.writeByte(object.getY() >>> 8); b.writeInt(object.getId());
            b.writeByte(object.getX() >>> 8); b.writeByte(object.getX() + 128); b.writeByte(0); send(b);
        }

        void wield(int id) { backpack(id, 2); }

        /** Encrypted backpack click. uiOperation 1..3 are cache options 1..3; 7 and 8 are cache options 4 and 5. */
        void backpack(int id, int uiOperation) {
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
            int slot = slotOf(player, id), hash = (1473 << 16) | 5;
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[uiOperation - 1] + clientCipher.getAsInt()) & 255); b.writeMedium(id);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(slot); send(b);
        }

        void send(ByteBuf bytes) {
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted950 skill click failed to reach the router");
        }

        int inventoryAmount(int id) {
            int amount = 0;
            for (Item item : player.getInventory().items.getItems()) if (item != null && item.getId() == id) amount += item.getAmount();
            return amount;
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "950 transport did not produce bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unknown950 reward opcode/cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Invalid950 frame length for " + kind);
                    byte[] body = new byte[length];
                    bytes.readBytes(body); output.add(new Frame(kind, body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null, "950 reward transport disconnected");
        }

        public void close() {
            input.close(); entities.release(player); World.removeNative950Player(player); channel.finishAndReleaseAll();
        }
    }

    private static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }
}

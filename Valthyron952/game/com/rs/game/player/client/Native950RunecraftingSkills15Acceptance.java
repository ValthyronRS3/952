package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 runecrafting acceptance: real encrypted altar clicks, backpack/worn options and interface buttons through a real
 * native session and real ticks against the read-only 950 cache, with the boss random pinned (scripted 0.0: every bonus
 * chance hits, rerolls pick the first altar, thread rolls give 1). Ordered so the first stage only uses pre-existing APIs.
 */
public final class Native950RunecraftingSkills15Acceptance {
    static int checks;
    static void check(boolean v, String label) { checks++; if (!v) throw new AssertionError(label); }

    static final WorldTile START = new WorldTile(3217, 3258, 0);
    static final int PURE = 7936, AIR = 556, FIRE = 554, BLOOD = 565, SOUL = 566;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final boolean eachStage = args.length > 1 && "--each-stage".equals(args[1]); // negative control: report every stage
        if (!eachStage) Native950Runecrafting.verifyCacheBindings();
        Native950BuffBar.verifyCacheBindings();
        Native950World.getInstance().execute(() -> {
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.0D));
            try (Native950QuestTestFixture f = new Native950QuestTestFixture("rc-skills15", START)) {
                Native950BuffBar.attach(f.player); Native950BuffBar.bootstrap(f.player); f.run(1); // a live login attaches the buff bar
                if (eachStage) eachStage(f); else run(f);
            }
            finally { Native950BossRandom.overrideForTests(null); }
            return null;
        }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS: " + checks + " SKILLS15 runecrafting checks (crafting sounds, soul text, diary/cloak bonuses, exalted essence, runic attuner, wicked hood UI/teleports/debuff, tablets, Locate, Abyss outer ring, Elriss rewards, rune ethereal body)");
        System.exit(0);
    }

    // ------------------------------------------------------------------ helpers

    static void reset(Native950QuestTestFixture f, int level) {
        f.input.walking(); f.player.unlock(); f.player.getActionManager().forceStop();
        f.clearInventory();
        for (int i = 0; i < f.player.getEquipment().getItems().getSize(); i++) f.player.getEquipment().getItems().set(i, null);
        f.player.getEquipment().refresh();
        f.level(Skills.RUNECRAFTING, level);
        f.move(START.getX(), START.getY(), START.getPlane());
        f.frames.clear();
    }

    static final int[][] SPOTS = {{3, 0}, {0, 3}, {-4, 0}, {0, -4}, {3, 3}, {-4, -4}, {5, 0}, {0, 5}, {-5, 3}, {3, -5}};
    static WorldObject spawn(Native950QuestTestFixture f, int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        for (int[] s : SPOTS) {
            int x = START.getX() + s[0], y = START.getY() + s[1];
            boolean free = true;
            for (int dx = 0; dx < d.sizeX; dx++) for (int dy = 0; dy < d.sizeY; dy++)
                free &= World.isFloorFree(0, x + dx, y + dy, 1) && World.getObjectWithType(new WorldTile(x + dx, y + dy, 0), 10) == null;
            if (!free) continue;
            WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
            World.spawnObject(o); f.run(1);
            return o;
        }
        throw new AssertionError("No free spot for test loc " + id);
    }

    static void clean(Native950QuestTestFixture f, WorldObject o) {
        f.input.walking(); f.player.getActionManager().forceStop();
        WorldObject now = World.getObjectWithType(o, 10);
        if (now != null) World.removeObject(now);
        f.run(1);
    }

    static int option(WorldObject o, String label) {
        String[] opts = ObjectDefinitions.getObjectDefinitions(o.getId()).options;
        for (int i = 0; opts != null && i < opts.length; i++) if (label.equalsIgnoreCase(opts[i])) return i + 1;
        throw new AssertionError("No '" + label + "' on " + o.getId());
    }

    static void click(Native950QuestTestFixture f, WorldObject o, String label) {
        f.approach(o); f.run(1); f.frames.clear();
        f.objectClick(o, option(o, label), o.getId());
    }

    static List<Integer> sounds(Native950QuestTestFixture f) {
        List<Integer> out = new ArrayList<>();
        for (Native950QuestTestFixture.Frame fr : f.frames)
            if (fr.kind == ServerPacket.VORBIS_SOUND && fr.body.length >= 4) out.add(Native950QuestTestFixture.be(fr.body, 0));
        return out;
    }

    static final int[] BACKPACK_UI_OPS = {1, 2, 3, 7, 8};
    static void backpack(Native950QuestTestFixture f, int id, String label) {
        String[] labels = Native950CacheItems.definition(id).inventoryOptions;
        int slot = f.slot(id);
        for (int ui : BACKPACK_UI_OPS) {
            int cache = Native950InventoryMenu.equipmentCacheOption(f.player, id, ui);
            if (cache <= 0) cache = Native950InventoryMenu.ordinaryCacheOption(ui);
            if (labels != null && cache >= 1 && cache <= labels.length && label.equalsIgnoreCase(labels[cache - 1])) { f.button(1473, 5, ui, slot, id); return; }
        }
        throw new AssertionError("No backpack '" + label + "' on " + id);
    }
    static void worn(Native950QuestTestFixture f, int id, String label) {
        String[] labels = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipmentOptions();
        int slot = -1;
        for (int s = 0; s < f.player.getEquipment().getItems().getSize(); s++) { Item i = f.player.getEquipment().getItems().get(s); if (i != null && i.getId() == id) slot = s; }
        check(slot >= 0, "item " + id + " is worn");
        for (int i = 0; i < labels.length - 1; i++) if (label.equalsIgnoreCase(labels[i])) { f.button(1462, 31, i + 1, slot, id); return; }
        throw new AssertionError("No worn '" + label + "' on " + id);
    }
    static void wear(Native950QuestTestFixture f, int slot, int id) {
        f.player.getEquipment().getItems().set(slot, new Item(id)); f.player.getEquipment().refresh(); f.run(1);
    }
    static boolean near(double a, double b) { return Math.abs(a - b) < 0.0001; }
    /** Reflective so the negative control (this program against master's classes) compiles and fails on it. */
    static double rodXp(com.rs.game.player.Player p, double base) {
        try { return (Double) Native950Runecrafting.class.getDeclaredMethod("rodXp", com.rs.game.player.Player.class, double.class).invoke(null, p, base); }
        catch (ReflectiveOperationException absent) { return Double.NaN; }
    }

    // ------------------------------------------------------------------ stages

    static void eachStage(Native950QuestTestFixture f) {
        String[] names = {"sounds", "soul", "bonuses", "exalted", "attuner", "hood", "travel", "abyss", "rewards", "ethereal"};
        java.util.List<java.util.function.Consumer<Native950QuestTestFixture>> stages = java.util.Arrays.asList(
            Native950RunecraftingSkills15Acceptance::stageSounds, Native950RunecraftingSkills15Acceptance::stageSoul,
            Native950RunecraftingSkills15Acceptance::stageBonuses, Native950RunecraftingSkills15Acceptance::stageExalted,
            Native950RunecraftingSkills15Acceptance::stageAttuner, Native950RunecraftingSkills15Acceptance::stageHood,
            Native950RunecraftingSkills15Acceptance::stageTravel, Native950RunecraftingSkills15Acceptance::stageAbyss,
            Native950RunecraftingSkills15Acceptance::stageRewards, Native950RunecraftingSkills15Acceptance::stageEthereal);
        for (int i = 0; i < names.length; i++) {
            try { stages.get(i).accept(f); System.out.println("STAGE " + names[i] + ": PASS"); }
            catch (Throwable failed) { System.out.println("STAGE " + names[i] + ": FAIL - " + failed); }
            try {
                f.input.walking(); f.player.unlock(); f.player.getActionManager().forceStop(); f.move(START.getX(), START.getY(), 0);
                for (int[] spot : SPOTS) { WorldObject left = World.getObjectWithType(new WorldTile(START.getX() + spot[0], START.getY() + spot[1], 0), 10); if (left != null && left.getId() != 7142) World.removeObject(left); }
                f.run(1);
            } catch (Throwable ignored) { }
        }
    }

    static void run(Native950QuestTestFixture f) {
        stageSounds(f);
        stageSoul(f);
        stageBonuses(f);
        stageExalted(f);
        stageAttuner(f);
        stageHood(f);
        check(f.channel.isActive(), "session alive after the hood stage");
        stageTravel(f);
        check(f.channel.isActive(), "session alive after the travel stage");
        stageAbyss(f);
        stageRewards(f);
        stageEthereal(f);
    }

    /** RS3 wiki File:Crafting <rune> runes.ogg ids; 791 has no frame sounds, so these are server sounds. */
    static void stageSounds(Native950QuestTestFixture f) {
        int[][] rows = {{2478, AIR, 1, 45001}, {2482, FIRE, 14, 45000}, {30624, BLOOD, 77, 44994}};
        for (int[] row : rows) {
            reset(f, row[2]); f.give(PURE, 5);
            WorldObject altar = spawn(f, row[0]);
            click(f, altar, "Craft runes"); f.run(4);
            check(f.amount(row[1]) >= 5, "encrypted Craft runes on " + row[0] + " crafted runes");
            check(sounds(f).contains(row[3]), "altar " + row[0] + " sends the wiki crafting sound " + row[3] + " (got " + sounds(f) + ")");
            clean(f, altar);
        }
    }

    /** Template:Soul rune crafting: "You attempt to bind the temple's power into Soul runes." */
    static void stageSoul(Native950QuestTestFixture f) {
        reset(f, 90);
        Native950RunecraftingSoul.restore(f.player, new int[]{0, 5});
        WorldObject altar = spawn(f, Native950RunecraftingSoul.ALTAR);
        click(f, altar, "Craft runes"); f.run(3);
        check(f.amount(SOUL) >= 12, "soul altar binds 5 charges into 12 soul runes");
        check(f.messages().contains("You attempt to bind the temple's power into Soul runes."), "soul binding text is the wiki's exact line: " + f.messages());
        check(sounds(f).contains(44996), "soul altar crafting sound 44996");
        clean(f, altar);
    }

    /** Explorer's ring 2 (+10%/essence at elemental altars), Morytania legs 2 (blood), Ardougne cloak 2 (Ourania, no XP). */
    static void stageBonuses(Native950QuestTestFixture f) {
        reset(f, 99); f.give(PURE, 20);
        WorldObject air = spawn(f, 2478);
        click(f, air, "Craft runes"); f.run(4);
        check(f.amount(AIR) == 200, "level 99 air: 10 per essence without the ring (" + f.amount(AIR) + ")");
        f.clearInventory(); f.give(PURE, 20); wear(f, Equipment.SLOT_RING, 13561);
        click(f, air, "Craft runes"); f.run(4);
        check(f.amount(AIR) == 220, "explorer's ring 2: one extra air rune per essence when the 10% chance hits (" + f.amount(AIR) + ")");
        check(near(rodXp(f.player, 10), 10 * Native950Runecrafting.savvyMultiplier(f.player)) && Native950Runecrafting.savvyMultiplier(f.player) > 3,
            "binding-rod item XP follows Savvy runecrafting (x" + Native950Runecrafting.savvyMultiplier(f.player) + ")");
        clean(f, air);
        reset(f, 77); f.give(PURE, 10);
        WorldObject blood = spawn(f, 30624);
        click(f, blood, "Craft runes"); f.run(4);
        check(f.amount(BLOOD) == 10, "blood at 77: one rune per essence (" + f.amount(BLOOD) + ")");
        f.clearInventory(); f.give(PURE, 10); wear(f, Equipment.SLOT_LEGS, 24135);
        click(f, blood, "Craft runes"); f.run(4);
        check(f.amount(BLOOD) == 20, "Morytania legs 2: extra blood rune per essence (" + f.amount(BLOOD) + ")");
        clean(f, blood);
        reset(f, 50); f.give(PURE, 10);
        WorldObject ourania = spawn(f, Native950RunecraftingOurania.ALTAR);
        click(f, ourania, "Craft runes"); f.run(4);
        int plain = 0; for (int[] row : Native950RunecraftingOurania.runes()) plain += f.amount(row[0]);
        check(plain == 10, "Ourania: one rune per essence without the cloak (" + plain + ")");
        f.clearInventory(); f.give(PURE, 10); f.give(15347, 1);
        double before = f.xp(Skills.RUNECRAFTING);
        click(f, ourania, "Craft runes"); f.run(4);
        int cloak = 0; double xp = f.xp(Skills.RUNECRAFTING) - before;
        for (int[] row : Native950RunecraftingOurania.runes()) cloak += f.amount(row[0]);
        check(cloak == 20, "Ardougne cloak 2 owned: ~15% extra Ourania runes (all chances hit -> 20) (" + cloak + ")");
        check(xp > 0 && xp <= 10 * 15.5 * 1.5 * Native950Runecrafting.savvyMultiplier(f.player) + 0.001, "cloak runes add no experience beyond the 10 essence");
        clean(f, ourania);
    }

    /** Exalted essence: 65 Runecrafting, x4 runes, x3 XP, one essence per 3 ticks. */
    static void stageExalted(Native950QuestTestFixture f) {
        int ex = Native950RunecraftingSkills15.EXALTED_ESSENCE;
        check(Native950RunecraftingSkills15.exaltedItem(Native950CacheItems.entry(ex)), "63938 is the cache's unstackable 'Exalted essence'");
        reset(f, 64); f.give(ex, 1);
        WorldObject air = spawn(f, 2478);
        click(f, air, "Craft runes"); f.run(3);
        check(f.amount(ex) == 1 && f.said("You need a Runecrafting level of 65 to use exalted essence."), "exalted essence needs 65 Runecrafting");
        f.level(Skills.RUNECRAFTING, 99); f.give(ex, 2);
        double before = f.xp(Skills.RUNECRAFTING);
        click(f, air, "Craft runes");
        int first = -1;
        for (int t = 1; t <= 12 && f.amount(ex) > 0; t++) { f.run(1); if (first < 0 && f.amount(ex) == 2) first = t; }
        check(first > 0, "first exalted essence crafted");
        check(f.amount(ex) == 0 && f.amount(AIR) == 120, "3 exalted essence at level 99 air -> 3 x (10 x 4) runes (" + f.amount(AIR) + ")");
        check(near(f.xp(Skills.RUNECRAFTING) - before, 3 * 5 * 3 * Native950Runecrafting.savvyMultiplier(f.player)), "exalted XP = 3 x base x Savvy (" + (f.xp(Skills.RUNECRAFTING) - before) + ")");
        // cadence: one essence every 3 ticks
        f.give(ex, 2); f.frames.clear(); click(f, air, "Craft runes");
        int t1 = -1, t2 = -1;
        for (int t = 1; t <= 12; t++) { f.run(1); if (t1 < 0 && f.amount(ex) == 1) t1 = t; if (t2 < 0 && f.amount(ex) == 0) t2 = t; }
        check(t1 > 0 && t2 - t1 == 3, "exalted essence is used one at a time, 3 ticks apart (" + t1 + "," + t2 + ")");
        check(sounds(f).stream().filter(s -> s == 45001).count() == 2, "each exalted craft plays the air crafting sound");
        clean(f, air);
    }

    /** Runic attuner: +50% XP at the attuned altar, energy, +50% runes at 5, all altars at 7, teleport at 10, thread at 25. */
    static void stageAttuner(Native950QuestTestFixture f) {
        reset(f, 99);
        Native950FeatureState.put(f.player, Native950RunecraftingSkills15Attuner.TAG, null);
        wear(f, Equipment.SLOT_SHIELD, Native950RunecraftingSkills15Attuner.ITEM); f.run(2);
        check(Native950BuffBar.shown(f.player, Native950RunecraftingSkills15Attuner.BUFF) == 0, "worn attuner puts struct 50212 on the buff bar");
        check(Integer.valueOf(0).equals(f.varbits.get(55991)) && Integer.valueOf(0).equals(f.varbits.get(55992)), "varbits 55991/55992 start at Air / 0 energy");
        WorldObject air = spawn(f, 2478);
        double savvy = Native950Runecrafting.savvyMultiplier(f.player);
        for (int trip = 1; trip <= 25; trip++) {
            f.clearInventory(); f.give(PURE, 1);
            double before = f.xp(Skills.RUNECRAFTING);
            click(f, air, "Craft runes"); f.run(4);
            double xp = f.xp(Skills.RUNECRAFTING) - before;
            check(near(xp, 5 * (savvy + 0.5)), "trip " + trip + ": +50% XP stacks additively with Savvy (" + xp + ")");
            check(f.amount(AIR) == (trip % 5 == 0 ? 15 : 10), "trip " + trip + ": runes " + f.amount(AIR) + (trip % 5 == 0 ? " (+50% every 5 energy)" : ""));
            check(Integer.valueOf(trip).equals(f.varbits.get(55992)), "trip " + trip + ": energy varbit 55992 = " + f.varbits.get(55992));
            if (trip % 7 == 0) check(Integer.valueOf(19).equals(f.varbits.get(55991)) && f.said("Your Runic Attuner attunes itself to all altars, excluding Necromancy altars, allowing you to choose your preferred one."), "trip " + trip + ": all altars");
            else check(Integer.valueOf(0).equals(f.varbits.get(55991)), "trip " + trip + ": rerolled (pinned) to the Air altar");
            if (trip == 10) check(Integer.valueOf(1).equals(f.varbits.get(55993)) && f.said("Your Runic Attuner's teleport is recharged."), "energy 10 charges the teleport");
            if (trip == 25) check(f.amount(Native950RunecraftingProgress.MAGICAL_THREAD) == 1 && f.said("Your Runic Attuner allows you to find additional magical thread."), "energy 25 guarantees magical thread");
        }
        // Teleport (worn option) to the attuned altar: the air temple.
        f.frames.clear(); worn(f, Native950RunecraftingSkills15Attuner.ITEM, "Teleport"); f.run(6);
        WorldTile inside = Native950RunecraftingTravel.Gateway.AIR.inside();
        check(f.player.getX() == inside.getX() && f.player.getY() == inside.getY(), "attuner Teleport lands in the air temple (" + f.player + ")");
        check(Integer.valueOf(0).equals(f.varbits.get(55993)), "teleport charge spent");
        worn(f, Native950RunecraftingSkills15Attuner.ITEM, "Teleport"); f.run(2);
        check(f.said("Your attuner must absorb more runecrafting energy before it can be used to teleport."), "no charge: transcript refusal");
        f.move(START.getX(), START.getY(), 0);
        // Energy 50: +2,200% XP then reset.
        Native950FeatureState.put(f.player, Native950RunecraftingSkills15Attuner.TAG, new byte[]{1, 0, 49, 0, 0});
        f.clearInventory(); f.give(PURE, 1);
        double before = f.xp(Skills.RUNECRAFTING);
        click(f, air, "Craft runes"); f.run(4);
        check(near(f.xp(Skills.RUNECRAFTING) - before, 5 * (savvy + 22.0)) && f.said("Your Runic Attuner overloads!"), "50th energy: +2,200% XP and overload text");
        check(Integer.valueOf(0).equals(f.varbits.get(55992)), "energy released to 0");
        // Not attuned: no bonus.
        Native950FeatureState.put(f.player, Native950RunecraftingSkills15Attuner.TAG, new byte[]{1, 16, 3, 0, 0});
        f.clearInventory(); f.give(PURE, 1); before = f.xp(Skills.RUNECRAFTING);
        click(f, air, "Craft runes"); f.run(4);
        check(near(f.xp(Skills.RUNECRAFTING) - before, 5 * savvy), "attuned to blood: crafting air gets no attuner bonus");
        clean(f, air);
        f.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, null); f.player.getEquipment().refresh(); f.run(2);
        check(Native950BuffBar.shown(f.player, Native950RunecraftingSkills15Attuner.BUFF) == -1, "removing the attuner clears the buff entry");
    }

    /** Wicked hood: transcript feed boxes, interface 1153, tokens, altar teleport + Wicked debuff, guild teleport. */
    static void stageHood(Native950QuestTestFixture f) {
        reset(f, 99);
        f.give(22332, 1); f.give(1442, 1); // fire talisman
        f.frames.clear(); f.useItemOnItem(1442, 22332); f.run(1);
        check(f.amount(1442) == 0 && f.dialogue() == 1189, "feeding the fire talisman opens the hood's item box");
        check(!f.said("The hood absorbs"), "old chat line gone");
        f.response(1189, 20); f.run(1);
        check(f.dialogue() == 1189, "second item box (the talisman disappears into the hood)");
        f.response(1189, 20); f.run(1);
        // Activate -> interface 1153 with the unlock varbits.
        f.frames.clear(); backpack(f, 22332, "Activate"); f.run(2);
        check(f.opened(1477, 736, 1153), "Activate mounts the Wicked Hood interface 1153");
        check(Integer.valueOf(1).equals(f.varbits.get(15013)) && Integer.valueOf(1).equals(f.varbits.get(15017)) && Integer.valueOf(0).equals(f.varbits.get(15015)),
            "unlock varbits: air 15013 and fed fire 15017 on, water 15015 off");
        check("0".equals(f.text(1153, 125)), "charge count 0 on 1153:125");
        f.button(1153, 118, 1, -1, -1); f.run(1);
        check(Integer.valueOf(1).equals(f.varbits.get(15029)), "Teleport button selects the teleport mode (varbit 15029)");
        f.button(1153, 31, 1, -1, -1); f.run(2);
        check(f.said("Your wicked hood has no teleport charges left."), "no charges: no teleport");
        // Tokens: 3 charges each.
        f.give(34199, 2); f.frames.clear(); backpack(f, 34199, "Consume all"); f.run(1);
        check(f.amount(34199) == 0 && Native950RunecraftingSkills15Hood.read(f.player)[0] == 6, "two tokens add six charges");
        backpack(f, 22332, "Activate"); f.run(2);
        f.frames.clear(); f.button(1153, 31, 3, -1, -1); f.run(6);
        check(Math.abs(f.player.getX() - 3310) <= 3 && Math.abs(f.player.getY() - 3252) <= 4, "hood fire teleport lands at the fire altar ruins (" + f.player + ")");
        check(Native950RunecraftingSkills15Hood.read(f.player)[0] == 5 && Native950RunecraftingSkills15Hood.read(f.player)[1] == 4, "one charge spent; latest = fire");
        check(Native950BuffBar.shown(f.player, Native950RunecraftingSkills15Hood.WICKED_DEBUFF) == 100 && Native950RunecraftingSkills15Hood.wicked(f.player), "Wicked debuff struct 52318 for 100 ticks");
        check(near(Native950Runecrafting.savvyMultiplier(f.player), 1.0) && near(rodXp(f.player, 10), 10), "Wicked blocks Savvy runecrafting (and its binding-rod scaling)");
        // Guild teleport (unlimited).
        f.move(START.getX(), START.getY(), 0);
        backpack(f, 22332, "Runecrafting guild teleport"); f.run(6);
        check(f.player.getX() == 3102 && f.player.getY() == 3152 && f.player.getPlane() == 3, "guild teleport lands at the Wizards' Tower roof portal (" + f.player + ")");
    }

    /** Abyss outer ring: the mage lands the player outside, the obstacles are the cache multilocs, 30 levels, 25 XP. */
    static void stageAbyss(Native950QuestTestFixture f) {
        reset(f, 99);
        f.level(Skills.PRAYER, 70); f.player.getPrayer().restorePrayer(700);
        Native950RunecraftingAbyssMage.populateRegion(Native950RunecraftingAbyssMage.HOME.getRegionId());
        com.rs.game.npc.NPC mage = null;
        for (com.rs.game.npc.NPC n : World.getNPCs()) if (n != null && n.getId() == Native950RunecraftingAbyssMage.MAGE && n.matches(Native950RunecraftingAbyssMage.HOME)) mage = n;
        check(mage != null, "Mage of Zamorak spawned");
        // The mage's Teleport option routing is the pre-existing path (the fixture's NPC view does not publish this
        // region-loaded spawn); the teleport itself is called as the router does.
        f.move(3106, 3556, 0); f.frames.clear();
        check(Native950RunecraftingAbyssMage.teleport(f.player, mage), "mage Teleport accepted"); f.run(3);
        check(f.player.getX() == 3040 && f.player.getY() == 4810, "mage Teleport lands in the outer ring beside obstacle 0 (pinned) (" + f.player + ")");
        check(f.player.getPrayer().getPrayerpoints() == 0, "prayer drained to 0");
        for (int vb : Native950RunecraftingSkills15Abyss.VARBITS) check(Integer.valueOf(0).equals(f.varbits.get(vb)), "layout varbit " + vb + " = 0");
        // Layout 0: 7142 Blockage, 7143 Rock, 7144 Tendrils, 7145 Boil, 7146 Eyes, 7147 Gap, 7148 Passage.
        WorldObject rock = World.getObjectWithType(new WorldTile(3026, 4813, 0), 10);
        check(rock != null && rock.getId() == 7143 && Native950RunecraftingSkills15Abyss.form(7143, 0) == Native950RunecraftingSkills15Abyss.ROCK, "7143 draws the Rock at layout 0");
        f.give(1265, 1); f.level(Skills.MINING, 29);
        f.approach(rock); f.run(1); f.frames.clear(); f.objectClick(rock, 1, Native950RunecraftingSkills15Abyss.ROCK); f.run(3);
        check(f.said("You need a Mining level of 30 to pass this obstacle.") && f.player.getY() < 4816, "Rock needs 30 Mining");
        f.level(Skills.MINING, 30); double before = f.xp(Skills.MINING);
        f.frames.clear(); f.objectClick(rock, 1, Native950RunecraftingSkills15Abyss.ROCK); f.run(4);
        check(f.player.getX() == 3031 && f.player.getY() == 4820, "mining through the rock puts the player in the inner ring (" + f.player + ")");
        check(near(f.xp(Skills.MINING) - before, 25) && f.said("...and manage to break through the rock."), "25 Mining XP for the rock");
        // A stale form (the Blockage drawn where the client thinks Rock is) is not admitted.
        WorldObject block = World.getObjectWithType(new WorldTile(3041, 4811, 0), 10);
        f.move(3040, 4810, 0); f.frames.clear(); f.objectClick(block, 1, Native950RunecraftingSkills15Abyss.ROCK); f.run(3);
        check(f.player.getX() == 3040 && f.player.getY() == 4810, "the Blockage cannot be crossed");
        // Passage: free, no XP.
        WorldObject passage = World.getObjectWithType(new WorldTile(3038, 4853, 0), 10);
        f.move(3037, 4853, 0); f.approach(passage); f.run(1); f.frames.clear(); f.objectClick(passage, 1, Native950RunecraftingSkills15Abyss.PASSAGE); f.run(4);
        check(f.player.getX() == 3038 && f.player.getY() == 4846, "the Passage is freely crossed (" + f.player + ")");
        // Runic attuner: land by the obstacle nearest the attuned rift, with that obstacle the Passage, once per attunement.
        wear(f, Equipment.SLOT_SHIELD, Native950RunecraftingSkills15Attuner.ITEM);
        Native950FeatureState.put(f.player, Native950RunecraftingSkills15Attuner.TAG, new byte[]{1, 16, 3, 0, 1});
        f.move(3106, 3556, 0); f.frames.clear();
        check(Native950RunecraftingAbyssMage.teleport(f.player, mage), "mage Teleport accepted (attuned)"); f.run(3);
        int pos = Native950RunecraftingSkills15Abyss.nearest(Native950RunecraftingAbyss.Rift.BLOOD.object());
        int[] tile = Native950RunecraftingSkills15Abyss.TILES[pos];
        check(f.player.getX() == tile[2] && f.player.getY() == tile[3], "attuned to blood: lands by obstacle " + pos + " (" + f.player + ")");
        check(Native950RunecraftingSkills15Abyss.form(7142 + pos, Native950RunecraftingSkills15Abyss.layout(f.player)) == Native950RunecraftingSkills15Abyss.PASSAGE, "that obstacle is the Passage");
        check(!Native950RunecraftingSkills15Attuner.read(f.player).abyssGuide, "the guide is used once per attunement");
        f.move(START.getX(), START.getY(), 0);
    }

    /** Wizard Elriss: Exchange opens interface 779 (cache stock/prices), Buy 1 / Buy X with guild tokens, omni-talisman. */
    static void stageRewards(Native950QuestTestFixture f) {
        reset(f, 50);
        com.rs.game.npc.NPC elriss = com.rs.game.npc.NPC.createNative950Diagnostic(Native950RunecraftingSkills15Rewards.ELRISS, new WorldTile(START.getX() + 2, START.getY(), 0));
        World.addNative950Npc(elriss); World.updateEntityRegion(elriss);
        try {
            f.give(Native950RunecraftingSkills15Rewards.TOKEN, 1000);
            f.approachNpc(elriss); f.frames.clear();
            f.npcClick(elriss, 3); f.run(2);
            check(f.opened(1477, 736, 779), "Exchange opens Runecrafting Guild Rewards 779");
            check(Integer.valueOf(379).equals(f.varps.get(5428)) && "Tokens: 1,000".equals(f.text(779, 46)), "talisman tab (enum 379) and token count");
            f.button(779, 29, 1, -1, -1); f.run(1);
            check(Integer.valueOf(10014).equals(f.varps.get(5428)), "tablets tab selects enum 10014");
            f.button(779, 1, 1, 0, -1); f.run(1);
            check(f.amount(13599) == 1 && f.amount(Native950RunecraftingSkills15Rewards.TOKEN) == 970, "Buy 1 air altar teleport for 30 tokens (enum 1680)");
            f.button(779, 1, 2, 13, -1); f.run(1); f.count(100); f.run(1);
            check(f.amount(13598) == 50 && f.amount(Native950RunecraftingSkills15Rewards.TOKEN) == 220, "Buy X guild teleports capped at 50 (15 each)");
            f.button(779, 38, 1, -1, -1); f.run(1);
            f.button(779, 1, 2, 1, -1); f.run(1); f.count(20); f.run(1);
            check(f.amount(7937) == 20 && f.amount(Native950RunecraftingSkills15Rewards.TOKEN) == 200, "essence is delivered as noted pure essence, 1 token each");
            f.button(779, 1, 1, 0, -1); f.run(1);
            check(f.amount(13629) == 0 && f.said("You don't have enough Runecrafting guild tokens."), "staff needs 10,000 tokens");
            f.closeModal(); f.run(2);
            // Omni-talisman: show every talisman.
            f.clearInventory();
            for (Native950RunecraftingTravel.Gateway g : Native950RunecraftingTravel.Gateway.values()) f.give(g.talisman, 1);
            double before = f.xp(Skills.RUNECRAFTING);
            f.frames.clear(); f.npcClick(elriss, 1); f.run(2);
            f.cont(); f.run(1); f.choose(2); f.run(1);
            check(f.amount(Native950RunecraftingSkills15Rewards.OMNI) == 1, "showing all thirteen talismans gives the omni-talisman");
            check(near(f.xp(Skills.RUNECRAFTING) - before, 13605), "13,605 XP for the thirteen talismans (" + (f.xp(Skills.RUNECRAFTING) - before) + ")");
            for (Native950RunecraftingTravel.Gateway g : Native950RunecraftingTravel.Gateway.values()) check(f.amount(g.talisman) == 1, "Elriss keeps no talisman (" + g + ")");
            f.cont(); f.run(1);
            f.npcClick(elriss, 1); f.run(2); f.cont(); f.run(1); f.choose(2); f.run(1);
            check(f.dialogue() == 1184, "already-complete reply");
        } finally { World.removeNative950Npc(elriss); f.run(1); }
    }

    /** Runecrafting teleport tablets (Break) and talisman Locate. */
    static void stageTravel(Native950QuestTestFixture f) {
        reset(f, 1);
        f.give(13599, 2);
        backpack(f, 13599, "Break"); f.run(6);
        WorldTile out = Native950RunecraftingTravel.Gateway.AIR.outside();
        check(f.player.getX() == out.getX() && f.player.getY() == out.getY() && f.amount(13599) == 1, "air altar teleport lands outside the air ruins and is used up (" + f.player + ")");
        f.give(1438, 1); f.frames.clear();
        backpack(f, 1438, "Locate"); f.run(1);
        boolean pulls = false; for (String m : f.messages()) if (m.startsWith("The talisman pulls towards ")) pulls = true;
        check(pulls, "air talisman Locate gives a direction: " + f.messages());
    }

    static void wornOp(Native950QuestTestFixture f, int id, String label) { f.frames.clear(); worn(f, id, label); f.run(1); }
    static int stored(Native950QuestTestFixture f) { return Native950RunecraftingSkills15Ethereal.read(f.player)[1]; }

    /**
     * Rune ethereal body (worn Fill / Empty / Check, Transcript:Infinity ethereal outfit): the full infinity outfit stores 12
     * essence, the law/blood/death outfits 6 ("Runecrafting" -> Ethereal outfits), nothing without the full set ("Runecrafting
     * pouches": "They only store essence if the full outfit is worn"); a craft draws backpack, pouches, then the body in the
     * same tick ("Infinity ethereal outfit": "all essence are now used up in the same tick"); exalted essence is stored too.
     */
    static void stageEthereal(Native950QuestTestFixture f) {
        final int body = 32358, impure = Native950RunecraftingPouches.IMPURE_ESSENCE, ex = Native950RunecraftingSkills15.EXALTED_ESSENCE;
        final int[] slots = {Equipment.SLOT_HAT, Equipment.SLOT_CHEST, Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET};
        reset(f, 99);
        Native950FeatureState.put(f.player, Native950RunecraftingSkills15Ethereal.TAG, null);
        for (int i = 0; i < 5; i++) wear(f, slots[i], 32357 + i); // Infinity ethereal head/body/legs/hands/feet (cache names)
        check(Native950RunecraftingSkills15Ethereal.capacity(f.player) == 12, "the full infinity ethereal outfit stores 12 essence");
        wornOp(f, body, "Check");
        check(f.said("Your rune ethereal contains no essence."), "Check (empty) transcript line: " + f.messages());
        wornOp(f, body, "Empty");
        check(f.said("Your rune ethereal has no essence left in it."), "Empty (already empty) transcript line");
        wornOp(f, body, "Fill");
        check(stored(f) == 0 && f.said("You have no essence in your backpack"), "Fill with no essence stores nothing (APPROX text)");
        f.give(PURE, 14);
        wornOp(f, body, "Fill");
        check(f.amount(PURE) == 2 && stored(f) == 12 && f.said("You fill the rune ethereal set with pure essence: (12/12)."), "Fill takes 12 pure essence (" + f.amount(PURE) + " left)");
        wornOp(f, body, "Fill");
        check(f.amount(PURE) == 2 && f.said("Your rune ethereal set is already full, containing 12 pure essence."), "Fill when full: transcript line");
        wornOp(f, body, "Check");
        check(f.said("Your rune ethereal contains 12 pure essence."), "Check with 12 pure: transcript line");
        // Craft: backpack 2 + body 12 -> 14 essence in the same tick, body emptied.
        WorldObject air = spawn(f, 2478);
        click(f, air, "Craft runes"); f.run(4);
        check(f.amount(AIR) == 140 && f.amount(PURE) == 0, "air at 99: 2 backpack + 12 body essence -> 140 runes in one action (" + f.amount(AIR) + ")");
        check(stored(f) == 0, "the craft emptied the body");
        wornOp(f, body, "Check");
        check(f.said("Your rune ethereal contains no essence."), "Check after the craft");
        // One essence type at a time; Empty with too little room.
        f.clearInventory(); f.give(PURE, 3);
        wornOp(f, body, "Fill");
        check(stored(f) == 3 && f.said("You fill the rune ethereal set with pure essence: (3/12)."), "partial fill 3/12");
        f.clearInventory(); f.give(impure, 2);
        wornOp(f, body, "Fill");
        check(f.amount(impure) == 2 && stored(f) == 3 && f.said("You can't put impure essence in the rune ethereal set at the same time as pure essence."), "impure refused while pure is stored");
        f.clearInventory(); f.give(1436, 26); // unstackable rune essence: two free slots
        wornOp(f, body, "Empty");
        check(f.amount(PURE) == 2 && stored(f) == 1 && f.said("There wasn't enough space to empty all of your stored essence."), "Empty into two free slots leaves one stored");
        f.clearInventory();
        wornOp(f, body, "Empty");
        check(f.amount(PURE) == 1 && stored(f) == 0 && f.said("You empty the rune ethereal."), "Empty with room");
        // Incomplete outfit: stored essence is unavailable and Fill is refused; a body-only craft works again once complete.
        f.clearInventory(); f.give(PURE, 5); wornOp(f, body, "Fill");
        check(stored(f) == 5, "5 stored");
        f.player.getEquipment().getItems().set(Equipment.SLOT_FEET, null); f.player.getEquipment().refresh(); f.run(1);
        check(Native950RunecraftingSkills15Ethereal.capacity(f.player) == 0 && Native950RunecraftingSkills15Ethereal.available(f.player, PURE) == 0, "without the feet the stored essence does not count");
        f.give(PURE, 1); wornOp(f, body, "Fill");
        check(f.amount(PURE) == 1 && f.said("full rune ethereal outfit"), "Fill refused without the full outfit (APPROX text)");
        click(f, air, "Craft runes"); f.run(4);
        check(f.amount(AIR) == 10 && stored(f) == 5, "incomplete outfit: only the backpack essence is crafted, the 5 stored stay (" + f.amount(AIR) + ")");
        wear(f, Equipment.SLOT_FEET, 32361);
        click(f, air, "Craft runes"); f.run(4);
        check(f.amount(AIR) == 60 && stored(f) == 0, "complete again: the 5 stored essence alone craft 50 runes (" + f.amount(AIR) + ")");
        // Law ethereal outfit (32342-32346): the body stores 6.
        for (int i = 0; i < 5; i++) wear(f, slots[i], 32342 + i);
        check(Native950RunecraftingSkills15Ethereal.capacity(f.player) == 6, "the full law ethereal outfit stores 6 essence");
        f.clearInventory(); f.give(PURE, 10);
        wornOp(f, 32343, "Fill");
        check(f.amount(PURE) == 4 && stored(f) == 6 && f.said("You fill the rune ethereal set with pure essence: (6/6)."), "law ethereal body fills to 6");
        wornOp(f, 32343, "Check");
        check(f.said("Your rune ethereal contains 6 pure essence."), "law body Check");
        f.clearInventory(); wornOp(f, 32343, "Empty");
        check(f.amount(PURE) == 6 && stored(f) == 0, "law body emptied");
        // Exalted essence stored in the infinity body: crafted one per 3 ticks from the body, x4 runes.
        for (int i = 0; i < 5; i++) wear(f, slots[i], 32357 + i);
        f.clearInventory(); f.give(ex, 2);
        wornOp(f, body, "Fill");
        check(f.amount(ex) == 0 && stored(f) == 2 && f.said("You fill the rune ethereal set with exalted essence: (2/12)."), "exalted essence is stored");
        click(f, air, "Craft runes"); f.run(10);
        check(f.amount(AIR) == 80 && stored(f) == 0, "2 stored exalted essence -> 2 x 40 air runes, body emptied (" + f.amount(AIR) + ")");
        check(sounds(f).stream().filter(s -> s == 45001).count() == 2, "each body-fed exalted craft plays the air crafting sound");
        clean(f, air);
    }
}

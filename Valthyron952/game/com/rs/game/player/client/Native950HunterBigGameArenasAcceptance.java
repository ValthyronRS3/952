package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Every native arena, current multiloc click, complete trap cycle and stable full-backpack reward retry. */
public final class Native950HunterBigGameArenasAcceptance {
    private static int checks, inputs;
    private static void check(boolean yes, String why) { checks++; if (!yes) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(240, TimeUnit.SECONDS);
        System.out.println("PASS Big Game Hunter arenas: " + checks + " checks, " + inputs + " encrypted clicks; all nine species, 72 map spots, native multilocs, build/arm/bait/skin, exact identities, reward retry, mattock multiplier.");
        System.exit(0);
    }
    private static void run() throws Exception {
        check(Native950HunterBigGame.dinos().size() == 9, "Nine dinosaur rows missing");
        check(Native950HunterBigGame.drifted().isEmpty(), "Loot identities drifted: " + Native950HunterBigGame.drifted());
        int index = 0;
        for (Native950HunterBigGame.Dino d : Native950HunterBigGame.dinos().values()) {
            Native950QuestTestFixture f = new Native950QuestTestFixture("bgh-area" + index++, d.pad);
            try { arena(f, d); inputs += f.inputs; }
            finally { Native950HunterBigGame.onLogout(f.player); f.close(); }
        }
        Native950HunterBigGame.Dino oculi = Native950HunterBigGame.dinos().get("Oculi apoterrasaur");
        int weight = 0; for (Native950HunterBigGame.Loot l : oculi.secondary) weight += l.num;
        check(weight == 13000, "Oculi numerical probabilities lost their exact denominator");
        check(oculi.secondary.get(0).num == 1170, "Oculi published 90/1000 ruby probability changed");
        for (Native950HunterBigGame.Dino d : Native950HunterBigGame.dinos().values()) {
            List<Item> rewards = Native950HunterBigGame.roll(d, 3, n -> 0);
            check(amount(rewards, 49566) == 3, "Third dinosaur did not multiply mattock reward for " + d.name);
            int maul = d.npc == 26436 ? 48005 : d.npc == 26437 ? 48003 : d.npc == 26438 ? 48001 : -1;
            if (maul >= 0) check(amount(rewards, maul) == 1, "Maul piece was multiplied " + d.name);
        }
        Native950HunterBigGame.rolls = n -> java.util.concurrent.ThreadLocalRandom.current().nextInt(n);
    }
    private static int amount(List<Item> list, int id) { int count = 0; for (Item item : list) if (item.getId() == id) count += item.getAmount(); return count; }
    private static WorldObject object(int id, int x, int y) {
        Region region = World.getRegion((x >> 6 << 8) | (y >> 6), true);
        for (WorldObject o : region.getAllObjects()) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == 0) return o;
        throw new AssertionError("Actual map placement missing " + id + " at " + x + "," + y);
    }
    private static int drawn(Native950QuestTestFixture f, WorldObject o) {
        ObjectDefinitions d = o.getDefinitions(); if (d.transforms == null) return o.getId();
        int v = f.player.getVarsManager().getBitValue(d.configFileId);
        return d.transforms[v >= 0 && v < d.transforms.length - 1 ? v : d.transforms.length - 1];
    }
    private static void click(Native950QuestTestFixture f, WorldObject o, int option, int ticks) {
        f.approach(o); f.objectClick(o, option, drawn(f, o)); f.run(ticks); f.player.getActionManager().forceStop();
    }
    private static int lootRoll(int n) { return n == 101 || n == 100 || n == 20 || n == 65 || n == 150 || n == 1000 ? n - 1 : 0; }
    private static void arena(Native950QuestTestFixture f, Native950HunterBigGame.Dino d) {
        check(d.playable() && d.spots.size() == 8 && Native950HunterBigGame.cacheBound(d), "Incomplete/unbound arena " + d.name);
        WorldObject pad = object(d.padObject, d.pad.getX(), d.pad.getY());
        f.level(Skills.HUNTER, d.hunter - 1); f.level(Skills.SLAYER, d.slayer); f.level(Skills.WOODCUTTING, 99);
        f.give(d.bait, 2); f.give(1351, 1);
        Native950HunterBigGame.rolls = n -> n == 160 ? 159 : 0;
        click(f, pad, 1, 3);
        check(Native950HunterBigGame.encounter(f.player) == null, "Hunter gate bypassed " + d.name);
        f.level(Skills.HUNTER, d.hunter); f.level(Skills.SLAYER, d.slayer - 1); click(f, pad, 1, 3);
        check(Native950HunterBigGame.encounter(f.player) == null, "Slayer gate bypassed " + d.name);
        f.level(Skills.SLAYER, d.slayer); click(f, pad, 2, 3);
        Native950HunterBigGame.Encounter e = Native950HunterBigGame.encounter(f.player);
        check(e != null && e.active && e.dinosaurs == 1, "Encrypted Quick start failed " + d.name + " " + f.messages());
        NPC actor = Native950HunterBigGame.dino(e);
        check(actor != null && actor.getId() == d.npc && Native950QuestNpcs.owner(actor) == f.player, "Wrong private dinosaur " + d.name);
        check(Native950HunterBigGame.frogs(f.player).size() == 6, "Private poison frogs missing at entry " + d.name + ": " + Native950HunterBigGame.frogs(f.player).size());
        WorldObject plate = null, tree = null, vine = null;
        List<WorldObject> rubble = new ArrayList<>();
        for (Native950HunterBigGame.Spot s : d.spots) {
            WorldObject o = object(s.object, s.x, s.y);
            check(drawn(f, o) >= 0 && Native950HunterBigGame.matches(o, drawn(f, o), f.player), "Current multiloc unrecognized " + d.name + " " + s.kind);
            check(!Native950HunterBigGame.matches(o, 1, f.player), "Forged child accepted");
            f.approach(o); Native950HunterBigGame.tick();
            check(Native950HunterBigGame.encounter(f.player) == e, "Legitimate resource outside hunting boundary " + d.name + " " + s.x + "," + s.y);
            if (s.kind.equals("TREE")) tree = o; if (s.kind.equals("VINE")) vine = o;
            if (s.kind.equals("PLATE")) plate = o; if (s.kind.equals("RUBBLE")) rubble.add(o);
        }
        check(Native950HunterBigGame.frogs(f.player).size() == 6, "Moving around actual resources retired poison frogs " + d.name);
        click(f, tree, 1, 7); check(f.amount(47942) > 0, "Native tree click failed " + d.name + " " + f.messages());
        click(f, vine, 1, 7); check(f.amount(47943) > 0, "Native vine click failed " + d.name);
        f.itemOption(f.slot(47942), 1); f.run(1); check(f.player.getInterfaceManager().getNative950ProductionMenu().currentCategoryId()==15266, "Original wooden spear Make-X"); f.button(1371,20,1,0,-1); f.response(1370,30); f.run(8); check(f.amount(47944) == 1, "Native spear Fletch failed " + d.name);
        NPC frog = Native950HunterBigGame.frogs(f.player).get(0); f.approachNpc(frog); f.npcClick(frog, 1); f.run(8);
        check(f.amount(47945) == 1 && f.amount(47944) == 0, "Native frog Extract poison failed " + d.name + " " + f.messages());
        f.clearInventory(); f.give(d.bait, 1); f.give(47942, 4); f.give(47943, 3); f.give(47945, 3);
        click(f, plate, 1, 19); check(Native950HunterBigGame.value(e, d.plate()) == 2, "Native plate build failed " + d.name);
        for (WorldObject r : rubble) {
            click(f, r, 1, 14); check(f.player.getVarsManager().getBitValue(r.getDefinitions().configFileId) == 2, "Native scorpion build failed " + d.name);
            click(f, r, 2, 14); check(f.player.getVarsManager().getBitValue(r.getDefinitions().configFileId) == 3, "Native scorpion arm failed " + d.name);
        }
        click(f, plate, 1, 8);
        check(e.dead && e.corpse != null && e.corpse.getId() == d.corpse && f.amount(d.bait) == 0, "Native bait did not kill expected species " + d.name);
        f.clearInventory(); f.give(1351, 28);
        Native950HunterBigGame.rolls = Native950HunterBigGameArenasAcceptance::lootRoll;
        double hx = f.player.getSkills().getXp(Skills.HUNTER), sx = f.player.getSkills().getXp(Skills.SLAYER);
        WorldObject corpse = e.corpse; click(f, corpse, 1, 14);
        check(e.pendingLoot != null && e.corpse == corpse && Native950HunterBigGame.marks(f.player) == 0 && f.player.getSkills().getXp(Skills.HUNTER) == hx, "Full backpack changed reward/XP " + d.name);
        Item[] pending = e.pendingLoot;
        f.clearInventory(); Native950HunterBigGame.rolls = n -> { throw new AssertionError("Full-backpack reward was rerolled"); };
        click(f, corpse, 1, 14);
        check(e.corpse == null && !e.active && e.pendingLoot == null, "Native skin retry did not complete " + d.name + " " + f.messages());
        for (Item item : pending) check(f.amount(item.getId()) == item.getAmount(), "Skin reward not delivered " + d.name + " item " + item.getId());
        check(f.player.getSkills().getXp(Skills.HUNTER) - hx == d.hunterXp && f.player.getSkills().getXp(Skills.SLAYER) - sx == d.slayerXp, "Wrong skin XP " + d.name);
        check(Native950HunterBigGame.marks(f.player) == 1 && Native950HunterBigGame.session(f.player, d).huntsLeft == 4, "Skin did not spend exactly one hunt/pay mark " + d.name);
        f.move(d.pad.getX() + 100, d.pad.getY() + 100, 0); Native950HunterBigGame.tick();
        check(Native950HunterBigGame.encounter(f.player) == null, "Actual departure kept encounter " + d.name);
        NPC ordinary = Native950QuestNpcs.summon(f.player, 0x48424730, 26439, new WorldTile(f.player), null, 0);
        if (ordinary != null) { f.move(f.player.getX() + 19, f.player.getY(), 0); check(Native950QuestNpcs.find(f.player, 0x48424730) == null, "Ordinary private NPC lost original 18-tile retirement"); }
        System.out.println("PASS native arena " + d.name + " (" + d.pad.getX() + "," + d.pad.getY() + ")");
    }
}

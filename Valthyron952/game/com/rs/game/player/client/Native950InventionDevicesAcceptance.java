package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.game.Region;
import java.nio.file.Paths;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * BIG8P2 invention: the manufactured augmented skilling tools and their perks (wiki Pyro-matic, Hammer-tron, Binding
 * rod, Pickpocketing bag; Pyromaniac, Tinker, Rapid, Careless, Breakdown, Wild Runes, Polishing, Oblivious). Encrypted
 * Wield/Convert clicks and a real bonfire run through the session router and ticks; perk rolls are pinned.
 * Fails on master: a wielded "(new)" device stays inert there.
 */
public final class Native950InventionDevicesAcceptance {
    private static int checks;
    /** unit() == 0: every perk roll triggers; 0.999999: none does. */
    static final Random ALWAYS = new Random() { @Override public double nextDouble() { return 0.0; } @Override public int nextInt(int b) { return 0; } };
    static final Random NEVER = new Random() { @Override public double nextDouble() { return 0.999999; } @Override public int nextInt(int b) { return b - 1; } };

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950InventionDevicesAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Invention.verifyCacheBindings();
            try (Native950InventionP2Fixture f = new Native950InventionP2Fixture("inv-devices")) { skillDevices(f); perks(f); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: " + checks + " checks");
        System.out.println("LIMIT: device models/animations and the smithing/runecrafting/thieving screens still need the real client.");
    }

    static void charged(Native950InventionP2Fixture f) {
        f.give(Native950ChargePack.PACK, 1); f.run(2);
        require(Native950ChargePack.install(f.player, f.slot(Native950ChargePack.PACK)), "Charge pack install failed");
    }

    static Gizmo gizmo(int p1, int r1, int p2, int r2) {
        return new Gizmo(new Perk[]{new Perk(p1, r1), p2 > 0 ? new Perk(p2, r2) : null}, new int[][]{{-1, -1}, {-1, -1}, {-1, -1}, {-1, -1}, {-1, -1}});
    }

    /** Wield the "(new)" device through the encrypted backpack option and let the tick convert it. */
    static Item wield(Native950InventionP2Fixture f, int newId, int chargedId) {
        if (f.amount(newId) == 0) f.give(newId, 1);
        f.run(2);
        int op = f.option(newId, "Wield");
        require(op > 0, "No Wield option on " + newId);
        f.item(newId, op); f.run(2);
        Item held = f.player.getEquipment().getItem(3);
        require(held != null && held.getId() == chargedId, "Wielding " + newId + " did not become " + chargedId + ": " + held);
        InventionData data = held.getInventionData();
        require(data != null && data.getOriginalItemId() == newId && data.getXp() == 0, "Converted device lacks its Invention record");
        require(Native950ChargePack.universal(held) && Native950ChargePack.powered(f.player, held), "Converted device is not charge-pack powered");
        require(Native950InventionItems.kind(chargedId) == 3 && Native950InventionItems.capacity(chargedId) == 2, "Device is not a two-slot tool");
        return held;
    }

    static void skillDevices(Native950InventionP2Fixture f) throws Exception {
        f.inventor();
        f.level(Skills.FIREMAKING, 99); f.level(Skills.SMITHING, 99); f.level(Skills.RUNECRAFTING, 99); f.level(Skills.THIEVING, 99);
        Native950InventionDiscovery.discoverAll(f.player);
        charged(f);

        // ---- Pyro-matic: wield conversion, Convert, then Tinker/Pyromaniac through a real bonfire.
        Item pyro = wield(f, 39648, 39649);
        // Convert refuses once the device carries a gizmo, and works on an unused one.
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().refresh(3);
        f.player.getInventory().items.set(f.player.getInventory().items.getFreeSlot(), pyro); f.player.getInventory().refresh(); f.run(2);
        int convert = f.option(39649, "Convert");
        require(convert > 0, "Pyro-matic has no Convert option");
        f.item(39649, convert); f.run(1);
        require(f.amount(39648) == 1 && f.amount(39649) == 0, "Convert did not turn an unused pyro-matic back into (new)");
        pyro = wield(f, 39648, 39649);
        pyro.getInventionData().getGizmos()[0] = gizmo(Native950InventionPerks.TINKER, 4, Native950InventionPerks.PYROMANIAC, 4);
        f.player.getEquipment().getItems().set(3, null);
        f.player.getInventory().items.set(f.player.getInventory().items.getFreeSlot(), pyro); f.player.getInventory().refresh(); f.run(2);
        f.item(39649, convert); f.run(1);
        require(f.amount(39649) == 1 && f.amount(39648) == 0, "Convert accepted a device with a gizmo");
        f.item(39649, f.option(39649, "Wield")); f.run(2);
        pyro = f.player.getEquipment().getItem(3);
        require(pyro != null && pyro.getId() == 39649, "Pyro-matic did not re-equip");
        // A real bonfire: the first log triggers Pyromaniac (every other log burns at once) and Tinker (+25% base XP).
        f.clearInventory();
        f.give(1511, 5); f.run(2);
        WorldTile tile = new WorldTile(f.player.getX() + 1, f.player.getY(), f.player.getPlane());
        World.spawnObject(new WorldObject(70755, 10, 0, tile.getX(), tile.getY(), tile.getPlane()), true);
        f.run(1);
        WorldObject fire = World.getObjectWithSlot(tile, Region.OBJECT_SLOT_FLOOR);
        require(fire != null && Native950Firemaking.isFireObject(fire), "Bonfire object not spawned");
        Native950InventionSkillDevices.random = ALWAYS;
        double fmBefore = f.player.getSkills().getXp(Skills.FIREMAKING), itemBefore = pyro.getInventionData().getXp(), chargeBefore = Native950ChargePack.charges(f.player);
        Native950Bonfire.forget(f.player);
        require(Native950Bonfire.start(f.player, Log.NORMAL, fire), "Bonfire refused");
        for (int i = 0; i < 20 && f.amount(1511) > 0; i++) f.run(1);
        f.player.getActionManager().forceStop();
        require(f.amount(1511) == 0, "Pyromaniac did not burn the remaining logs: " + f.amount(1511) + " left");
        double gained = f.player.getSkills().getXp(Skills.FIREMAKING) - fmBefore;
        double plain = Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(1511), f.player.getSkills().getLevelForXp(Skills.FIREMAKING));
        require(gained > 5 * plain * 1.2, "Five logs with Tinker should pay over 5 x 1.25 x base (" + plain + "): " + gained);
        require(pyro.getInventionData().getXp() > itemBefore, "Pyro-matic gained no item XP");
        require(Native950ChargePack.charges(f.player) < chargeBefore, "Pyro-matic used no charge");
        World.removeObject(fire);
        // Without the tool, the wield-free tinderbox rule still lights nothing extra; with it a tinderbox is not needed.
        require(Native950InventionSkillDevices.tinderbox(f.player), "A wielded pyro-matic should count as a tinderbox");
        System.out.println("PASS pyro-matic: encrypted Wield -> charged device with Invention record, Convert (refused with a gizmo), "
                + "bonfire Pyromaniac + Tinker, item XP and charge");

        // ---- Hammer-tron: strike (Rapid/Tinker double, Careless +10%/rank), heat, Breakdown on completion.
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().refresh(3); f.run(1);
        Item hammer = wield(f, 39652, 39653);
        hammer.getInventionData().getGizmos()[0] = gizmo(Native950InventionPerks.RAPID, 4, Native950InventionPerks.BREAKDOWN, 4);
        Native950InventionSkillDevices.random = ALWAYS;
        require(Native950InventionSkillDevices.strike(f.player, 10) == 20, "Rapid should double a strike");
        Native950InventionSkillDevices.random = NEVER;
        require(Native950InventionSkillDevices.strike(f.player, 10) == 10, "No trigger should keep the strike");
        hammer.getInventionData().getGizmos()[1] = gizmo(Native950InventionPerks.CARELESS, 3, 0, 0);
        require(Native950InventionSkillDevices.strike(f.player, 10) == 13 && Native950InventionSkillDevices.heatLoss(f.player, 10) == 13,
                "Careless 3 should add 30% progress and heat loss");
        int[] before = Native950Invention.materials(f.player);
        double hammerXp = hammer.getInventionData().getXp();
        Native950InventionSkillDevices.random = ALWAYS;
        Native950InventionSkillDevices.smithed(f.player, new Item[]{new Item(2349, 1)}, 6.2);
        require(java.util.Arrays.equals(before, Native950Invention.materials(f.player)), "Breakdown must not act on a smelted bar");
        Native950InventionSkillDevices.smithed(f.player, new Item[]{new Item(1205, 1)}, 12.5);
        int[] after = Native950Invention.materials(f.player);
        int added = 0; for (int i = 0; i < after.length; i++) added += after[i] - before[i];
        require(added > 0, "Breakdown gave no materials for a bronze dagger");
        require(hammer.getInventionData().getXp() > hammerXp, "Hammer-tron gained no item XP");
        System.out.println("PASS hammer-tron: Rapid double strike, Careless progress/heat, Breakdown (not on bars), item XP");

        // ---- Binding rod: Wild Runes, Polishing, crystal +5%, charge.
        require(f.channel.isActive(), "Channel closed after the hammer-tron section");
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().refresh(3); f.run(1);
        require(f.channel.isActive(), "Channel closed after unequipping the hammer-tron");
        Item rod = wield(f, 58895, 58896);
        require(f.channel.isActive(), "Channel closed after wielding the binding rod");
        rod.getInventionData().getGizmos()[0] = gizmo(Native950InventionPerks.WILD_RUNES, 4, 0, 0);
        chargeBefore = Native950ChargePack.charges(f.player);
        Native950InventionSkillDevices.random = ALWAYS;
        Item[] out = Native950InventionSkillDevices.runecraft(f.player, new Item[]{new Item(556, 40)}, 200);
        int total = 0; for (Item i : out) total += i.getAmount();
        require(total == 40 && !(out.length == 1 && out[0].getId() == 556), "Wild Runes should replace 40 air runes with an assortment of 40");
        require(Native950ChargePack.charges(f.player) < chargeBefore && rod.getInventionData().getXp() > 0, "Binding rod paid no charge / item XP");
        rod.getInventionData().getGizmos()[0] = gizmo(Native950InventionPerks.POLISHING, 4, 0, 0);
        Native950InventionToolPerks.random = new Random(1) { @Override public double nextDouble() { return 0.0; } };
        out = Native950InventionSkillDevices.runecraft(f.player, new Item[]{new Item(556, 40)}, 200);
        Native950InventionToolPerks.random = null;
        require(out.length == 1 && out[0].getId() == 558 && out[0].getAmount() == 40, "Polishing should upgrade air runes to mind runes");
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().refresh(3); f.run(1);
        wield(f, 58898, 58899);
        Native950InventionSkillDevices.random = NEVER;
        out = Native950InventionSkillDevices.runecraft(f.player, new Item[]{new Item(556, 40)}, 200);
        require(out[0].getAmount() == 42, "Crystal binding rod should add 5% yield: " + out[0].getAmount());
        System.out.println("PASS binding rods: Wild Runes assortment, Polishing tier-up, crystal +5% yield, charge and item XP");

        // ---- Pickpocketing bag: Oblivious boost, mushroomy speed-up, item XP.
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().refresh(3); f.run(1);
        Item bag = wield(f, 58904, 58905);
        require(Native950InventionSkillDevices.oblivious(f.player) == 0, "Oblivious without the perk");
        bag.getInventionData().getGizmos()[0] = gizmo(Native950InventionPerks.OBLIVIOUS, 1, 0, 0);
        require(Native950InventionSkillDevices.oblivious(f.player) == 5, "Oblivious should add five fresh-target pickpockets");
        Native950InventionSkillDevices.random = ALWAYS;
        require(Native950InventionSkillDevices.pickpocketed(f.player, 50, 2) == 1 && bag.getInventionData().getXp() > 0,
                "Mushroomy bag speed-up / item XP");
        Native950InventionSkillDevices.random = null;
        System.out.println("PASS pickpocketing bags: Oblivious, mushroomy speed-up, item XP");
    }

    // ------------------------------------------------------------------ pass-2 perks and restricted disassembly

    static void perks(Native950InventionP2Fixture f) {
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().refresh(3); f.run(1);
        f.level(Skills.ATTACK, 99); f.level(Skills.STRENGTH, 99); f.level(Skills.DEFENCE, 99);
        // Energising: +50 + 25 x rank accuracy, i.e. an uncapped hit chance scales by (a + X) / a.
        Item whip = Native950InventionPerksAcceptance.augmented(4151, 0);
        f.player.getEquipment().getItems().set(3, whip); f.player.getEquipment().refresh(3); f.run(1);
        Native950NpcCombatProfile target = Native950NpcCombatCatalog.fromRunningCache(12353);
        Native950MeleeCombat.Loadout gear = Native950MeleeCombat.loadout(f.player);
        require(gear != null && gear.melee != null, "No melee loadout for the augmented whip");
        int defence = 600; // a hard target keeps the hit chance under its 100% cap
        Native950AbilityLoadout plain = Native950AbilityLoadout.basic(f.player, gear, target, defence);
        whip.getInventionData().getGizmos()[0] = gizmo(Native950InventionPerks.ENERGISING, 4, 0, 0);
        Native950AbilityLoadout energised = Native950AbilityLoadout.basic(f.player, gear, target, defence);
        int a = gear.melee.accuracy(gear.melee.main);
        double want = Math.min(1, plain.chance * (a + 150.0) / a);
        require(plain.chance < 1 && Math.abs(energised.chance - want) < 1e-9, "Energising 4: " + plain.chance + " -> " + energised.chance + ", want " + want);
        // Flanking: the stun is suppressed only against a target not facing the player, only with the perk.
        com.rs.game.npc.NPC npc = com.rs.game.npc.NPC.createNative950(12353, new WorldTile(f.player.getX() + 1, f.player.getY(), 0), 1);
        Native950AbilityBook.Ability backhand = null;
        for (Native950AbilityBook.Ability ab : Native950AbilityBook.all()) if ("Backhand".equals(ab.name)) backhand = ab;
        require(backhand != null, "Backhand not in the ability book");
        require(!Native950InventionCombatPerks.flankingSuppressesStun(f.player, backhand, npc), "Flanking without the perk");
        whip.getInventionData().getGizmos()[0] = gizmo(Native950InventionPerks.FLANKING, 4, 0, 0);
        require(Native950InventionCombatPerks.flankingSuppressesStun(f.player, backhand, npc), "Flanking 4 should remove Backhand's stun from behind");
        npc.setNextFaceEntity(f.player); npc.processEntityUpdate();
        // Brief Respite: Rejuvenate heals floor((40 - R)/100 / 16 x LP) per tick.
        int armourBase = Native950InventionPerksAcceptance.armourBase();
        Item body = Native950InventionPerksAcceptance.augmented(armourBase, 0, Native950InventionPerksAcceptance.perk(Native950InventionPerks.BRIEF_RESPITE, 4));
        f.player.getEquipment().getItems().set(Native950EquipmentTypes.resolve(body.getId()).slot, body);
        int max = f.player.getMaxHitpoints();
        require(Native950InventionCombatPerks.rejuvenateHeal(f.player, Math.max(1, max / 40)) == Math.max(1, (int) Math.floor(0.36 / 16 * max)), "Brief Respite 4 healing");
        // Restricted disassembly: the Barrows tunnels refuse, a normal field allows.
        require(!Native950InventionDisassembly.restricted(f.player), "Lumbridge is not a restricted area");
        f.place(new WorldTile(3551, 9695, 0));
        require(Native950InventionDisassembly.restricted(f.player), "The Barrows tunnels should refuse disassembly");
        f.clearInventory(); f.give(1511, 3); f.run(2);
        Native950Invention.startDisassemble(f.player, null, 1511, 3); f.run(6);
        require(f.amount(1511) == 3, "Disassembly ran in a restricted area");
        f.place(new WorldTile(3222, 3222, 0));
        System.out.println("PASS perks: Energising accuracy, Flanking stun removal, Brief Respite healing, restricted disassembly areas");
    }

    static void require(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
}
